package pos.domain.shared

// корень всех ошибок доменной модели, которые возникают при попытке нарушить её правила
abstract class DomainException(message: String) : RuntimeException(message)

// общее нарушение инварианта объекта значения или агрегата
class InvariantViolationException(message: String) : DomainException(message)

// защитная проверка внутри модели: домен не доверяет вызывающему коду
inline fun invariant(condition: Boolean, message: () -> String) {
    if (!condition) {
        throw InvariantViolationException(message())
    }
}
