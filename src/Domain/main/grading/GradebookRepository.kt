package pos.domain.grading

import pos.domain.student.StudentId

// порт репозитория для агрегатов Gradebook
interface GradebookRepository {
    fun findByStudent(studentId: StudentId): Gradebook?

    fun findAll(): List<Gradebook>

    fun save(gradebook: Gradebook)

    // у студента без оценок просто пустая ведомость
    fun forStudent(studentId: StudentId): Gradebook {
        return findByStudent(studentId) ?: Gradebook.open(studentId)
    }
}
