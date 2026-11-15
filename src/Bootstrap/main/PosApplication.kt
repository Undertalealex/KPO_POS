package pos.bootstrap

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

// точка входа
// сканирование компонентов ограничено пакетом pos.bootstrap: во внутренних слоях нет аннотаций Spring,
// все объекты явно собираются в PosConfiguration, в корне композиции
@SpringBootApplication
class PosApplication

fun main(args: Array<String>) {
    runApplication<PosApplication>(*args)
}
