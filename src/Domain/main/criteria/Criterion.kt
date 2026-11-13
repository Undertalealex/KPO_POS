package pos.domain.criteria

import pos.domain.grading.Score
import pos.domain.shared.Entity
import pos.domain.shared.formatNumber
import pos.domain.shared.invariant
import pos.domain.shared.normalizeName
import java.util.UUID

// объект значения: идентификатор критерия
@JvmInline
value class CriterionId(val value: String) {
    init {
        invariant(value.isNotBlank()) { "Идентификатор критерия не может быть пустым" }
    }

    override fun toString(): String {
        return value
    }

    companion object {
        fun generate(): CriterionId {
            return CriterionId(UUID.randomUUID().toString())
        }
    }
}

// объект значения: человекочитаемое имя критерия, например Homework или Exam
@JvmInline
value class CriterionName private constructor(val value: String) {

    fun sameAs(other: CriterionName): Boolean {
        return value.equals(other.value, ignoreCase = true)
    }

    override fun toString(): String {
        return value
    }

    companion object {
        const val MAX_LENGTH = 80

        fun of(raw: String): CriterionName {
            val normalized = normalizeName(raw)
            invariant(normalized.isNotEmpty()) { "Название критерия не может быть пустым" }
            invariant(normalized.length <= MAX_LENGTH) { "Название критерия не должно быть длиннее $MAX_LENGTH символов" }
            return CriterionName(normalized)
        }
    }
}

// объект значения: верхняя граница критерия, оценка должна лежать в диапазоне от 0 до maxScore
@JvmInline
value class MaxScore private constructor(val value: Double) {
    override fun toString(): String {
        return formatNumber(value)
    }

    companion object {
        fun of(value: Double): MaxScore {
            invariant(value.isFinite() && value > 0.0) { "Максимум критерия должен быть положительным числом, получено ${formatNumber(value)}" }
            return MaxScore(value)
        }
    }
}

// объект значения: вклад критерия в итог
// веса относительные, доля критерия равна weight делить на сумму весов, поэтому сумма не обязана быть равной 100
@JvmInline
value class Weight private constructor(val value: Double) {
    override fun toString(): String {
        return formatNumber(value)
    }

    companion object {
        fun of(value: Double): Weight {
            invariant(value.isFinite() && value > 0.0) { "Вес должен быть положительным числом, получено ${formatNumber(value)}" }
            return Weight(value)
        }
    }
}

// сущность: критерий, то есть то, за что ставят балл
// у критерия есть верхняя граница maxScore и вклад в итог weight
class Criterion(
    id: CriterionId,
    val name: CriterionName,
    val maxScore: MaxScore,
    val weight: Weight,
) : Entity<CriterionId>(id) {

    // инвариант о пределах критерия, выраженный самим критерием
    fun accepts(rawScore: Double): Boolean {
        return rawScore.isFinite() && rawScore >= 0.0 && rawScore <= maxScore.value
    }

    fun accepts(score: Score): Boolean {
        return accepts(score.value)
    }

    // балл как доля от максимума в диапазоне от 0 до 1
    fun normalize(score: Score): Double {
        return score.value / maxScore.value
    }

    override fun toString(): String {
        return "Criterion(id=$id, name=$name, max=$maxScore, weight=$weight)"
    }
}
