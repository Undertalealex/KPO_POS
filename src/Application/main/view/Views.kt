package pos.application.view

import pos.domain.criteria.CriteriaList
import pos.domain.criteria.Criterion
import pos.domain.grading.Grade
import pos.domain.outcome.Outcome
import pos.domain.student.Student
import java.time.LocalDate

// модели чтения для внешнего мира (консоль, экспортёры)
// это намеренно простые данные, внешние слои не получают доменные объекты, которыми можно злоупотребить

data class StudentView(val id: String, val name: String)

data class CriterionView(
    val id: String,
    val name: String,
    val maxScore: Double,
    val weight: Double,
    val sharePercent: Double,
)

data class GradeView(
    val studentId: String,
    val studentName: String,
    val criterionId: String,
    val criterionName: String,
    val score: Double,
    val maxScore: Double,
    val date: LocalDate,
    val comment: String?,
)

data class OutcomeLineView(
    val criterionName: String,
    val score: Double?,
    val maxScore: Double,
    val sharePercent: Double,
    val contribution: Double,
)

data class OutcomeView(
    val studentId: String,
    val studentName: String,
    val percent: Double,
    val complete: Boolean,
    val missing: List<String>,
    val lines: List<OutcomeLineView>,
)

// преобразование домена в представление собрано в одном месте
object Views {

    fun of(student: Student): StudentView {
        return StudentView(student.id.value, student.name.value)
    }

    fun of(criterion: Criterion, list: CriteriaList): CriterionView {
        return CriterionView(
            id = criterion.id.value,
            name = criterion.name.value,
            maxScore = criterion.maxScore.value,
            weight = criterion.weight.value,
            sharePercent = list.shareOf(criterion) * 100.0,
        )
    }

    fun of(list: CriteriaList): List<CriterionView> {
        return list.all.map { of(it, list) }
    }

    fun of(grade: Grade, student: Student, criterion: Criterion): GradeView {
        return GradeView(
            studentId = student.id.value,
            studentName = student.name.value,
            criterionId = criterion.id.value,
            criterionName = criterion.name.value,
            score = grade.score.value,
            maxScore = criterion.maxScore.value,
            date = grade.assessedOn,
            comment = grade.comment?.value,
        )
    }

    fun of(outcome: Outcome, student: Student): OutcomeView {
        return OutcomeView(
            studentId = student.id.value,
            studentName = student.name.value,
            percent = outcome.percent,
            complete = outcome.isComplete,
            missing = outcome.missing.map { it.value },
            lines = outcome.lines.map {
                OutcomeLineView(
                    criterionName = it.criterionName.value,
                    score = it.score?.value,
                    maxScore = it.maxScore.value,
                    sharePercent = it.weightShare * 100.0,
                    contribution = it.contribution,
                )
            },
        )
    }
}
