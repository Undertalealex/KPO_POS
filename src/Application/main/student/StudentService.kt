package pos.application.student

import pos.application.NotFoundException
import pos.application.StudentNameTakenException
import pos.domain.student.Student
import pos.domain.student.StudentId
import pos.domain.student.StudentName
import pos.domain.student.StudentRepository

// сценарии вокруг студентов: регистрация, переименование, список
class StudentService(private val students: StudentRepository) {

    fun register(rawName: String): Student {
        val name = StudentName.of(rawName)
        if (students.findByName(name) != null) {
            throw StudentNameTakenException(name.value)
        }
        return Student(StudentId.generate(), name).also(students::save)
    }

    fun rename(id: StudentId, rawName: String): Student {
        val student = get(id)
        val name = StudentName.of(rawName)
        val holder = students.findByName(name)
        if (holder != null && holder != student) {
            throw StudentNameTakenException(name.value)
        }
        student.rename(name)
        students.save(student)
        return student
    }

    fun get(id: StudentId): Student {
        return students.findById(id) ?: throw NotFoundException("Студент $id не зарегистрирован")
    }

    fun findByName(rawName: String): Student? {
        return students.findByName(StudentName.of(rawName))
    }

    fun all(): List<Student> {
        return students.findAll().sortedBy { it.name.value.lowercase() }
    }
}
