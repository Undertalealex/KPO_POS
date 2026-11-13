package pos.domain.outcome

import pos.domain.criteria.CriterionId
import pos.domain.criteria.CriterionName
import pos.domain.criteria.MaxScore
import pos.domain.grading.Score
import pos.domain.student.StudentId

// объект значения: вклад одного критерия в итог
// weightShare это относительный вес критерия в диапазоне от 0 до 1, а contribution измеряется в процентных пунктах
data class OutcomeLine(
    val criterionId: CriterionId,
    val criterionName: CriterionName,
    val maxScore: MaxScore,
    val weightShare: Double,
    val score: Score?,
) {
    val isGraded: Boolean get() = score != null

    val contribution: Double
        get() = if (score == null) {
            0.0
        } else {
            weightShare * (score.value / maxScore.value) * 100.0
        }
}

// объект значения: итог, то есть результат студента, выведенный из всех критериев и его оценок
// итог никогда не хранится и не вводится руками, его может создать только OutcomeCalculator
@ConsistentCopyVisibility
data class Outcome internal constructor(
    val studentId: StudentId,
    val lines: List<OutcomeLine>,
) {
    // взвешенный результат в процентах от 0 до 100, отсутствующая оценка считается нулём
    val percent: Double get() = lines.sumOf { it.contribution }

    // истина, когда у студента есть оценка по каждому критерию из списка
    val isComplete: Boolean get() = lines.all { it.isGraded }

    val missing: List<CriterionName> get() = lines.filterNot { it.isGraded }.map { it.criterionName }
}
