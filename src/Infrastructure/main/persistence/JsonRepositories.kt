package pos.infrastructure.persistence

import pos.domain.criteria.CriteriaList
import pos.domain.criteria.CriteriaListRepository
import pos.domain.grading.Gradebook
import pos.domain.grading.GradebookRepository
import pos.domain.student.Student
import pos.domain.student.StudentId
import pos.domain.student.StudentName
import pos.domain.student.StudentRepository

// адаптеры портов репозиториев домена поверх хранилища в json

class JsonStudentRepository(
    private val store: PosDocumentStore,
    private val mapper: PersistenceMapper,
) : StudentRepository {

    override fun save(student: Student) {
        store.update { doc ->
            val record = mapper.toRecord(student)
            val exists = doc.students.any { it.id == record.id }
            doc.copy(
                students = if (exists) {
                    doc.students.map {
                        if (it.id == record.id) {
                            record
                        } else {
                            it
                        }
                    }
                } else {
                    doc.students + record
                },
            )
        }
    }

    override fun findById(id: StudentId): Student? {
        return store.read().students.firstOrNull { it.id == id.value }?.let(mapper::toDomain)
    }

    override fun findByName(name: StudentName): Student? {
        return findAll().firstOrNull { it.name.sameAs(name) }
    }

    override fun findAll(): List<Student> {
        return store.read().students.map(mapper::toDomain)
    }
}

class JsonCriteriaListRepository(
    private val store: PosDocumentStore,
    private val mapper: PersistenceMapper,
) : CriteriaListRepository {

    override fun load(): CriteriaList {
        return mapper.toCriteriaList(store.read().criteria)
    }

    override fun save(criteria: CriteriaList) {
        store.update { it.copy(criteria = mapper.toRecords(criteria)) }
    }
}

class JsonGradebookRepository(
    private val store: PosDocumentStore,
    private val mapper: PersistenceMapper,
) : GradebookRepository {

    override fun findByStudent(studentId: StudentId): Gradebook? {
        val doc = store.read()
        val records = doc.grades.filter { it.studentId == studentId.value }
        if (records.isEmpty()) {
            return null
        }
        return mapper.toGradebook(studentId, records, mapper.toCriteriaList(doc.criteria))
    }

    override fun findAll(): List<Gradebook> {
        val doc = store.read()
        val criteria = mapper.toCriteriaList(doc.criteria)
        return doc.grades.groupBy { it.studentId }
            .map { (studentId, records) -> mapper.toGradebook(StudentId(studentId), records, criteria) }
    }

    override fun save(gradebook: Gradebook) {
        store.update { doc ->
            doc.copy(grades = doc.grades.filterNot { it.studentId == gradebook.studentId.value } + mapper.toRecords(gradebook))
        }
    }
}
