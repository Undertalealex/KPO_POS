package pos.infrastructure

import org.junit.jupiter.api.io.TempDir
import pos.application.criteria.CriteriaService
import pos.application.exporting.ExportService
import pos.application.grading.GradeCommand
import pos.application.grading.GradingService
import pos.application.outcome.OutcomeService
import pos.application.port.DocumentReader
import pos.application.student.StudentService
import pos.domain.grading.GradeFactory
import pos.domain.grading.ScoreOutOfRangeException
import pos.domain.outcome.OutcomeCalculator
import pos.infrastructure.exporting.CsvOutcomeExporter
import pos.infrastructure.importing.CsvStatementImporter
import pos.infrastructure.importing.JsonStatementImporter
import pos.infrastructure.io.Csv
import pos.infrastructure.json.PosJson
import pos.infrastructure.persistence.JsonCriteriaListRepository
import pos.infrastructure.persistence.JsonGradebookRepository
import pos.infrastructure.persistence.JsonStudentRepository
import pos.infrastructure.persistence.PersistenceMapper
import pos.infrastructure.persistence.PosDocumentStore
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class InfrastructureTest {

    private val clock = Clock.fixed(Instant.parse("2026-11-22T10:00:00Z"), ZoneOffset.UTC)
    private val mapper = PosJson.mapper()
    private val factory = GradeFactory(clock)

    // собирает настоящие адаптеры вокруг хранилища, небольшой корень композиции для тестов
    private inner class Wiring(val store: PosDocumentStore) {
        private val persistence = PersistenceMapper(factory)
        val studentsRepo = JsonStudentRepository(store, persistence)
        val criteriaRepo = JsonCriteriaListRepository(store, persistence)
        val gradebooks = JsonGradebookRepository(store, persistence)
        val students = StudentService(studentsRepo)
        val criteria = CriteriaService(criteriaRepo)
        val grading = GradingService(studentsRepo, criteriaRepo, gradebooks, factory)
        val outcomes = OutcomeService(studentsRepo, criteriaRepo, gradebooks, OutcomeCalculator())
        fun reader(content: String): DocumentReader {
            return DocumentReader { content }
        }
    }

    @Test
    fun `хранилище в json переживает перезапуск`(@TempDir dir: Path) {
        val file = dir.resolve("data.json")
        Wiring(PosDocumentStore(file, mapper)).apply {
            val ann = students.register("Ann")
            val hw = criteria.define("Homework", 10.0, 1.0)
            grading.assign(GradeCommand(ann.id, hw.id, 7.5, comment = "ok"))
        }

        val reopened = Wiring(PosDocumentStore(file, mapper))
        val ann = reopened.students.findByName("Ann")!!
        val grade = reopened.grading.gradebookOf(ann.id).grades.single()
        assertEquals(7.5, grade.score.value)
        assertEquals("ok", grade.comment?.value)
        assertEquals(75.0, reopened.outcomes.outcomeOf(ann.id).outcome.percent, 1e-9)
    }

    @Test
    fun `вручную изменённый файл данных не пропускает некорректную оценку`(@TempDir dir: Path) {
        val file = dir.resolve("data.json")
        Wiring(PosDocumentStore(file, mapper)).apply {
            val ann = students.register("Ann")
            val hw = criteria.define("Homework", 10.0, 1.0)
            grading.assign(GradeCommand(ann.id, hw.id, 7.5))
        }
        Files.writeString(file, Files.readString(file).replace("7.5", "75.0"))

        val reopened = Wiring(PosDocumentStore(file, mapper))
        assertFailsWith<ScoreOutOfRangeException> { reopened.grading.allGradebooks() }
    }

    @Test
    fun `импортёр csv понимает точку с запятой, кавычки и комментарии`() {
        val w = Wiring(PosDocumentStore(null, mapper))
        w.criteria.define("Homework", 10.0, 1.0)
        val csv = listOf(
            "# header may be in any order",
            "score;student;criterion;comment",
            "8,5;\"Smith; John\";Homework;\"said \"\"hi\"\"\"",
            "12;Ann;Homework;",
        ).joinToString("\r\n")

        val report = CsvStatementImporter(w.reader(csv), w.students, w.criteria, w.grading).importFrom("mem")

        assertEquals(1, report.assigned)
        assertEquals(listOf(4), report.rejected.map { it.position })
        val john = w.students.findByName("Smith; John")!!
        val grade = w.grading.gradebookOf(john.id).grades.single()
        assertEquals(8.5, grade.score.value)
        assertEquals("said \"hi\"", grade.comment?.value)
    }

    @Test
    fun `импортёр json принимает массив или объект с полем grades`() {
        val w = Wiring(PosDocumentStore(null, mapper))
        w.criteria.define("Exam", 100.0, 1.0)
        val importer = JsonStatementImporter(mapper, w.reader("""[{"student":"Ann","criterion":"Exam","score":91}]"""), w.students, w.criteria, w.grading)
        assertEquals(1, importer.importFrom("mem").assigned)

        val wrapped = JsonStatementImporter(
            mapper, w.reader("""{"grades":[{"student":"Ann","criterion":"Exam","score":"95","date":"2026-11-20"}]}"""),
            w.students, w.criteria, w.grading,
        )
        assertEquals(1, wrapped.importFrom("mem").changed)
    }

    @Test
    fun `экспорт csv содержит строку на студента и колонку на критерий`(@TempDir dir: Path) {
        val w = Wiring(PosDocumentStore(null, mapper))
        val ann = w.students.register("Ann")
        val hw = w.criteria.define("Homework", 10.0, 1.0)
        w.criteria.define("Exam", 100.0, 1.0)
        w.grading.assign(GradeCommand(ann.id, hw.id, 10.0))

        val target = dir.resolve("nested/out.csv")
        ExportService(w.outcomes, w.criteria, listOf(CsvOutcomeExporter()), clock).export("csv", target.toString())

        val lines = Files.readAllLines(target)
        assertEquals("student,outcome_percent,complete,missing,Homework (max 10 / 50%),Exam (max 100 / 50%)", lines[0])
        assertEquals("Ann,50,false,Exam,10,", lines[1])
    }

    @Test
    fun `разбор строки csv`() {
        assertEquals(listOf("a", "b,c", ""), Csv.parseLine("a,\"b,c\",", ','))
        assertTrue(Csv.escape("x\"y").startsWith("\""))
    }
}
