package pos.domain

import pos.domain.Fixtures.named
import pos.domain.criteria.CriteriaList
import pos.domain.criteria.CriterionName
import pos.domain.criteria.MaxScore
import pos.domain.criteria.Weight
import pos.domain.grading.Gradebook
import pos.domain.outcome.EmptyCriteriaListException
import pos.domain.outcome.InconsistentGradebookException
import pos.domain.outcome.OutcomeCalculator
import pos.domain.student.StudentId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// инвариант 3: итог выводится из текущего рубрикатора и оценок
class OutcomeCalculatorTest {

    private val calculator = OutcomeCalculator()
    private val criteria = Fixtures.criteria()
    private val student = StudentId.generate()

    private fun gradebook(vararg scores: Pair<String, Double>): Gradebook {
        return Gradebook.restore(
            student,
            scores.map { (name, score) -> Fixtures.factory.assess(criteria, student, criteria.named(name).id, score) },
        )
    }

    @Test
    fun `взвешенный итог по всем критериям`() {
        // 0.3 * 9/10 + 0.3 * 17.5/20 + 0.4 * 88/100 = 0.27 + 0.2625 + 0.352 = 88.45 процентов
        val outcome = calculator.calculate(criteria, gradebook("Homework" to 9.0, "Midterm" to 17.5, "Exam" to 88.0))
        assertEquals(88.45, outcome.percent, 1e-9)
        assertTrue(outcome.isComplete)
    }

    @Test
    fun `отсутствующие оценки считаются нулём и делают итог неполным`() {
        val outcome = calculator.calculate(criteria, gradebook("Homework" to 10.0))
        assertEquals(30.0, outcome.percent, 1e-9)
        assertFalse(outcome.isComplete)
        assertEquals(listOf("Midterm", "Exam"), outcome.missing.map { it.value })
    }

    @Test
    fun `максимальные баллы дают ровно 100 процентов`() {
        val outcome = calculator.calculate(criteria, gradebook("Homework" to 10.0, "Midterm" to 20.0, "Exam" to 100.0))
        assertEquals(100.0, outcome.percent, 1e-9)
    }

    @Test
    fun `без критериев итог не считается`() {
        assertFailsWith<EmptyCriteriaListException> { calculator.calculate(CriteriaList.empty(), Gradebook.open(student)) }
    }

    @Test
    fun `оценки, не соответствующие текущему рубрикатору, отклоняются`() {
        val other = CriteriaList.empty().apply { define(CriterionName.of("Essay"), MaxScore.of(10.0), Weight.of(1.0)) }
        val foreignGrade = Fixtures.factory.assess(other, student, other.named("Essay").id, 8.0)
        val book = Gradebook.restore(student, listOf(foreignGrade))
        assertFailsWith<InconsistentGradebookException> { calculator.calculate(criteria, book) }
    }
}
