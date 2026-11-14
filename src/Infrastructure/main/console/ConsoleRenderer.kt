package pos.infrastructure.console

import pos.application.exporting.ExportSummary
import pos.application.importing.ImportReport
import pos.application.view.CriterionView
import pos.application.view.GradeView
import pos.application.view.OutcomeView
import pos.application.view.StudentView
import java.math.BigDecimal
import java.math.RoundingMode

internal fun plainNumber(value: Double): String {
    return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}

internal fun percent(value: Double): String {
    return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toPlainString() + "%"
}

// рендерит простую текстовую таблицу с выравниванием по левому краю
internal class Table(private vararg val headers: String) {
    private val rows = mutableListOf<List<String>>()

    fun row(vararg cells: Any?): Table {
        return apply { rows += cells.map { it?.toString() ?: "-" } }
    }

    fun render(indent: String = "  "): String {
        val widths = headers.indices.map { c -> maxOf(headers[c].length, rows.maxOfOrNull { it[c].length } ?: 0) }
        fun line(cells: List<String>): String {
            return indent + cells.mapIndexed { i, s -> s.padEnd(widths[i]) }.joinToString("  ").trimEnd()
        }
        val separator = indent + widths.joinToString("  ") { "-".repeat(it) }
        return (listOf(line(headers.toList()), separator) + rows.map(::line)).joinToString(System.lineSeparator())
    }
}

// превращает прикладные представления в понятный вывод консоли, общий для меню и демо
class ConsoleRenderer(private val io: ConsoleIO) {

    fun students(students: List<StudentView>) {
        if (students.isEmpty()) {
            return io.info("Студентов пока нет.")
        }
        val table = Table("#", "Имя", "Идентификатор")
        students.forEachIndexed { i, s -> table.row(i + 1, s.name, s.id.take(8)) }
        io.println(table.render())
    }

    fun criteria(criteria: List<CriterionView>) {
        if (criteria.isEmpty()) {
            return io.info("Рубрикатор пуст.")
        }
        val table = Table("#", "Критерий", "Максимум", "Вес", "Доля в итоге")
        criteria.forEachIndexed { i, c -> table.row(i + 1, c.name, plainNumber(c.maxScore), plainNumber(c.weight), percent(c.sharePercent)) }
        io.println(table.render())
    }

    fun grades(grades: List<GradeView>) {
        if (grades.isEmpty()) {
            return io.info("Оценок пока нет.")
        }
        val table = Table("Студент", "Критерий", "Балл", "Дата", "Комментарий")
        grades.forEach { g ->
            table.row(g.studentName, g.criterionName, "${plainNumber(g.score)} / ${plainNumber(g.maxScore)}", g.date, g.comment)
        }
        io.println(table.render())
    }

    fun outcome(outcome: OutcomeView) {
        val status = if (outcome.complete) {
            "полный"
        } else {
            "неполный, не хватает: ${outcome.missing.joinToString()}"
        }
        io.println("  Итог ${outcome.studentName}: ${percent(outcome.percent)}  ($status)")
        val table = Table("Критерий", "Балл", "Доля", "Вклад")
        outcome.lines.forEach {
            val score = it.score?.let { s -> "${plainNumber(s)} / ${plainNumber(it.maxScore)}" } ?: "не оценено"
            table.row(it.criterionName, score, percent(it.sharePercent), plainNumber(it.contribution))
        }
        io.println(table.render("    "))
    }

    fun outcomes(outcomes: List<OutcomeView>) {
        if (outcomes.isEmpty()) {
            return io.info("Студентов пока нет.")
        }
        val table = Table("Студент", "Итог", "Полнота", "Не хватает оценок")
        outcomes.forEach {
            table.row(
                it.studentName,
                percent(it.percent),
                if (it.complete) {
                    "да"
                } else {
                    "нет"
                },
                it.missing.joinToString().ifEmpty { "-" },
            )
        }
        io.println(table.render())
    }

    fun importReport(report: ImportReport) {
        io.ok("Импортирована ведомость ${report.format.uppercase()} из ${report.source}")
        io.info("строк: ${report.totalRows}, выставлено: ${report.assigned}, изменено: ${report.changed}, " +
            "новых студентов: ${report.studentsRegistered}, отклонено: ${report.rejected.size}")
        val unit = if (report.format.equals("csv", ignoreCase = true)) {
            "строка"
        } else {
            "запись"
        }
        report.rejected.forEach { io.info("  отклонена $unit ${it.position}: ${it.reason}") }
    }

    fun exportSummary(summary: ExportSummary) {
        io.ok("Экспортировано студентов: ${summary.students}, формат ${summary.format.uppercase()}, файл ${summary.location}")
    }
}
