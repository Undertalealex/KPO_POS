package pos.application.importing

// одна строка ведомости в том виде, в каком она прочитана из документа, ещё без типов
data class StatementRow(
    // номер строки в csv или номер записи в json, используется в сообщениях об ошибках
    val position: Int,
    val student: String,
    val criterion: String,
    val score: String,
    val date: String? = null,
    val comment: String? = null,
)

// строка, которую импорт отклонил
data class RejectedRow(val position: Int, val reason: String)

// результат импорта ведомости: что применилось и что отклонено с причиной
data class ImportReport(
    val format: String,
    val source: String,
    val totalRows: Int,
    val assigned: Int,
    val changed: Int,
    val studentsRegistered: Int,
    val rejected: List<RejectedRow>,
) {
    val accepted: Int get() = assigned + changed

    internal class Builder(private val format: String, private val source: String, private val totalRows: Int) {
        private var assigned = 0
        private var changed = 0
        private var studentsRegistered = 0
        private val rejected = mutableListOf<RejectedRow>()

        fun assigned() { assigned++ }
        fun changed() { changed++ }
        fun studentRegistered() { studentsRegistered++ }
        fun reject(row: StatementRow, reason: String?) {
            rejected += RejectedRow(row.position, reason ?: "неизвестная ошибка")
        }

        fun build(): ImportReport {
            return ImportReport(format, source, totalRows, assigned, changed, studentsRegistered, rejected.toList())
        }
    }
}
