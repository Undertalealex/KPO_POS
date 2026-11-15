// прикладной слой зависит только от домена и по прежнему не знает фреймворков
sourceSets {
    main {
        kotlin.setSrcDirs(listOf("main"))
    }
    test {
        kotlin.setSrcDirs(listOf("test"))
    }
}

dependencies {
    api(project(":Domain"))
}
