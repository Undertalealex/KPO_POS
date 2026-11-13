package pos.domain.criteria

import pos.domain.shared.DomainException

class UnknownCriterionException(reference: String) :
    DomainException("Критерия '$reference' нет в рубрикаторе, оценку можно ставить только по критерию из списка")

// корень агрегата: рубрикатор курса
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
        val criterion = Criterion(id, name, maxScore, weight)
        items[criterion.id] = criterion
        return criterion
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

    // относительный вклад критерия в итог
    fun shareOf(criterion: Criterion): Double {
        return criterion.weight.value / totalWeight
    }

    companion object {
        fun empty(): CriteriaList {
            return CriteriaList()
        }
    }
}
