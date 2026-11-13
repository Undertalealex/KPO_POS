package pos.domain.outcome

import pos.domain.criteria.CriteriaList
import pos.domain.grading.Gradebook
import pos.domain.shared.DomainException

class EmptyCriteriaListException :
    DomainException("Нельзя посчитать итог, рубрикатор пуст")

class InconsistentGradebookException(message: String) : DomainException(message)

// доменная служба: считает итог
// правило требует два агрегата сразу (рубрикатор и ведомость студента), поэтому не принадлежит ни одному из них
// перед расчётом служба заново проверяет, что оценки допустимы по текущему рубрикатору
// формула: сумма по критериям от произведения доли веса на отношение балла к максимуму, всё умножается на 100,
// отсутствующие оценки считаются нулём
class OutcomeCalculator {

    fun calculate(criteria: CriteriaList, gradebook: Gradebook): Outcome {
        if (criteria.isEmpty()) {
            throw EmptyCriteriaListException()
        }

        for (grade in gradebook.grades) {
            val criterion = criteria.find(grade.criterionId)
                ?: throw InconsistentGradebookException(
                    "Оценка студента ${gradebook.studentId} ссылается на критерий ${grade.criterionId}, которого нет в рубрикаторе",
                )
            if (!criterion.accepts(grade.score)) {
                throw InconsistentGradebookException(
                    "Балл ${grade.score} студента ${gradebook.studentId} выходит за пределы критерия '${criterion.name}'",
                )
            }
        }

        val lines = criteria.all.map { criterion ->
            OutcomeLine(
                criterionId = criterion.id,
                criterionName = criterion.name,
                maxScore = criterion.maxScore,
                weightShare = criteria.shareOf(criterion),
                score = gradebook.gradeFor(criterion.id)?.score,
            )
        }
        return Outcome(gradebook.studentId, lines)
    }
}
