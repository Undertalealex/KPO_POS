package pos.domain.criteria

import pos.domain.shared.DomainException

class DuplicateCriterionException(name: CriterionName) :
    DomainException("Критерий '$name' уже есть в рубрикаторе")

class UnknownCriterionException(reference: String) :
    DomainException("Критерия '$reference' нет в рубрикаторе, оценку можно ставить только по критерию из списка")

// корень агрегата: рубрикатор курса
// это единственный источник ответа на вопрос, существует ли критерий, на него опирается фабрика оценок,
// чтобы охранять инвариант о том, что оценка ставится только по критерию из списка
// собственные инварианты: имена критериев уникальны без учёта регистра, идентификаторы тоже уникальны
// критерии можно добавлять, но нельзя удалять, потому что удаление сделало бы существующие оценки недействительными
class CriteriaList private constructor() {

    private val items = LinkedHashMap<CriterionId, Criterion>()

    val all: List<Criterion> get() = items.values.toList()

    val size: Int get() = items.size

    fun isEmpty(): Boolean {
        return items.isEmpty()
    }

    val totalWeight: Double get() = items.values.sumOf { it.weight.value }

    // добавляет новый критерий в список
    fun define(
        name: CriterionName,
        maxScore: MaxScore,
        weight: Weight,
        id: CriterionId = CriterionId.generate(),
    ): Criterion {
        return Criterion(id, name, maxScore, weight).also(::include)
    }

    fun find(id: CriterionId): Criterion? {
        return items[id]
    }

    fun findByName(name: CriterionName): Criterion? {
        return items.values.firstOrNull { it.name.sameAs(name) }
    }

    fun require(id: CriterionId): Criterion {
        return find(id) ?: throw UnknownCriterionException(id.value)
    }

    operator fun contains(id: CriterionId): Boolean {
        return items.containsKey(id)
    }

    // относительный вклад критерия в итог в диапазоне от 0 до 1
    fun shareOf(criterion: Criterion): Double {
        return criterion.weight.value / totalWeight
    }

    private fun include(criterion: Criterion) {
        if (items.containsKey(criterion.id) || items.values.any { it.name.sameAs(criterion.name) }) {
            throw DuplicateCriterionException(criterion.name)
        }
        items[criterion.id] = criterion
    }

    companion object {
        fun empty(): CriteriaList {
            return CriteriaList()
        }

        // восстанавливает агрегат из хранилища, те же инварианты проверяются заново
        fun restore(criteria: Iterable<Criterion>): CriteriaList {
            return CriteriaList().apply { criteria.forEach(::include) }
        }
    }
}
