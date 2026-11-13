package pos.domain.shared

// общая нормализация имён: обрезает края и схлопывает внутренние пробелы
fun normalizeName(raw: String): String {
    return raw.trim().replace(Regex("\\s+"), " ")
}

// форматирует числа для сообщений: 20.0 печатается как 20, а 17.5 остаётся 17.5
fun formatNumber(value: Double): String {
    return if (value.isFinite() && value == Math.floor(value) && Math.abs(value) < 1e15) {
        value.toLong().toString()
    } else {
        value.toString()
    }
}
