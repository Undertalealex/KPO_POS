package pos.infrastructure.importing

import pos.application.MalformedStatementException
import pos.application.criteria.CriteriaService
import pos.application.grading.GradingService
import pos.application.importing.StatementImporter
import pos.application.importing.StatementRow
import pos.application.port.DocumentReader
import pos.application.student.StudentService
import pos.infrastructure.io.Csv
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper

// конкретные шаги шаблонного метода, см StatementImporter в прикладном слое
// каждый класс умеет только превращать свой формат в StatementRow, остальной алгоритм наследуется

// csv ведомость, строка заголовка называет колонки в любом порядке и без учёта регистра:
// student, criterion, score, необязательные date и comment, разделитель это запятая или точка с запятой,
// строки, начинающиеся с решётки, игнорируются
class CsvStatementImporter(
    reader: DocumentReader,
    students: StudentService,
    criteria: CriteriaService,
    grading: GradingService,
) : StatementImporter(reader, students, criteria, grading) {

    override val format: String = "csv"

    override fun parse(content: String): List<StatementRow> {
        val lines = content.lines()
        val headerIndex = lines.indexOfFirst { it.isNotBlank() && !it.trimStart().startsWith("#") }
        if (headerIndex < 0) {
            return emptyList()
        }

        val delimiter = Csv.detectDelimiter(lines[headerIndex])
        val header = Csv.parseLine(lines[headerIndex], delimiter).map { it.trim().lowercase() }
        fun column(name: String): Int {
            return header.indexOf(name)
        }
        val student = column("student")
        val criterion = column("criterion")
        val score = column("score")
        if (student < 0 || criterion < 0 || score < 0) {
            throw MalformedStatementException(
                "В заголовке csv должны быть колонки student, criterion и score, необязательные date и comment, найдено: $header",
            )
        }
        val date = column("date")
        val comment = column("comment")

        return lines.withIndex()
            .drop(headerIndex + 1)
            .filter { (_, line) -> line.isNotBlank() && !line.trimStart().startsWith("#") }
            .map { (index, line) ->
                val cells = Csv.parseLine(line, delimiter)
                fun cell(i: Int): String? {
                    return cells.getOrNull(i)?.trim()
                }
                StatementRow(
                    position = index + 1,
                    student = cell(student).orEmpty(),
                    criterion = cell(criterion).orEmpty(),
                    score = cell(score).orEmpty(),
                    date = cell(date),
                    comment = cell(comment),
                )
            }
    }
}

// json ведомость: либо массив верхнего уровня, либо объект с массивом grades
// каждая запись это student, criterion, score, date и comment
class JsonStatementImporter(
    private val mapper: JsonMapper,
    reader: DocumentReader,
    students: StudentService,
    criteria: CriteriaService,
    grading: GradingService,
) : StatementImporter(reader, students, criteria, grading) {

    override val format: String = "json"

    override fun parse(content: String): List<StatementRow> {
        val root = mapper.readTree(content)
        val entries = when {
            root.isArray -> root
            root.isObject && root.get("grades")?.isArray == true -> root.get("grades")
            else -> throw MalformedStatementException("Ведомость json должна быть массивом или объектом с массивом grades")
        }
        return entries.mapIndexed { index, node ->
            StatementRow(
                position = index + 1,
                student = node.field("student").orEmpty(),
                criterion = node.field("criterion").orEmpty(),
                score = node.field("score").orEmpty(),
                date = node.field("date"),
                comment = node.field("comment"),
            )
        }
    }

    private fun JsonNode.field(name: String): String? {
        val value = get(name) ?: return null
        if (value.isNull) {
            return null
        }
        return if (value.isValueNode) {
            value.asString()
        } else {
            value.toString()
        }
    }
}
