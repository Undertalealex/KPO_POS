package pos.domain.criteria

// порт репозитория для единственного рубрикатора курса
interface CriteriaListRepository {
    // возвращает текущий список или пустой, если критерии ещё не заданы
    fun load(): CriteriaList

    fun save(criteria: CriteriaList)
}
