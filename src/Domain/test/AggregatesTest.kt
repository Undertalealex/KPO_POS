package pos.domain

import pos.domain.Fixtures.named
import pos.domain.criteria.CriteriaList
import pos.domain.criteria.Criterion
import pos.domain.criteria.CriterionId
import pos.domain.criteria.CriterionName
import pos.domain.criteria.DuplicateCriterionException
import pos.domain.criteria.MaxScore
import pos.domain.criteria.Weight
import pos.domain.grading.Grade
import pos.domain.grading.GradeAlreadyAssignedException
import pos.domain.grading.GradeNotFoundException
import pos.domain.grading.Gradebook
import pos.domain.shared.InvariantViolationException
import pos.domain.student.StudentId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CriteriaListTest {

    @Test
    fun `имена критериев уникальны без учёта регистра`() {
        val list = Fixtures.criteria()
        assertFailsWith<DuplicateCriterionException> {
            list.define(CriterionName.of("homework"), MaxScore.of(5.0), Weight.of(1.0))
        }
        assertEquals(3, list.size)
    }

    @Test
    fun `восстановление из хранилища заново проверяет инварианты`() {
        val a = Criterion(CriterionId("1"), CriterionName.of("Exam"), MaxScore.of(10.0), Weight.of(1.0))
        val b = Criterion(CriterionId("2"), CriterionName.of("EXAM"), MaxScore.of(10.0), Weight.of(1.0))
        assertFailsWith<DuplicateCriterionException> { CriteriaList.restore(listOf(a, b)) }
    }

    @Test
    fun `доли считаются из относительных весов`() {
        val list = Fixtures.criteria()
        assertEquals(0.3, list.shareOf(list.named("Homework")), 1e-9)
        assertEquals(0.4, list.shareOf(list.named("Exam")), 1e-9)
    }
}

class GradebookTest {

    private val criteria = Fixtures.criteria()
    private val homework = criteria.named("Homework")
    private val student = StudentId.generate()
    private val book = Gradebook.open(student)

    private fun grade(score: Double, criterion: Criterion = homework, owner: StudentId = student): Grade {
        return Fixtures.factory.assess(criteria, owner, criterion.id, score)
    }

    @Test
    fun `одна оценка на критерий, вторая должна быть изменением`() {
        book.assign(grade(7.0))
        assertFailsWith<GradeAlreadyAssignedException> { book.assign(grade(9.0)) }
        assertEquals(7.0, book.gradeFor(homework.id)?.score?.value)
    }

    @Test
    fun `изменение заменяет факт и возвращает предыдущий`() {
        book.assign(grade(7.0))
        val previous = book.change(grade(9.0))
        assertEquals(7.0, previous.score.value)
        assertEquals(9.0, book.gradeFor(homework.id)?.score?.value)
    }

    @Test
    fun `нельзя изменить или отменить несуществующую оценку`() {
        assertFailsWith<GradeNotFoundException> { book.change(grade(5.0)) }
        assertFailsWith<GradeNotFoundException> { book.cancel(homework.id) }
    }

    @Test
    fun `отмена удаляет оценку`() {
        book.assign(grade(5.0))
        book.cancel(homework.id)
        assertNull(book.gradeFor(homework.id))
        assertTrue(book.isEmpty())
    }

    @Test
    fun `оценка другого студента не попадает в эту ведомость`() {
        assertFailsWith<InvariantViolationException> { book.assign(grade(5.0, owner = StudentId.generate())) }
    }
}
