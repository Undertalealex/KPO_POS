package pos.infrastructure.console

import pos.application.ApplicationException
import pos.application.facade.PosFacade
import pos.application.view.CriterionView
import pos.application.view.GradeView
import pos.application.view.StudentView
import pos.domain.shared.DomainException
import java.time.LocalDate
import java.time.format.DateTimeParseException

// интерактивный консольный интерфейс
// он знает только PosFacade и представления, которые тот возвращает,
// поэтому его можно заменить любым другим интерфейсом, не трогая внутренние слои
class ConsoleUi(
    private val facade: PosFacade,
    private val io: ConsoleIO,
    private val storageLocation: String,
) {
    private val render = ConsoleRenderer(io)

    private class MenuItem(val key: String, val title: String, val action: () -> Unit)

    private val sections: List<Pair<String, List<MenuItem>>> = listOf(
        "Студенты" to listOf(
            MenuItem("1", "Добавить", ::addStudent),
            MenuItem("2", "Список", ::listStudents),
            MenuItem("3", "Переименовать", ::renameStudent),
        ),
        "Критерии" to listOf(
            MenuItem("4", "Добавить", ::addCriterion),
            MenuItem("5", "Список", ::listCriteria),
        ),
        "Оценки" to listOf(
            MenuItem("6", "Выставить", ::assignGrade),
            MenuItem("7", "Изменить", ::changeGrade),
            MenuItem("8", "Отменить", ::cancelGrade),
            MenuItem("9", "Список", ::listGrades),
        ),
        "Итог" to listOf(
            MenuItem("10", "Один студент", ::outcomeOfStudent),
            MenuItem("11", "Все студенты", ::outcomesOfAll),
        ),
        "Файлы" to listOf(
            MenuItem("12", "Импорт ведомости", ::importStatement),
            MenuItem("13", "Экспорт итогов", ::exportOutcomes),
        ),
    )

    private val items = sections.flatMap { it.second }.associateBy { it.key }

    fun run() {
        io.println()
        io.println("==================================================")
        io.println(" POS: учёт оценок студентов по критериям")
        io.println(" данные: $storageLocation")
        io.println("==================================================")
        while (true) {
            printMenu()
            val choice = try {
                io.ask("Выберите пункт")
            } catch (_: EndOfInputException) {
                return
            }
            if (choice == "0" || choice.equals("q", ignoreCase = true) || choice.equals("в", ignoreCase = true)) {
                io.println("До встречи!")
                return
            }
            val item = items[choice]
            if (item == null) {
                io.error("Неизвестный пункт '$choice'")
                continue
            }
            io.println()
            io.println("--- ${sections.first { item in it.second }.first}: ${item.title} ---")
            if (!execute(item.action)) {
                return
            }
        }
    }

    // выполняет действие и сообщает о проблемах, возвращает false, если ввод закончился
    private fun execute(action: () -> Unit): Boolean {
        try {
            action()
        } catch (_: EndOfInputException) {
            return false
        } catch (_: CancelledException) {
            io.info("Отменено.")
        } catch (e: DomainException) {
            io.error("Нарушено правило: ${e.message}")
        } catch (e: ApplicationException) {
            io.error(e.message)
        }
        return true
    }

    private fun printMenu() {
        io.println()
        sections.forEach { (title, entries) ->
            io.println("  ${title.padEnd(9)} " + entries.joinToString("   ") { "${it.key.padStart(2)}) ${it.title}" })
        }
        io.println("  ${"".padEnd(9)}  0) Выход")
    }

    // студенты

    private fun addStudent() {
        val student = facade.registerStudent(io.askRequired("Имя студента"))
        io.ok("Студент '${student.name}' добавлен")
    }

    private fun listStudents() {
        render.students(facade.students())
    }

    private fun renameStudent() {
        val student = chooseStudent()
        val renamed = facade.renameStudent(student.id, io.askRequired("Новое имя"))
        io.ok("'${student.name}' теперь '${renamed.name}'")
    }

    // критерии

    private fun addCriterion() {
        val name = io.askRequired("Название критерия")
        val max = io.askNumber("Максимальный балл")
        val weight = io.askNumber("Вес (относительный вклад)", default = 1.0)
        val criterion = facade.addCriterion(name, max, weight)
        io.ok("Критерий '${criterion.name}' добавлен (максимум ${plainNumber(criterion.maxScore)}, вес ${plainNumber(criterion.weight)})")
        render.criteria(facade.criteria())
    }

    private fun listCriteria() {
        render.criteria(facade.criteria())
    }

    // оценки

    private fun assignGrade() {
        val student = chooseStudent()
        val criterion = chooseCriterion()
        val score = io.askNumber("Балл (0..${plainNumber(criterion.maxScore)})")
        val comment = io.askOptional("Комментарий")
        val date = askDate()
        val grade = facade.assignGrade(student.id, criterion.id, score, comment, date)
        io.ok("${grade.studentName}: ${plainNumber(grade.score)} / ${plainNumber(grade.maxScore)} по критерию '${grade.criterionName}'")
    }

    private fun changeGrade() {
        val grade = chooseGrade() ?: return
        val score = io.askNumber("Новый балл (0..${plainNumber(grade.maxScore)})")
        val comment = io.askOptional("Комментарий")
        val date = askDate()
        val changed = facade.changeGrade(grade.studentId, grade.criterionId, score, comment, date)
        io.ok("'${changed.criterionName}' у ${changed.studentName}: ${plainNumber(grade.score)} -> ${plainNumber(changed.score)}")
    }

    private fun cancelGrade() {
        val grade = chooseGrade() ?: return
        val confirm = io.ask("Отменить балл ${plainNumber(grade.score)} по критерию '${grade.criterionName}' у ${grade.studentName}? (д/н)")
        if (!confirm.equals("д", ignoreCase = true) && !confirm.equals("y", ignoreCase = true)) {
            return io.info("Ничего не изменено.")
        }
        val cancelled = facade.cancelGrade(grade.studentId, grade.criterionId)
        io.ok("Оценка по критерию '${cancelled.criterionName}' у ${cancelled.studentName} отменена")
    }

    private fun listGrades() {
        val filter = io.ask("Показать оценки: (1) всех или (2) одного студента? [1]")
        val grades = if (filter == "2") {
            facade.grades(chooseStudent().id)
        } else {
            facade.grades()
        }
        render.grades(grades)
    }

    // итог

    private fun outcomeOfStudent() {
        render.outcome(facade.outcomeOf(chooseStudent().id))
    }

    private fun outcomesOfAll() {
        render.outcomes(facade.outcomes())
    }

    // файлы

    private fun importStatement() {
        val path = io.askRequired("Путь к файлу ведомости (.csv или .json)")
        val guessed = path.substringAfterLast('.', "").lowercase().takeIf { it in facade.importFormats() }
        val format = guessed ?: io.askRequired("Формат ${facade.importFormats()}")
        render.importReport(facade.importStatement(format, path))
    }

    private fun exportOutcomes() {
        val format = io.ask("Формат ${facade.exportFormats()} [csv]").ifEmpty { "csv" }.lowercase()
        val defaultPath = "out/outcomes.$format"
        val path = io.ask("Файл результата [$defaultPath]").ifEmpty { defaultPath }
        render.exportSummary(facade.exportOutcomes(format, path))
    }

    // выбор из списка

    private fun chooseStudent(): StudentView {
        val students = facade.students()
        if (students.isEmpty()) {
            throw ApplicationException("Студентов пока нет, сначала добавьте студента (пункт 1)")
        }
        return io.choose("Студенты", students) { it.name }
    }

    private fun chooseCriterion(): CriterionView {
        val criteria = facade.criteria()
        if (criteria.isEmpty()) {
            throw ApplicationException("Рубрикатор пуст, сначала добавьте критерий (пункт 4)")
        }
        return io.choose("Критерии", criteria) { "${it.name} (максимум ${plainNumber(it.maxScore)})" }
    }

    private fun chooseGrade(): GradeView? {
        val student = chooseStudent()
        val grades = facade.grades(student.id)
        if (grades.isEmpty()) {
            io.info("У ${student.name} пока нет оценок.")
            return null
        }
        return io.choose("Оценки ${student.name}", grades) {
            "${it.criterionName}: ${plainNumber(it.score)} / ${plainNumber(it.maxScore)} (${it.date})"
        }
    }

    private fun askDate(): LocalDate? {
        while (true) {
            val raw = io.ask("Дата yyyy-MM-dd [сегодня]")
            if (raw.isEmpty()) {
                return null
            }
            try {
                return LocalDate.parse(raw)
            } catch (_: DateTimeParseException) {
                io.error("'$raw' не похоже на дату вида 2026-11-22")
            }
        }
    }
}
