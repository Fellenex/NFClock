// Plain Kotlin on purpose: the scheduling rules must not depend on Android.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(kotlin("test"))
    testImplementation(libs.junit.jupiter.params)
}

tasks.test {
    useJUnitPlatform { excludeTags("explore") }
}

// Random timelines, to look for problems the unit tests miss. Run by hand, never by the automated checks.
tasks.register<Test>("explore") {
    description = "Runs random timelines, seeded from the current time. Use -Pseed and -Pcount to choose them."
    group = "verification"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags("explore") }
    providers.gradleProperty("seed").orNull?.let { systemProperty("explore.seed", it) }
    providers.gradleProperty("count").orNull?.let { systemProperty("explore.count", it) }
    testLogging {
        showStandardStreams = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
    // The seeds are new each time, so an earlier pass says nothing about this run.
    outputs.upToDateWhen { false }
    outputs.cacheIf { false }
}
