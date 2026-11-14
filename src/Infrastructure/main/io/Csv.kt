package pos.infrastructure.io

import pos.application.MalformedStatementException

// минимальная поддержка csv в стиле RFC 4180 с кавычками в пределах одной строки
// принимаются оба разделителя, запятая и точка с запятой, потому что таблицы во многих локалях экспортируют с точкой с запятой
object Csv {

    fun detectDelimiter(headerLine: String): Char {
        return if (headerLine.count { it == ';' } > headerLine.count { it == ',' }) {
            ';'
        } else {
            ','
        }
    }

    fun parseLine(line: String, delimiter: Char): List<String> {
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                quoted && ch == '"' && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"'); i++
                }
                ch == '"' -> quoted = !quoted
                ch == delimiter && !quoted -> {
                    cells += current.toString(); current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        if (quoted) {
            throw MalformedStatementException("Незакрытая кавычка в строке: $line")
        }
        cells += current.toString()
        return cells
    }

    fun escape(value: String, delimiter: Char = ','): String {
        return if (value.any { it == delimiter || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    fun line(cells: List<String>, delimiter: Char = ','): String {
        return cells.joinToString(delimiter.toString()) { escape(it, delimiter) }
    }
}
