plugins {
    alias(libs.plugins.kotlin.jvm)
}

// Keep Java and Kotlin on the same target regardless of the JDK Gradle runs on.
// CI installs 21, and the Kotlin target below is JVM_21 as well.
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21
    }
}

dependencies {
    testImplementation(libs.junit)
}
