package pos.application.grading

import pos.application.NotFoundException
import pos.domain.criteria.CriteriaListRepository
import pos.domain.criteria.CriterionId
import pos.domain.grading.Grade
import pos.domain.grading.GradeFactory
import pos.domain.grading.Gradebook
import pos.domain.grading.GradebookRepository
import pos.domain.student.StudentId
import pos.domain.student.StudentRepository
import java.time.LocalDate

// входные данные сценариев выставления и изменения оценки
data class GradeCommand(
    val studentId: StudentId,
    val criterionId: CriterionId,
    val score: Double,
    val date: LocalDate? = null,
    val comment: String? = null,
)

// сценарий выставления оценки и его соседи: изменение и отмена
// служба только оркестрирует: загружает агрегаты, просит фабрику создать корректную оценку,
// отдаёт её ведомости и сохраняет, а все правила проверяют доменные объекты
class GradingService(
    private val students: StudentRepository,
    private val criteria: CriteriaListRepository,
    private val gradebooks: GradebookRepository,
    private val factory: GradeFactory,
) {

    fun assign(command: GradeCommand): Grade {
        val gradebook = gradebookOf(command.studentId)
        val grade = evaluate(command)
        gradebook.assign(grade)
        gradebooks.save(gradebook)
        return grade
    }

    fun change(command: GradeCommand): Grade {
        val gradebook = gradebookOf(command.studentId)
        val grade = evaluate(command)
        gradebook.change(grade)
        gradebooks.save(gradebook)
        return grade
    }

    fun cancel(studentId: StudentId, criterionId: CriterionId): Grade {
        val gradebook = gradebookOf(studentId)
        val cancelled = gradebook.cancel(criterionId)
        gradebooks.save(gradebook)
        return cancelled
    }

    fun hasGrade(studentId: StudentId, criterionId: CriterionId): Boolean {
        return gradebookOf(studentId).gradeFor(criterionId) != null
    }

    fun gradebookOf(studentId: StudentId): Gradebook {
        students.findById(studentId) ?: throw NotFoundException("Студент $studentId не зарегистрирован")
        return gradebooks.forStudent(studentId)
    }

    fun allGradebooks(): List<Gradebook> {
        return gradebooks.findAll()
    }

    private fun evaluate(command: GradeCommand): Grade {
        return factory.assess(
            criteria = criteria.load(),
            studentId = command.studentId,
            criterionId = command.criterionId,
            score = command.score,
            assessedOn = command.date,
            comment = command.comment,
        )
    }
}
