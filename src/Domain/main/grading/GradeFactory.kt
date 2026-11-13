package pos.domain.grading

import pos.domain.criteria.CriteriaList
import pos.domain.criteria.Criterion
import pos.domain.criteria.CriterionId
import pos.domain.criteria.UnknownCriterionException
import pos.domain.shared.DomainException
import pos.domain.shared.formatNumber
import pos.domain.shared.invariant
import pos.domain.student.StudentId
import java.time.Clock
import java.time.LocalDate

class ScoreOutOfRangeException(criterion: Criterion, score: Double) :
    DomainException("Балл ${formatNumber(score)} выходит за пределы критерия '${criterion.name}': допустимо от 0 до ${criterion.maxScore}")

// фабрика (порождающий паттерн GoF): единственный способ создать оценку
// она связывает новую оценку с рубрикатором и проверяет оба инварианта до появления объекта:
// 1) критерий есть в рубрикаторе
// 2) балл лежит в диапазоне от 0 до maxScore этого критерия
// эта же фабрика восстанавливает оценки из хранилища, поэтому даже вручную изменённый файл данных
// не сможет протащить в модель некорректную оценку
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
        if (!criterion.accepts(score)) {
            throw ScoreOutOfRangeException(criterion, score)
        }

        val today = LocalDate.now(clock)
        val date = assessedOn ?: today
        invariant(!date.isAfter(today)) { "Дата оценки $date находится в будущем" }

        return Grade(studentId, criterion.id, Score.of(score), date, Comment.of(comment))
    }
}
