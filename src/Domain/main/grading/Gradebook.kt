package pos.domain.grading

import pos.domain.criteria.CriterionId
import pos.domain.shared.DomainException
import pos.domain.shared.invariant
import pos.domain.student.StudentId

class GradeAlreadyAssignedException(val studentId: StudentId, val criterionId: CriterionId) :
    DomainException("У студента уже есть оценка по этому критерию, измените её вместо повторного выставления")

class GradeNotFoundException(val studentId: StudentId, val criterionId: CriterionId) :
    DomainException("У студента нет оценки по этому критерию")

// корень агрегата: gradebook, то есть все оценки одного студента
// граница согласованности: в одной ведомости не больше одной оценки на критерий,
// и каждая оценка принадлежит студенту этой ведомости
// оценки добавляются, изменяются и отменяются только через корень, а не правкой оценки на месте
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
        checkOwner(grade)
        if (byCriterion.containsKey(grade.criterionId)) {
            throw GradeAlreadyAssignedException(studentId, grade.criterionId)
        }
        byCriterion[grade.criterionId] = grade
    }

    // заменяет существующую оценку новым фактом и возвращает предыдущую
    fun change(grade: Grade): Grade {
        checkOwner(grade)
        val previous = byCriterion[grade.criterionId] ?: throw GradeNotFoundException(studentId, grade.criterionId)
        byCriterion[grade.criterionId] = grade
        return previous
    }

    // отменяет оценку по критерию и возвращает отменённую
    fun cancel(criterionId: CriterionId): Grade {
        return byCriterion.remove(criterionId) ?: throw GradeNotFoundException(studentId, criterionId)
    }

    private fun checkOwner(grade: Grade) {
        invariant(grade.studentId == studentId) {
            "Оценку студента ${grade.studentId} нельзя положить в ведомость студента $studentId"
        }
    }

    companion object {
        fun open(studentId: StudentId): Gradebook {
            return Gradebook(studentId)
        }

        fun restore(studentId: StudentId, grades: Iterable<Grade>): Gradebook {
            return open(studentId).apply { grades.forEach(::assign) }
        }
    }
}
