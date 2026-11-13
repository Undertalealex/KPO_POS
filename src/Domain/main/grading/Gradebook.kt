package pos.domain.grading

import pos.domain.criteria.CriterionId
import pos.domain.student.StudentId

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
        byCriterion[grade.criterionId] = grade
    }

    companion object {
        fun open(studentId: StudentId): Gradebook {
            return Gradebook(studentId)
        }
    }
}
