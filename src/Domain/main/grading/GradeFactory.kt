package pos.domain.grading

import pos.domain.criteria.CriteriaList
import pos.domain.criteria.CriterionId
import pos.domain.criteria.UnknownCriterionException
import pos.domain.student.StudentId
import java.time.Clock
import java.time.LocalDate

// фабрика: единая точка создания оценки
class GradeFactory(private val clock: Clock = Clock.systemDefaultZone()) {

    fun assess(
        criteria: CriteriaList,
        studentId: StudentId,
        criterionId: CriterionId,
        score: Double,
        assessedOn: LocalDate? = null,
        comment: String? = null,
    ): Grade {
        val criterion = criteria.find(criterionId) ?: throw UnknownCriterionException(criterionId.value)
        val date = assessedOn ?: LocalDate.now(clock)

        return Grade(studentId, criterion.id, Score(score), date, Comment.of(comment))
    }
}
