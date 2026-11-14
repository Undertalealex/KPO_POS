package pos.application.port

// порт: читает текстовый документ откуда угодно
// приложение не знает, файл это, ссылка или строка в тесте, адаптер даёт инфраструктура
// бросает DocumentAccessException, когда документ не удаётся прочитать
fun interface DocumentReader {
    fun read(location: String): String
}
