package pos.infrastructure.console

import pos.application.ApplicationException
import pos.application.facade.PosFacade
import pos.domain.shared.DomainException
import java.nio.file.Files
import java.nio.file.Path

// сценарная демонстрация, которая идёт через тот же PosFacade, что и интерактивное меню:
// добавить студентов и критерии, выставить оценки, импортировать ведомость, получить итог и экспортировать его
// попутно демо намеренно пытается нарушить правила домена, чтобы показать, что модель отказывает
class DemoScenario(
    private val facade: PosFacade,
    private val io: ConsoleIO,
    private val sampleStatement: Path = Path.of("samples", "statement.csv"),
    private val exportDirectory: Path = Path.of("out"),
) {
    private val render = ConsoleRenderer(io)
    private var step = 0

    fun run() {
        title("Демонстрация POS")

        step("Добавляем студентов")
        val alice = facade.registerStudent("Alice Johnson")
        val bob = facade.registerStudent("Bob Smith")
        val carol = facade.registerStudent("Carol White")
        render.students(facade.students())

        step("Добавляем критерии: название, максимум и вес")
        val homework = facade.addCriterion("Домашняя работа", maxScore = 10.0, weight = 3.0)
        val midterm = facade.addCriterion("Контрольная работа", maxScore = 20.0, weight = 3.0)
        val exam = facade.addCriterion("Экзамен", maxScore = 100.0, weight = 4.0)
        render.criteria(facade.criteria())

        step("Выставляем оценки")
        facade.assignGrade(alice.id, homework.id, 9.0, "Аккуратно и в срок")
        facade.assignGrade(alice.id, midterm.id, 17.5)
        facade.assignGrade(alice.id, exam.id, 88.0)
        facade.assignGrade(bob.id, homework.id, 6.0)
        facade.assignGrade(bob.id, midterm.id, 12.0, "Рекомендована пересдача")
        facade.assignGrade(carol.id, homework.id, 10.0)
        render.grades(facade.grades())

        step("Домен охраняет свои инварианты")
        attempt("Балл выше максимума критерия (25 из 20)") { facade.assignGrade(carol.id, midterm.id, 25.0) }
        attempt("Отрицательный балл (-1 из 10)") { facade.assignGrade(bob.id, homework.id, -1.0) }
        attempt("Критерий, которого нет в рубрикаторе") { facade.assignGrade(carol.id, "нет-такого-критерия", 5.0) }
        attempt("Вторая оценка по тому же критерию") { facade.assignGrade(alice.id, homework.id, 7.0) }
        attempt("Повторяющееся название критерия") { facade.addCriterion("домашняя работа", 10.0, 1.0) }

        step("Изменяем и отменяем оценки")
        val changed = facade.changeGrade(bob.id, midterm.id, 15.0, "Пересдача сдана")
        io.ok("Контрольная работа у ${changed.studentName} изменена на ${plainNumber(changed.score)}")
        facade.assignGrade(carol.id, midterm.id, 3.0, "Работа другого студента")
        facade.cancelGrade(carol.id, midterm.id)
        io.ok("Ошибочно выставленная контрольная работа у Carol White отменена")

        if (Files.isRegularFile(sampleStatement)) {
            step("Импортируем ведомость csv, это шаблонный метод")
            render.importReport(facade.importStatement("csv", sampleStatement.toString()))
        }

        step("Получаем итог: сначала по всем студентам, потом по одному, это доменная служба")
        render.outcomes(facade.outcomes())
        io.println()
        render.outcome(facade.outcomeOf(alice.id))

        step("Экспортируем итог")
        render.exportSummary(facade.exportOutcomes("csv", exportDirectory.resolve("demo-outcomes.csv").toString()))
        render.exportSummary(facade.exportOutcomes("json", exportDirectory.resolve("demo-outcomes.json").toString()))

        title("Демонстрация завершена, данные остались в памяти, продолжайте в меню")
    }

    private fun attempt(description: String, action: () -> Unit) {
        try {
            action()
            io.error("$description: неожиданно принято!")
        } catch (e: DomainException) {
            io.info("[ОТКАЗ] $description: ${e.message}")
        } catch (e: ApplicationException) {
            io.info("[ОТКАЗ] $description: ${e.message}")
        }
    }

    private fun title(text: String) {
        io.println()
        io.println("=".repeat(text.length + 8))
        io.println("    $text")
        io.println("=".repeat(text.length + 8))
    }

    private fun step(text: String) {
        io.println()
        io.println("Шаг ${++step}. $text")
    }
}
