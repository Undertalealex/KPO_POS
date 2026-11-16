package pos.bootstrap

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import pos.application.facade.PosFacade
import pos.domain.grading.ScoreOutOfRangeException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// контейнер внедрения зависимостей собирает весь граф, а фасад работает от начала до конца, хранение в памяти и без консоли
@SpringBootTest(properties = ["pos.console.enabled=false", "pos.storage.file=memory"])
class CompositionRootTest {

    @Autowired
    lateinit var facade: PosFacade

    @Test
    fun `контейнер собирает все слои за фасадом`() {
        val ann = facade.registerStudent("Ann")
        val exam = facade.addCriterion("Exam", 100.0, 1.0)
        facade.assignGrade(ann.id, exam.id, 72.0)

        assertEquals(72.0, facade.outcomeOf(ann.id).percent, 1e-9)
        assertFailsWith<ScoreOutOfRangeException> { facade.changeGrade(ann.id, exam.id, 101.0) }
        assertEquals(setOf("csv", "json"), facade.importFormats())
        assertEquals(setOf("csv", "json"), facade.exportFormats())
    }
}
