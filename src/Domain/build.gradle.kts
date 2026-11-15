// домен это центр луковой архитектуры, здесь только Kotlin и JDK
// без Spring, Jackson, файлов и консоли, поэтому зависимостей здесь намеренно нет
sourceSets {
    main {
        kotlin.setSrcDirs(listOf("main"))
    }
    test {
        kotlin.setSrcDirs(listOf("test"))
    }
}

dependencies {
}
