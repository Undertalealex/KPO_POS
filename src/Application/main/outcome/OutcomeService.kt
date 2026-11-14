package pos.application.outcome

import pos.application.NotFoundException
import pos.domain.criteria.CriteriaListRepository
import pos.domain.grading.GradebookRepository
import pos.domain.outcome.Outcome
import pos.domain.outcome.OutcomeCalculator
import pos.domain.student.Student
import pos.domain.student.StudentId
import pos.domain.student.StudentRepository

// студент вместе с его итогом
data class StudentOutcome(val student: Student, val outcome: Outcome)

// сценарий расчёта итога: загружает агрегаты и передаёт правило доменной службе
class OutcomeService(
    private val students: StudentRepository,
    private val criteria: CriteriaListRepository,
    private val gradebooks: GradebookRepository,
    private val calculator: OutcomeCalculator,
) {

    fun outcomeOf(studentId: StudentId): StudentOutcome {
        val student = students.findById(studentId) ?: throw NotFoundException("Студент $studentId не зарегистрирован")
        return StudentOutcome(student, calculator.calculate(criteria.load(), gradebooks.forStudent(studentId)))
    }

    fun outcomes(): List<StudentOutcome> {
        val list = criteria.load()
        return students.findAll()
            .sortedBy { it.name.value.lowercase() }
            .map { StudentOutcome(it, calculator.calculate(list, gradebooks.forStudent(it.id))) }
    }
}
