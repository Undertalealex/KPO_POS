package pos.bootstrap

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import pos.application.criteria.CriteriaService
import pos.application.exporting.ExportService
import pos.application.exporting.OutcomeExporter
import pos.application.facade.PosFacade
import pos.application.grading.GradingService
import pos.application.importing.StatementImporter
import pos.application.outcome.OutcomeService
import pos.application.port.DocumentReader
import pos.application.student.StudentService
import pos.domain.criteria.CriteriaListRepository
import pos.domain.grading.GradeFactory
import pos.domain.grading.GradebookRepository
import pos.domain.outcome.OutcomeCalculator
import pos.domain.student.StudentRepository
import pos.infrastructure.console.ConsoleIO
import pos.infrastructure.console.ConsoleUi
import pos.infrastructure.console.DemoScenario
import pos.infrastructure.exporting.CsvOutcomeExporter
import pos.infrastructure.exporting.JsonOutcomeExporter
import pos.infrastructure.importing.CsvStatementImporter
import pos.infrastructure.importing.JsonStatementImporter
import pos.infrastructure.io.FileDocumentReader
import pos.infrastructure.json.PosJson
import pos.infrastructure.persistence.JsonCriteriaListRepository
import pos.infrastructure.persistence.JsonGradebookRepository
import pos.infrastructure.persistence.JsonStudentRepository
import pos.infrastructure.persistence.PersistenceMapper
import pos.infrastructure.persistence.PosDocumentStore
import tools.jackson.databind.json.JsonMapper
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.file.Path
import java.time.Clock

// корень композиции, единственное место, которое знает конкретные классы всех слоёв
// инверсия зависимостей в действии: домен и приложение объявляют абстракции
// (StudentRepository, DocumentReader, OutcomeExporter и другие), а эта конфигурация решает,
// какой адаптер инфраструктуры реализует каждую из них
// замена хранилища в json на базу данных потребует изменить только бины ниже
@Configuration(proxyBeanMethods = false)
class PosConfiguration {

    // домен

    @Bean
    fun clock(): Clock {
        return Clock.systemDefaultZone()
    }

    @Bean
    fun gradeFactory(clock: Clock): GradeFactory {
        return GradeFactory(clock)
    }

    @Bean
    fun outcomeCalculator(): OutcomeCalculator {
        return OutcomeCalculator()
    }

    // инфраструктура: хранение

    @Bean
    fun posJsonMapper(): JsonMapper {
        return PosJson.mapper()
    }

    // pos.storage.file это путь к json файлу данных, значение memory или флаг demo держат всё в памяти
    @Bean
    fun documentStore(
        @Value("\${pos.storage.file:pos-data.json}") file: String,
        arguments: ApplicationArguments,
        posJsonMapper: JsonMapper,
    ): PosDocumentStore {
        val inMemory = arguments.containsOption("demo") || file.isBlank() || file.equals("memory", ignoreCase = true)
        return PosDocumentStore(if (inMemory) {
            null
        } else {
            Path.of(file)
        }, posJsonMapper)
    }

    @Bean
    fun persistenceMapper(gradeFactory: GradeFactory): PersistenceMapper {
        return PersistenceMapper(gradeFactory)
    }

    @Bean
    fun studentRepository(store: PosDocumentStore, mapper: PersistenceMapper): StudentRepository {
        return JsonStudentRepository(store, mapper)
    }

    @Bean
    fun criteriaListRepository(store: PosDocumentStore, mapper: PersistenceMapper): CriteriaListRepository {
        return JsonCriteriaListRepository(store, mapper)
    }

    @Bean
    fun gradebookRepository(store: PosDocumentStore, mapper: PersistenceMapper): GradebookRepository {
        return JsonGradebookRepository(store, mapper)
    }

    // приложение: сценарии

    @Bean
    fun studentService(students: StudentRepository): StudentService {
        return StudentService(students)
    }

    @Bean
    fun criteriaService(criteria: CriteriaListRepository): CriteriaService {
        return CriteriaService(criteria)
    }

    @Bean
    fun gradingService(
        students: StudentRepository,
        criteria: CriteriaListRepository,
        gradebooks: GradebookRepository,
        gradeFactory: GradeFactory,
    ): GradingService {
        return GradingService(students, criteria, gradebooks, gradeFactory)
    }

    @Bean
    fun outcomeService(
        students: StudentRepository,
        criteria: CriteriaListRepository,
        gradebooks: GradebookRepository,
        calculator: OutcomeCalculator,
    ): OutcomeService {
        return OutcomeService(students, criteria, gradebooks, calculator)
    }

    // импорт (шаблонный метод) и адаптеры экспорта

    @Bean
    fun documentReader(): DocumentReader {
        return FileDocumentReader()
    }

    @Bean
    fun csvStatementImporter(
        reader: DocumentReader,
        students: StudentService,
        criteria: CriteriaService,
        grading: GradingService,
    ): StatementImporter {
        return CsvStatementImporter(reader, students, criteria, grading)
    }

    @Bean
    fun jsonStatementImporter(
        posJsonMapper: JsonMapper,
        reader: DocumentReader,
        students: StudentService,
        criteria: CriteriaService,
        grading: GradingService,
    ): StatementImporter {
        return JsonStatementImporter(posJsonMapper, reader, students, criteria, grading)
    }

    @Bean
    fun csvOutcomeExporter(): OutcomeExporter {
        return CsvOutcomeExporter()
    }

    @Bean
    fun jsonOutcomeExporter(posJsonMapper: JsonMapper): OutcomeExporter {
        return JsonOutcomeExporter(posJsonMapper)
    }

    @Bean
    fun exportService(
        outcomes: OutcomeService,
        criteria: CriteriaService,
        exporters: List<OutcomeExporter>,
        clock: Clock,
    ): ExportService {
        return ExportService(outcomes, criteria, exporters, clock)
    }

    // фасад

    @Bean
    fun posFacade(
        students: StudentService,
        criteria: CriteriaService,
        grading: GradingService,
        outcomes: OutcomeService,
        exporting: ExportService,
        importers: List<StatementImporter>,
    ): PosFacade {
        return PosFacade(students, criteria, grading, outcomes, exporting, importers)
    }

    // консольный интерфейс

    @Bean
    fun consoleIO(): ConsoleIO {
        return ConsoleIO(BufferedReader(InputStreamReader(System.`in`)), System.out)
    }

    @Bean
    fun consoleUi(facade: PosFacade, io: ConsoleIO, store: PosDocumentStore): ConsoleUi {
        return ConsoleUi(facade, io, store.location)
    }

    @Bean
    fun demoScenario(facade: PosFacade, io: ConsoleIO): DemoScenario {
        return DemoScenario(facade, io)
    }

    // запускает консоль, флаг demo сначала прогоняет сценарное демо в памяти, в тестах это отключено
    @Bean
    @ConditionalOnProperty(name = ["pos.console.enabled"], havingValue = "true", matchIfMissing = true)
    fun consoleRunner(ui: ConsoleUi, demo: DemoScenario): ApplicationRunner {
        return ApplicationRunner { args ->
            if (args.containsOption("demo")) {
                demo.run()
            }
            ui.run()
        }
    }
}
