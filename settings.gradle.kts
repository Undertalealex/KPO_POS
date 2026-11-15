plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "POS"

// слои луковой архитектуры живут в одной папке src, но остаются отдельными модулями,
// поэтому компилятор по прежнему следит за направлением зависимостей
include(":Domain", ":Application", ":Infrastructure", ":Bootstrap")

project(":Domain").projectDir = file("src/Domain")
project(":Application").projectDir = file("src/Application")
project(":Infrastructure").projectDir = file("src/Infrastructure")
project(":Bootstrap").projectDir = file("src/Bootstrap")
