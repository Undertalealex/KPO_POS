package pos.application.exporting

import pos.application.UnsupportedFormatException
import pos.application.criteria.CriteriaService
import pos.application.outcome.OutcomeService
import pos.application.view.CriterionView
import pos.application.view.OutcomeView
import pos.application.view.Views
import java.time.Clock
import java.time.LocalDateTime

// всё, что нужно экспортёру, чтобы записать результаты
data class OutcomeReport(
    val generatedAt: LocalDateTime,
    val criteria: List<CriterionView>,
    val outcomes: List<OutcomeView>,
)

// порт: записывает OutcomeReport в некотором формате, реализации живут в инфраструктуре (csv и json)
// бросает DocumentAccessException, когда документ не удаётся записать
interface OutcomeExporter {
    val format: String

    fun export(report: OutcomeReport, location: String)
}

data class ExportSummary(val format: String, val location: String, val students: Int)

// сценарий экспорта результата
class ExportService(
    private val outcomes: OutcomeService,
    private val criteria: CriteriaService,
    exporters: List<OutcomeExporter>,
    private val clock: Clock,
) {
    private val exporters = exporters.associateBy { it.format.lowercase() }

    val formats: Set<String> get() = exporters.keys

    fun export(format: String, location: String): ExportSummary {
        val exporter = exporters[format.lowercase()] ?: throw UnsupportedFormatException(format, exporters.keys)
        val report = OutcomeReport(
            generatedAt = LocalDateTime.now(clock),
            criteria = Views.of(criteria.current()),
            outcomes = outcomes.outcomes().map { Views.of(it.outcome, it.student) },
        )
        exporter.export(report, location)
        return ExportSummary(exporter.format, location, report.outcomes.size)
    }
}
