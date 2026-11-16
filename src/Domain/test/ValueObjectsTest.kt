package pos.domain

import pos.domain.criteria.CriterionName
import pos.domain.criteria.MaxScore
import pos.domain.criteria.Weight
import pos.domain.grading.Comment
import pos.domain.grading.Score
import pos.domain.shared.InvariantViolationException
import pos.domain.student.Student
import pos.domain.student.StudentId
import pos.domain.student.StudentName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValueObjectsTest {

    @Test
    fun `имя студента нормализуется и не может быть пустым`() {
        assertEquals("Alice Johnson", StudentName.of("  Alice    Johnson ").value)
        assertFailsWith<InvariantViolationException> { StudentName.of("   ") }
        assertFailsWith<InvariantViolationException> { StudentName.of("x".repeat(StudentName.MAX_LENGTH + 1)) }
    }

    @Test
    fun `объекты значений равны по значению`() {
        assertEquals(StudentName.of("Bob"), StudentName.of(" Bob "))
        assertEquals(Score.of(7.5), Score.of(7.5))
        assertTrue(CriterionName.of("Exam").sameAs(CriterionName.of("EXAM")))
    }

    @Test
    fun `сущности равны по идентичности, а не по атрибутам`() {
        val id = StudentId.generate()
        val before = Student(id, StudentName.of("Alice"))
        val after = Student(id, StudentName.of("Alice")).apply { rename(StudentName.of("Alice Smith")) }
        assertEquals(before, after, "тот же идентификатор даёт того же студента даже после переименования")

        val namesake = Student(StudentId.generate(), StudentName.of("Alice"))
        assertNotEquals(before, namesake, "одно имя, разные идентификаторы дают разных студентов")
    }

    @Test
    fun `максимум и вес должны быть положительными и конечными`() {
        assertFailsWith<InvariantViolationException> { MaxScore.of(0.0) }
        assertFailsWith<InvariantViolationException> { MaxScore.of(-5.0) }
        assertFailsWith<InvariantViolationException> { MaxScore.of(Double.POSITIVE_INFINITY) }
        assertFailsWith<InvariantViolationException> { Weight.of(0.0) }
        assertFailsWith<InvariantViolationException> { Weight.of(Double.NaN) }
    }

    @Test
    fun `балл не может быть отрицательным или NaN`() {
        assertFailsWith<InvariantViolationException> { Score.of(-0.5) }
        assertFailsWith<InvariantViolationException> { Score.of(Double.NaN) }
        assertEquals(0.0, Score.of(0.0).value)
    }

    @Test
    fun `пустой комментарий означает отсутствие комментария`() {
        assertNull(Comment.of("   "))
        assertNull(Comment.of(null))
        assertEquals("Well done", Comment.of(" Well done ")?.value)
    }
}
