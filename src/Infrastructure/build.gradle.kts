// инфраструктура реализует порты внутренних слоёв (репозитории, читатели, экспортёры)
// и содержит консольный интерфейс, только она знает про Jackson, файлы и стандартные потоки ввода и вывода
sourceSets {
    main {
        kotlin.setSrcDirs(listOf("main"))
    }
    test {
        kotlin.setSrcDirs(listOf("test"))
    }
}

dependencies {
    api(project(":Application"))

    implementation(platform("tools.jackson:jackson-bom:3.1.8"))
    implementation("tools.jackson.core:jackson-databind")
    implementation("tools.jackson.module:jackson-module-kotlin")
}
