package pos.application

import pos.application.criteria.CriteriaService
import pos.application.exporting.ExportService
import pos.application.exporting.OutcomeExporter
import pos.application.exporting.OutcomeReport
import pos.application.facade.PosFacade
import pos.application.grading.GradingService
import pos.application.importing.StatementImporter
import pos.application.importing.StatementRow
import pos.application.outcome.OutcomeService
import pos.application.port.DocumentReader
import pos.application.student.StudentService
import pos.domain.criteria.UnknownCriterionException
import pos.domain.grading.GradeAlreadyAssignedException
import pos.domain.grading.GradeFactory
import pos.domain.grading.ScoreOutOfRangeException
import pos.domain.outcome.OutcomeCalculator
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ScenariosTest {

    private val clock = Clock.fixed(Instant.parse("2026-11-22T10:00:00Z"), ZoneOffset.UTC)
    private val studentsRepo = InMemoryStudents()
    private val criteriaRepo = InMemoryCriteria()
    private val gradebooks = InMemoryGradebooks()

    private val students = StudentService(studentsRepo)
    private val criteria = CriteriaService(criteriaRepo)
    private val grading = GradingService(studentsRepo, criteriaRepo, gradebooks, GradeFactory(clock))
    private val outcomes = OutcomeService(studentsRepo, criteriaRepo, gradebooks, OutcomeCalculator())

    // импортёр, чей шаг parse возвращает подготовленные строки, проверяется только каркас шаблонного метода
    private inner class PreparedImporter(private val rows: List<StatementRow>) :
        StatementImporter(DocumentReader { "ignored" }, students, criteria, grading) {
        override val format = "test"
        override fun parse(content: String): List<StatementRow> {
            return rows
        }
    }

    private class RecordingExporter : OutcomeExporter {
        var last: OutcomeReport? = null
        override val format = "mem"
        override fun export(report: OutcomeReport, location: String) { last = report }
    }

    private val exporter = RecordingExporter()

    private fun facade(vararg importers: StatementImporter): PosFacade {
        return PosFacade(
            students, criteria, grading, outcomes, ExportService(outcomes, criteria, listOf(exporter), clock), importers.toList(),
        )
    }

    @Test
    fun `полный сценарий через фасад, добавить, оценить, посчитать итог, экспортировать`() {
        val pos = facade()
        val ann = pos.registerStudent("Ann")
        val hw = pos.addCriterion("Homework", 10.0, 1.0)
        val exam = pos.addCriterion("Exam", 50.0, 1.0)

        pos.assignGrade(ann.id, hw.id, 8.0)
        pos.assignGrade(ann.id, exam.id, 40.0, comment = "solid")

        val outcome = pos.outcomeOf(ann.id)
        assertEquals(80.0, outcome.percent, 1e-9) // 0.5 * 0.8 + 0.5 * 0.8
        assertTrue(outcome.complete)

        pos.changeGrade(ann.id, hw.id, 10.0)
        assertEquals(90.0, pos.outcomeOf(ann.id).percent, 1e-9)

        pos.cancelGrade(ann.id, exam.id)
        assertEquals(listOf("Exam"), pos.outcomeOf(ann.id).missing)

        val summary = pos.exportOutcomes("mem", "anywhere")
        assertEquals(1, summary.students)
        assertEquals(50.0, exporter.last!!.outcomes.single().percent, 1e-9)
    }

    @Test
    fun `приложение не может обойти правила домена`() {
        val pos = facade()
        val ann = pos.registerStudent("Ann")
        val hw = pos.addCriterion("Homework", 10.0, 1.0)

        assertFailsWith<ScoreOutOfRangeException> { pos.assignGrade(ann.id, hw.id, 11.0) }
        assertFailsWith<UnknownCriterionException> { pos.assignGrade(ann.id, "missing", 5.0) }
        pos.assignGrade(ann.id, hw.id, 5.0)
        assertFailsWith<GradeAlreadyAssignedException> { pos.assignGrade(ann.id, hw.id, 6.0) }
        assertTrue(pos.grades(ann.id).single().score == 5.0, "неудачные попытки не должны менять сохранённые данные")
    }

    @Test
    fun `студенты должны быть зарегистрированы и иметь уникальные имена`() {
        val pos = facade()
        pos.registerStudent("Ann Lee")
        assertFailsWith<StudentNameTakenException> { pos.registerStudent("  ann   lee ") }
        val hw = pos.addCriterion("Homework", 10.0, 1.0)
        assertFailsWith<NotFoundException> { pos.assignGrade("ghost", hw.id, 5.0) }
    }

    @Test
    fun `каркас импорта применяет хорошие строки и сообщает о плохих`() {
        criteria.define("Homework", 10.0, 1.0)
        val existing = students.register("Ann")
        grading.assign(pos.application.grading.GradeCommand(existing.id, criteria.findByName("Homework")!!.id, 4.0))

        val importer = PreparedImporter(
            listOf(
                StatementRow(1, "Ann", "Homework", "9"),               // существующая оценка меняется
                StatementRow(2, "Ben", "homework", "7,5"),             // новый студент и десятичная запятая, оценка выставляется
                StatementRow(3, "Ann", "Attendance", "5"),             // неизвестный критерий, отклоняется
                StatementRow(4, "Cid", "Homework", "15"),              // выход за пределы, отклоняется
                StatementRow(5, "Ann", "Homework", "abc"),             // не число, отклоняется
                StatementRow(6, "Ann", "Homework", "5", date = "22.11.2026"), // плохая дата, отклоняется
            ),
        )
        val report = facade(importer).importStatement("TEST", "whatever")

        assertEquals(1, report.changed)
        assertEquals(1, report.assigned)
        assertEquals(listOf(3, 4, 5, 6), report.rejected.map { it.position })
        assertEquals(9.0, gradebooks.forStudent(existing.id).grades.single().score.value)
        assertNotNull(students.findByName("Ben"))
    }

    @Test
    fun `неизвестные форматы сообщаются как ошибка`() {
        assertFailsWith<UnsupportedFormatException> { facade().importStatement("xml", "x") }
        assertFailsWith<UnsupportedFormatException> { facade().exportOutcomes("pdf", "x") }
    }
}
