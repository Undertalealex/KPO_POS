package pos.domain.grading

import pos.domain.criteria.CriterionId
import pos.domain.shared.DomainException
import pos.domain.student.StudentId

class GradeAlreadyAssignedException(val studentId: StudentId, val criterionId: CriterionId) :
    DomainException("У студента уже есть оценка по этому критерию, измените её вместо повторного выставления")

class GradeNotFoundException(val studentId: StudentId, val criterionId: CriterionId) :
    DomainException("У студента нет оценки по этому критерию")

// корень агрегата: все оценки одного студента
class Gradebook private constructor(val studentId: StudentId) {

    private val byCriterion = LinkedHashMap<CriterionId, Grade>()

    val grades: List<Grade> get() = byCriterion.values.toList()

    fun isEmpty(): Boolean {
        return byCriterion.isEmpty()
    }

    fun gradeFor(criterionId: CriterionId): Grade? {
        return byCriterion[criterionId]
    }

    fun assign(grade: Grade) {
        if (byCriterion.containsKey(grade.criterionId)) {
            throw GradeAlreadyAssignedException(studentId, grade.criterionId)
        }
        byCriterion[grade.criterionId] = grade
    }

    // заменяет существующую оценку новым фактом и возвращает предыдущую
    fun change(grade: Grade): Grade {
        val previous = byCriterion[grade.criterionId] ?: throw GradeNotFoundException(studentId, grade.criterionId)
        byCriterion[grade.criterionId] = grade
        return previous
    }

    // отменяет оценку по критерию и возвращает отменённую
    fun cancel(criterionId: CriterionId): Grade {
        return byCriterion.remove(criterionId) ?: throw GradeNotFoundException(studentId, criterionId)
    }

    companion object {
        fun open(studentId: StudentId): Gradebook {
            return Gradebook(studentId)
        }
    }
}
