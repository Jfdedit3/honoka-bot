import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Release signing reads KEYSTORE_PATH, KEYSTORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD
// from a Gradle property (-P / ~/.gradle/gradle.properties), the environment, or a
// gitignored keystore.properties file. Nothing secret is stored in the repo.
// When any value is missing, assembleRelease still succeeds and produces an unsigned APK.
val keystoreProperties = Properties().apply {
    val propertiesFile = rootProject.file("keystore.properties")
    if (propertiesFile.isFile) {
        propertiesFile.inputStream().use(::load)
    }
}

fun signingSecret(name: String): String? {
    val fromProject = (findProperty(name) as? String)?.trim()?.takeIf { it.isNotEmpty() }
    val fromEnv = System.getenv(name)?.trim()?.takeIf { it.isNotEmpty() }
    val fromFile = keystoreProperties.getProperty(name)?.trim()?.takeIf { it.isNotEmpty() }
    return fromProject ?: fromEnv ?: fromFile
}

fun resolveKeystore(path: String): File {
    val candidate = File(path)
    return if (candidate.isAbsolute) candidate else rootProject.file(path)
}

data class ReleaseSigning(
    val storeFile: File,
    val storePassword: String,
    val keyAlias: String,
    val keyPassword: String,
)

val releaseSigning: ReleaseSigning? = run {
    val path = signingSecret("KEYSTORE_PATH")
    val storePassword = signingSecret("KEYSTORE_PASSWORD")
    val alias = signingSecret("KEY_ALIAS")
    val keyPassword = signingSecret("KEY_PASSWORD")
    val storeFile = path?.let(::resolveKeystore)
    val missing = buildList {
        if (path.isNullOrBlank()) add("KEYSTORE_PATH")
        else if (storeFile?.isFile != true) add("KEYSTORE_PATH (file not found)")
        if (storePassword == null) add("KEYSTORE_PASSWORD")
        if (alias == null) add("KEY_ALIAS")
        if (keyPassword == null) add("KEY_PASSWORD")
    }
    if (storeFile != null && storeFile.isFile && storePassword != null && alias != null && keyPassword != null) {
        logger.lifecycle("Release signing enabled.")
        ReleaseSigning(storeFile, storePassword, alias, keyPassword)
    } else {
        logger.lifecycle(
            "Release signing skipped (${missing.joinToString()}). assembleRelease will produce an unsigned APK.",
        )
        null
    }
}

android {
    namespace = "bot.honoka.app"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "bot.honoka.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        val signing = releaseSigning
        if (signing != null) {
            create("release") {
                storeFile = signing.storeFile
                storePassword = signing.storePassword
                keyAlias = signing.keyAlias
                keyPassword = signing.keyPassword
            }
        }
    }

    buildTypes {
        release {
            val signing = releaseSigning
            if (signing != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "/META-INF/LICENSE.md"
            excludes += "/META-INF/LICENSE-notice.md"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.savedstate)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.markwon.core)
    implementation(libs.markwon.strikethrough)
    implementation(libs.markwon.tables)
    implementation(libs.markwon.linkify)

    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.android)
}
