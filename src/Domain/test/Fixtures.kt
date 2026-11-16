package pos.domain

import pos.domain.criteria.CriteriaList
import pos.domain.criteria.Criterion
import pos.domain.criteria.CriterionName
import pos.domain.criteria.MaxScore
import pos.domain.criteria.Weight
import pos.domain.grading.GradeFactory
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

object Fixtures {
    val clock: Clock = Clock.fixed(Instant.parse("2026-11-22T10:00:00Z"), ZoneOffset.UTC)
    val today: LocalDate = LocalDate.now(clock)
    val factory = GradeFactory(clock)

    // Homework с максимумом 10 и весом 3, Midterm с максимумом 20 и весом 3, Exam с максимумом 100 и весом 4
    fun criteria(): CriteriaList {
        return CriteriaList.empty().apply {
            define(CriterionName.of("Homework"), MaxScore.of(10.0), Weight.of(3.0))
            define(CriterionName.of("Midterm"), MaxScore.of(20.0), Weight.of(3.0))
            define(CriterionName.of("Exam"), MaxScore.of(100.0), Weight.of(4.0))
        }
    }

    fun CriteriaList.named(name: String): Criterion {
        return findByName(CriterionName.of(name))!!
    }
}
