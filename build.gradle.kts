plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
}

/**
 * Read-only stamp for inspection. This does a GET instead of a POST, so running
 * it never consumes a pack number. It always prints the Android module's stamp.
 */
tasks.register("printVersionName") {
    val root = rootDir
    val android = project(":android")
    doLast {
        println(com.geno1024.ai.upermime.gradle.Versioning.current(root, android).versionName)
    }
}
