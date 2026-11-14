package pos.infrastructure.io

import pos.application.DocumentAccessException
import pos.application.port.DocumentReader
import java.io.IOException
import java.nio.file.Files
import java.nio.file.InvalidPathException
import java.nio.file.Path

// небольшие помощники вокруг файловой системы, которые переводят ошибки чтения и записи в тип ошибки приложения
object TextFiles {

    fun path(location: String): Path {
        return try {
            Path.of(location.trim().removeSurrounding("\""))
        } catch (e: InvalidPathException) {
            throw DocumentAccessException("Некорректный путь '$location': ${e.reason}", e)
        }
    }

    fun read(path: Path): String {
        if (!Files.isRegularFile(path)) {
            throw DocumentAccessException("Файл не найден: ${path.toAbsolutePath()}")
        }
        return try {
            Files.readString(path).removePrefix("﻿")
        } catch (e: IOException) {
            throw DocumentAccessException("Не удалось прочитать ${path.toAbsolutePath()}: ${e.message}", e)
        }
    }

    fun write(path: Path, content: String) {
        try {
            path.toAbsolutePath().parent?.let(Files::createDirectories)
            Files.writeString(path, content)
        } catch (e: IOException) {
            throw DocumentAccessException("Не удалось записать ${path.toAbsolutePath()}: ${e.message}", e)
        }
    }
}

// адаптер порта DocumentReader: читает ведомости из локальной файловой системы
class FileDocumentReader : DocumentReader {
    override fun read(location: String): String {
        return TextFiles.read(TextFiles.path(location))
    }
}
