package pos.application.importing

import pos.application.ApplicationException
import pos.application.MalformedStatementException
import pos.application.criteria.CriteriaService
import pos.application.grading.GradeCommand
import pos.application.grading.GradingService
import pos.application.port.DocumentReader
import pos.application.student.StudentService
import pos.domain.criteria.UnknownCriterionException
import pos.domain.shared.DomainException
import java.time.LocalDate
import java.time.format.DateTimeParseException

// шаблонный метод (поведенческий паттерн GoF): сценарий импорта ведомости
// importFrom это фиксированный каркас, в Kotlin методы final по умолчанию:
// 1) прочитать документ через порт DocumentReader
// 2) разобрать его в строки StatementRow, это единственный шаг, который отличается для csv и json
// 3) для каждой строки преобразовать значения, найти критерий в рубрикаторе, найти или зарегистрировать студента,
//    затем выставить оценку или изменить уже существующую
// 4) собрать ImportReport, плохая строка отклоняется с причиной, остальные проходят дальше
// все правила домена охраняет сам домен: строки применяются через GradingService,
// то есть через фабрику оценок и агрегат ведомости
abstract class StatementImporter(
    private val reader: DocumentReader,
    private val students: StudentService,
    private val criteria: CriteriaService,
    private val grading: GradingService,
) {

    // краткое имя формата, например csv или json
    abstract val format: String

    // сам шаблонный метод
    fun importFrom(location: String): ImportReport {
        val content = reader.read(location)
        val rows = parseSafely(content)
        val report = ImportReport.Builder(format, location, rows.size)
        rows.forEach { row -> importRow(row, report) }
        return report.build()
    }

    // примитивная операция, которую реализует каждый конкретный импортёр
    protected abstract fun parse(content: String): List<StatementRow>

    private fun parseSafely(content: String): List<StatementRow> {
        return try {
            parse(content)
        } catch (e: MalformedStatementException) {
            throw e
        } catch (e: RuntimeException) {
            throw MalformedStatementException("Не удалось разобрать ведомость в формате ${format.uppercase()}: ${e.message}", e)
        }
    }

    private fun importRow(row: StatementRow, report: ImportReport.Builder) {
        try {
            val score = parseScore(row.score)
            val date = parseDate(row.date)
            val criterion = criteria.findByName(row.criterion) ?: throw UnknownCriterionException(row.criterion)
            val student = students.findByName(row.student)
                ?: students.register(row.student).also { report.studentRegistered() }

            val command = GradeCommand(student.id, criterion.id, score, date, row.comment)
            if (grading.hasGrade(student.id, criterion.id)) {
                grading.change(command)
                report.changed()
            } else {
                grading.assign(command)
                report.assigned()
            }
        } catch (e: DomainException) {
            report.reject(row, e.message)
        } catch (e: ApplicationException) {
            report.reject(row, e.message)
        }
    }

    private fun parseScore(raw: String): Double {
        return raw.trim().replace(',', '.').toDoubleOrNull()
            ?: throw MalformedStatementException("Балл '$raw' не является числом")
    }

    private fun parseDate(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) {
            return null
        }
        return try {
            LocalDate.parse(raw.trim())
        } catch (_: DateTimeParseException) {
            throw MalformedStatementException("Дата '$raw' не в формате yyyy-MM-dd")
        }
    }
}
