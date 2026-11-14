package pos.application

// ошибки прикладного слоя: сбой в сценарии, а не в правилах домена
open class ApplicationException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

// запись не найдена по идентификатору
class NotFoundException(message: String) : ApplicationException(message)

// студент с таким именем уже зарегистрирован
class StudentNameTakenException(name: String) :
    ApplicationException("Студент '$name' уже зарегистрирован")

// формат не поддерживается
class UnsupportedFormatException(format: String, supported: Collection<String>) :
    ApplicationException("Формат '$format' не поддерживается, используйте один из: ${supported.sorted().joinToString()}")

// ведомость не удалось разобрать
class MalformedStatementException(message: String, cause: Throwable? = null) : ApplicationException(message, cause)

// порты чтения и записи документов сообщают так, когда отказывает внешний мир
class DocumentAccessException(message: String, cause: Throwable? = null) : ApplicationException(message, cause)
