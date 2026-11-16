package pos.application

import pos.domain.criteria.CriteriaList
import pos.domain.criteria.CriteriaListRepository
import pos.domain.grading.Gradebook
import pos.domain.grading.GradebookRepository
import pos.domain.student.Student
import pos.domain.student.StudentId
import pos.domain.student.StudentName
import pos.domain.student.StudentRepository

// тестовые заглушки портов репозиториев, прикладной слой тестируется без инфраструктуры
class InMemoryStudents : StudentRepository {
    private val items = LinkedHashMap<StudentId, Student>()
    override fun save(student: Student) { items[student.id] = student }
    override fun findById(id: StudentId): Student? {
        return items[id]
    }

    override fun findByName(name: StudentName): Student? {
        return items.values.firstOrNull { it.name.sameAs(name) }
    }

    override fun findAll(): List<Student> {
        return items.values.toList()
    }
}

class InMemoryCriteria : CriteriaListRepository {
    private var list = CriteriaList.empty()
    override fun load(): CriteriaList {
        return list
    }
    override fun save(criteria: CriteriaList) { list = criteria }
}

class InMemoryGradebooks : GradebookRepository {
    private val items = LinkedHashMap<StudentId, Gradebook>()
    override fun findByStudent(studentId: StudentId): Gradebook? {
        return items[studentId]
    }

    override fun findAll(): List<Gradebook> {
        return items.values.toList()
    }
    override fun save(gradebook: Gradebook) { items[gradebook.studentId] = gradebook }
}
