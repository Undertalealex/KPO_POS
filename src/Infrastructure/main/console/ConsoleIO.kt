package pos.infrastructure.console

import java.io.BufferedReader
import java.io.PrintStream

// ввод закончился (Ctrl+D или Ctrl+Z, либо конец поданного скрипта)
class EndOfInputException : RuntimeException("Конец ввода")

// пользователь оставил обязательное поле пустым, текущее действие отменяется
class CancelledException : RuntimeException("Отменено")

// тонкая обёртка над стандартными потоками ввода и вывода, чтобы интерфейс можно было прогонять тестами или скриптами
class ConsoleIO(private val input: BufferedReader, private val out: PrintStream) {

    fun println(text: String = "") {
        out.println(text)
    }

    fun ok(text: String) {
        out.println("  [УСПЕХ] $text")
    }

    fun error(text: String?) {
        out.println("  [ОШИБКА] ${text ?: "неожиданная ошибка"}")
    }

    fun info(text: String) {
        out.println("  $text")
    }

    // сырой ответ, бросает EndOfInputException, когда ввод исчерпан
    fun ask(prompt: String): String {
        out.print("$prompt: ")
        out.flush()
        return input.readLine()?.trim() ?: throw EndOfInputException()
    }

    // обязательный текст, пустой ответ отменяет действие
    fun askRequired(prompt: String): String {
        return ask("$prompt (пусто = отмена)").ifEmpty { throw CancelledException() }
    }

    // необязательный текст, пустой ответ означает отсутствие значения
    fun askOptional(prompt: String): String? {
        return ask("$prompt (необязательно)").ifEmpty { null }
    }

    // число, спрашивается заново, пока не станет корректным, принимаются и 8.5, и 8,5
    fun askNumber(prompt: String): Double {
        while (true) {
            val raw = askRequired(prompt)
            raw.replace(',', '.').toDoubleOrNull()?.let { return it }
            error("'$raw' не является числом")
        }
    }

    fun askNumber(prompt: String, default: Double): Double {
        while (true) {
            val raw = ask("$prompt [${plainNumber(default)}]")
            if (raw.isEmpty()) {
                return default
            }
            raw.replace(',', '.').toDoubleOrNull()?.let { return it }
            error("'$raw' не является числом")
        }
    }

    // даёт выбрать один элемент по его номеру в напечатанном списке
    fun <T> choose(title: String, items: List<T>, label: (T) -> String): T {
        println("  $title:")
        items.forEachIndexed { i, item -> println("    ${(i + 1).toString().padStart(2)}) ${label(item)}") }
        while (true) {
            val raw = askRequired("  Номер")
            val index = raw.toIntOrNull()
            if (index != null && index in 1..items.size) {
                return items[index - 1]
            }
            error("Выберите номер от 1 до ${items.size}")
        }
    }
}
