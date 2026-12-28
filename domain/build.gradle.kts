// Plain Kotlin on purpose: the scheduling rules must not depend on Android.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

// Android 8 has only the Java 8 parts of java.time. Newer calls would compile, then crash on older phones.
tasks.compileKotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8
        freeCompilerArgs.add("-Xjdk-release=1.8")
    }
}
tasks.compileJava {
    options.release = 8
}

dependencies {
    implementation(libs.coroutines.core)
    testImplementation(platform(libs.junit.bom))
    testImplementation(kotlin("test"))
    testImplementation(kotlin("reflect"))
    testImplementation(libs.junit.jupiter.params)
    testImplementation(libs.coroutines.test)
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
