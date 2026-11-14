package pos.application.facade

import pos.application.criteria.CriteriaService
import pos.application.grading.GradeCommand
import pos.application.grading.GradingService
import pos.application.outcome.OutcomeService
import pos.application.student.StudentService
import pos.application.view.CriterionView
import pos.application.view.GradeView
import pos.application.view.OutcomeView
import pos.application.view.StudentView
import pos.application.view.Views
import pos.domain.criteria.CriterionId
import pos.domain.grading.Grade
import pos.domain.student.StudentId
import java.time.LocalDate

// фасад: единая точка входа в сценарии студентов, критериев, оценок и итогов
class PosFacade(
    private val students: StudentService,
    private val criteria: CriteriaService,
    private val grading: GradingService,
    private val outcomes: OutcomeService,
) {

    // студенты

    fun registerStudent(name: String): StudentView {
        return Views.of(students.register(name))
    }

    fun renameStudent(studentId: String, newName: String): StudentView {
        return Views.of(students.rename(StudentId(studentId), newName))
    }

    fun students(): List<StudentView> {
        return students.all().map(Views::of)
    }

    // критерии

    fun addCriterion(name: String, maxScore: Double, weight: Double): CriterionView {
        val created = criteria.define(name, maxScore, weight)
        return Views.of(created, criteria.current())
    }

    fun criteria(): List<CriterionView> {
        return Views.of(criteria.current())
    }

    // оценки

    fun assignGrade(
        studentId: String,
        criterionId: String,
        score: Double,
        comment: String? = null,
        date: LocalDate? = null,
    ): GradeView {
        return toView(grading.assign(command(studentId, criterionId, score, comment, date)))
    }

    fun changeGrade(
        studentId: String,
        criterionId: String,
        score: Double,
        comment: String? = null,
        date: LocalDate? = null,
    ): GradeView {
        return toView(grading.change(command(studentId, criterionId, score, comment, date)))
    }

    // возвращает отменённую оценку
    fun cancelGrade(studentId: String, criterionId: String): GradeView {
        return toView(grading.cancel(StudentId(studentId), CriterionId(criterionId)))
    }

    // оценки одного студента или всех, если studentId равен null
    fun grades(studentId: String? = null): List<GradeView> {
        val list = criteria.current()
        val byId = students.all().associateBy { it.id }
        val books = if (studentId == null) {
            grading.allGradebooks()
        } else {
            listOf(grading.gradebookOf(StudentId(studentId)))
        }
        return books.flatMap { book ->
            val student = byId[book.studentId] ?: return@flatMap emptyList()
            book.grades.map { Views.of(it, student, list.require(it.criterionId)) }
        }.sortedWith(compareBy({ it.studentName.lowercase() }, { it.criterionName.lowercase() }))
    }

    // итог

    fun outcomeOf(studentId: String): OutcomeView {
        return outcomes.outcomeOf(StudentId(studentId)).let { Views.of(it.outcome, it.student) }
    }

    fun outcomes(): List<OutcomeView> {
        return outcomes.outcomes().map { Views.of(it.outcome, it.student) }
    }

    // вспомогательные методы

    private fun command(studentId: String, criterionId: String, score: Double, comment: String?, date: LocalDate?): GradeCommand {
        return GradeCommand(StudentId(studentId), CriterionId(criterionId), score, date, comment)
    }

    private fun toView(grade: Grade): GradeView {
        return Views.of(grade, students.get(grade.studentId), criteria.current().require(grade.criterionId))
    }
}
