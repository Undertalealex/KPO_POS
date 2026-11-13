package pos.domain.criteria

import pos.domain.shared.Entity
import pos.domain.shared.formatNumber
import pos.domain.shared.invariant
import pos.domain.shared.normalizeName
import java.util.UUID

// объект значения: идентификатор критерия
@JvmInline
value class CriterionId(val value: String) {
    override fun toString(): String {
        return value
    }

    companion object {
        fun generate(): CriterionId {
            return CriterionId(UUID.randomUUID().toString())
        }
    }
}

// объект значения: человекочитаемое имя критерия
@JvmInline
value class CriterionName private constructor(val value: String) {

    fun sameAs(other: CriterionName): Boolean {
        return value.equals(other.value, ignoreCase = true)
    }

    override fun toString(): String {
        return value
    }

    companion object {
        fun of(raw: String): CriterionName {
            val normalized = normalizeName(raw)
            invariant(normalized.isNotEmpty()) { "Название критерия не может быть пустым" }
            return CriterionName(normalized)
        }
    }
}

// объект значения: верхняя граница критерия
@JvmInline
value class MaxScore(val value: Double) {
    override fun toString(): String {
        return formatNumber(value)
    }
}

// объект значения: вклад критерия в итог
@JvmInline
value class Weight(val value: Double) {
    override fun toString(): String {
        return formatNumber(value)
    }
}

// сущность: критерий, то есть то, за что ставят балл
class Criterion(
    id: CriterionId,
    val name: CriterionName,
    val maxScore: MaxScore,
    val weight: Weight,
) : Entity<CriterionId>(id) {

    fun accepts(rawScore: Double): Boolean {
        return rawScore.isFinite() && rawScore >= 0.0 && rawScore <= maxScore.value
    }

    override fun toString(): String {
        return "Criterion(id=$id, name=$name, max=$maxScore, weight=$weight)"
    }
}
