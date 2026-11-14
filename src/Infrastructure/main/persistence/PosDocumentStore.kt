package pos.infrastructure.persistence

import pos.application.DocumentAccessException
import pos.infrastructure.io.TextFiles
import tools.jackson.core.JacksonException
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

// dto хранилища (records), они повторяют json файл, а не доменную модель:
// это простые данные с примитивными полями, копируемые при изменении, преобразование делает PersistenceMapper

data class StudentRecord(val id: String, val name: String)

data class CriterionRecord(val id: String, val name: String, val maxScore: Double, val weight: Double)

data class GradeRecord(
    val studentId: String,
    val criterionId: String,
    val score: Double,
    val assessedOn: String,
    val comment: String? = null,
)

data class PosDocument(
    val version: Int = 1,
    val students: List<StudentRecord> = emptyList(),
    val criteria: List<CriterionRecord> = emptyList(),
    val grades: List<GradeRecord> = emptyList(),
)

// json хранилище: всё состояние POS это один небольшой json документ
// при file равном null хранилище работает только в памяти, это используется в демо и тестах
class PosDocumentStore(private val file: Path?, private val mapper: JsonMapper) {

    private var cached: PosDocument? = null

    val location: String get() = file?.toAbsolutePath()?.toString() ?: "(в памяти)"

    @Synchronized
    fun read(): PosDocument {
        return cached ?: load().also { cached = it }
    }

    @Synchronized
    fun update(change: (PosDocument) -> PosDocument) {
        val next = change(read())
        file?.let { write(it, next) }
        cached = next
    }

    private fun load(): PosDocument {
        if (file == null || !Files.exists(file)) {
            return PosDocument()
        }
        return try {
            mapper.readValue(TextFiles.read(file), PosDocument::class.java)
        } catch (e: JacksonException) {
            throw DocumentAccessException("Файл данных ${file.toAbsolutePath()} повреждён: ${e.originalMessage}", e)
        }
    }

    private fun write(target: Path, document: PosDocument) {
        // сначала пишем во временный файл и только потом заменяем, поэтому сбой не оставит недописанный файл данных
        val temp = target.resolveSibling("${target.fileName}.tmp")
        TextFiles.write(temp, mapper.writeValueAsString(document))
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING)
    }
}
