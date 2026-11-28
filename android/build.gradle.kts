import com.geno1024.ai.upermime.gradle.Versioning
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    // AGP 9 has built-in Kotlin support; the standalone kotlin-android plugin
    // must not be applied alongside it.
    alias(libs.plugins.android.application)
}

// A packaging build POSTs to the org's build-count service before the stamp is
// read, so the APK carries its own number. Attempts count, failures included;
// query-only and test tasks do not touch the service.
val stamp = Versioning.stamp(rootDir, project)

android {
    namespace = "com.geno1024.ai.upermime"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.geno1024.ai.upermime"
        minSdk = 26
        targetSdk = 37
        versionCode = stamp.versionCode
        versionName = stamp.versionName
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    // Same shared key as every org Android app, read from env first and the
    // git-ignored local.properties second. No secret value lives in this file.
    val signingProps = Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) file.inputStream().use { load(it) }
    }
    fun signingSecret(property: String, env: String): String? =
        System.getenv(env)?.takeIf { it.isNotBlank() }
            ?: signingProps.getProperty(property)?.takeIf { it.isNotBlank() }

    val signingStoreFile = signingSecret("keystore.storeFile", "KEYSTORE_STORE_FILE")
    val signingStorePassword = signingSecret("keystore.storePassword", "KEYSTORE_STORE_PASSWORD")
    val wantsRelease = gradle.startParameter.taskNames.any { raw ->
        val task = raw.substringAfterLast(':')
        setOf("assemble", "bundle", "package", "install").any {
            task.startsWith(it, ignoreCase = true)
        } && task.contains("Release", ignoreCase = true)
    }
    if (wantsRelease) {
        require(signingStoreFile != null) {
            "KEYSTORE_STORE_FILE / keystore.storeFile is required for a release build"
        }
        require(signingStorePassword != null) {
            "KEYSTORE_STORE_PASSWORD / keystore.storePassword is required for a release build"
        }
    }

    signingConfigs {
        if (signingStoreFile != null && signingStorePassword != null) {
            create("release") {
                storeFile = rootProject.file(signingStoreFile)
                storePassword = signingStorePassword
                keyPassword = signingSecret("keystore.keyPassword", "KEYSTORE_KEY_PASSWORD")
                    ?: signingStorePassword
                keyAlias = signingSecret("keystore.keyAlias", "KEYSTORE_KEY_ALIAS") ?: "geno"
            }
        }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    testOptions {
        // Unit tests touch java.net and org.json; Android stubs would return
        // null/throw instead of running the real parsers.
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
