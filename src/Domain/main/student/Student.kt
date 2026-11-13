package pos.domain.student

import pos.domain.shared.Entity
import pos.domain.shared.invariant
import pos.domain.shared.normalizeName
import java.util.UUID

// объект значения: идентификатор студента
@JvmInline
value class StudentId(val value: String) {
    init {
        invariant(value.isNotBlank()) { "Идентификатор студента не может быть пустым" }
    }

    override fun toString(): String {
        return value
    }

    companion object {
        fun generate(): StudentId {
            return StudentId(UUID.randomUUID().toString())
        }
    }
}

// объект значения: имя студента, всегда нормализованное, не пустое и ограниченное по длине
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
        const val MAX_LENGTH = 100

        fun of(raw: String): StudentName {
            val normalized = normalizeName(raw)
            invariant(normalized.isNotEmpty()) { "Имя студента не может быть пустым" }
            invariant(normalized.length <= MAX_LENGTH) { "Имя студента не должно быть длиннее $MAX_LENGTH символов" }
            return StudentName(normalized)
        }
    }
}

// сущность и корень агрегата: студент, которого оценивают
// идентичность сохраняется при смене имени, а оценки ссылаются на студента по StudentId, а не по имени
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
