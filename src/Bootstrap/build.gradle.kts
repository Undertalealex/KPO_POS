import org.springframework.boot.gradle.plugin.SpringBootPlugin
import org.springframework.boot.gradle.tasks.run.BootRun

// корень композиции: единственный модуль, который знает все слои и контейнер внедрения зависимостей Spring
plugins {
    kotlin("plugin.spring")
    id("org.springframework.boot")
}

sourceSets {
    main {
        kotlin.setSrcDirs(listOf("main"))
        resources.setSrcDirs(listOf("main/resources"))
    }
    test {
        kotlin.setSrcDirs(listOf("test"))
    }
}

dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))

    implementation(project(":Domain"))
    implementation(project(":Application"))
    implementation(project(":Infrastructure"))

    implementation("org.springframework.boot:spring-boot-starter")
    implementation("tools.jackson.core:jackson-databind") // корень композиции настраивает общий JsonMapper
    implementation("org.jetbrains.kotlin:kotlin-reflect")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
}

tasks.bootJar {
    archiveFileName.set("pos.jar")
}

tasks.named<BootRun>("bootRun") {
    standardInput = System.`in`
    workingDir = rootProject.projectDir
}
