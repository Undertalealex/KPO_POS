package pos.domain

import pos.domain.Fixtures.named
import pos.domain.criteria.CriterionId
import pos.domain.criteria.UnknownCriterionException
import pos.domain.grading.ScoreOutOfRangeException
import pos.domain.shared.InvariantViolationException
import pos.domain.student.StudentId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// инварианты 1 и 2: балл не выходит за пределы критерия, и оценка ставится только по критерию из списка
class GradeFactoryTest {

    private val criteria = Fixtures.criteria()
    private val homework = criteria.named("Homework")
    private val student = StudentId.generate()

    @Test
    fun `принимает баллы на границах диапазона`() {
        assertEquals(0.0, Fixtures.factory.assess(criteria, student, homework.id, 0.0).score.value)
        assertEquals(10.0, Fixtures.factory.assess(criteria, student, homework.id, 10.0).score.value)
    }

    @Test
    fun `отклоняет балл выше максимума критерия`() {
        val error = assertFailsWith<ScoreOutOfRangeException> {
            Fixtures.factory.assess(criteria, student, homework.id, 10.01)
        }
        assertEquals("Балл 10.01 выходит за пределы критерия 'Homework': допустимо от 0 до 10", error.message)
    }

    @Test
    fun `отклоняет отрицательный или нечисловой балл`() {
        assertFailsWith<ScoreOutOfRangeException> { Fixtures.factory.assess(criteria, student, homework.id, -1.0) }
        assertFailsWith<ScoreOutOfRangeException> { Fixtures.factory.assess(criteria, student, homework.id, Double.NaN) }
    }

    @Test
    fun `отклоняет критерий, которого нет в рубрикаторе`() {
        assertFailsWith<UnknownCriterionException> {
            Fixtures.factory.assess(criteria, student, CriterionId.generate(), 5.0)
        }
    }

    @Test
    fun `критерий из другого рубрикатора тоже не принимается`() {
        val foreign = Fixtures.criteria().named("Homework") // то же имя, другая идентичность
        assertFailsWith<UnknownCriterionException> { Fixtures.factory.assess(criteria, student, foreign.id, 5.0) }
    }

    @Test
    fun `дата по умолчанию сегодняшняя и не может быть в будущем`() {
        assertEquals(Fixtures.today, Fixtures.factory.assess(criteria, student, homework.id, 5.0).assessedOn)
        assertFailsWith<InvariantViolationException> {
            Fixtures.factory.assess(criteria, student, homework.id, 5.0, assessedOn = Fixtures.today.plusDays(1))
        }
    }
}
