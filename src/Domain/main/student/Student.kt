package pos.domain.student

import pos.domain.shared.Entity
import pos.domain.shared.invariant
import pos.domain.shared.normalizeName
import java.util.UUID

// объект значения: идентификатор студента
@JvmInline
value class StudentId(val value: String) {
    override fun toString(): String {
        return value
    }

    companion object {
        fun generate(): StudentId {
            return StudentId(UUID.randomUUID().toString())
        }
    }
}

// объект значения: имя студента, всегда нормализованное и не пустое
@JvmInline
value class StudentName private constructor(val value: String) {

    // имена сравниваются без учёта регистра при поиске дубликатов
    fun sameAs(other: StudentName): Boolean {
        return value.equals(other.value, ignoreCase = true)
    }

    override fun toString(): String {
        return value
    }

    companion object {
        fun of(raw: String): StudentName {
            val normalized = normalizeName(raw)
            invariant(normalized.isNotEmpty()) { "Имя студента не может быть пустым" }
            return StudentName(normalized)
        }
    }
}

// сущность и корень агрегата: студент, которого оценивают
class Student(id: StudentId, name: StudentName) : Entity<StudentId>(id) {

    var name: StudentName = name
        private set

    fun rename(newName: StudentName) {
        name = newName
    }

    override fun toString(): String {
        return "Student(id=$id, name=$name)"
    }
}
