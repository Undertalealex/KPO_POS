package pos.infrastructure.exporting

import pos.application.exporting.OutcomeExporter
import pos.application.exporting.OutcomeReport
import pos.infrastructure.io.Csv
import pos.infrastructure.io.TextFiles
import tools.jackson.databind.json.JsonMapper
import java.math.BigDecimal
import java.math.RoundingMode

internal fun round2(value: Double): Double {
    return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
}

internal fun plain(value: Double): String {
    return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}

// экспорт в csv: одна строка на студента, колонки student, outcome_percent, complete и missing,
// затем по колонке на критерий с баллом студента, пустая ячейка означает отсутствие оценки
class CsvOutcomeExporter : OutcomeExporter {

    override val format: String = "csv"

    override fun export(report: OutcomeReport, location: String) {
        val header = listOf("student", "outcome_percent", "complete", "missing") +
            report.criteria.map { "${it.name} (max ${plain(it.maxScore)} / ${plain(it.sharePercent)}%)" }

        val rows = report.outcomes.map { outcome ->
            val byCriterion = outcome.lines.associateBy { it.criterionName }
            listOf(
                outcome.studentName,
                plain(outcome.percent),
                outcome.complete.toString(),
                outcome.missing.joinToString("; "),
            ) + report.criteria.map { c -> byCriterion[c.name]?.score?.let(::plain).orEmpty() }
        }

        val content = (listOf(header) + rows).joinToString(System.lineSeparator()) { Csv.line(it) } + System.lineSeparator()
        TextFiles.write(TextFiles.path(location), content)
    }
}

// экспорт в json: полный отчёт с рубрикатором и разбивкой по критериям
class JsonOutcomeExporter(private val mapper: JsonMapper) : OutcomeExporter {

    override val format: String = "json"

    private data class ExportedCriterion(val name: String, val maxScore: Double, val weight: Double, val sharePercent: Double)

    private data class ExportedLine(val criterion: String, val score: Double?, val maxScore: Double, val sharePercent: Double, val contribution: Double)

    private data class ExportedOutcome(
        val student: String,
        val outcomePercent: Double,
        val complete: Boolean,
        val missing: List<String>,
        val breakdown: List<ExportedLine>,
    )

    private data class ExportedReport(
        val generatedAt: String,
        val criteria: List<ExportedCriterion>,
        val outcomes: List<ExportedOutcome>,
    )

    override fun export(report: OutcomeReport, location: String) {
        val document = ExportedReport(
            generatedAt = report.generatedAt.withNano(0).toString(),
            criteria = report.criteria.map { ExportedCriterion(it.name, it.maxScore, it.weight, round2(it.sharePercent)) },
            outcomes = report.outcomes.map { o ->
                ExportedOutcome(
                    student = o.studentName,
                    outcomePercent = round2(o.percent),
                    complete = o.complete,
                    missing = o.missing,
                    breakdown = o.lines.map {
                        ExportedLine(it.criterionName, it.score, it.maxScore, round2(it.sharePercent), round2(it.contribution))
                    },
                )
            },
        )
        TextFiles.write(TextFiles.path(location), mapper.writeValueAsString(document) + System.lineSeparator())
    }
}
