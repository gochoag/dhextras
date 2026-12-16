import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

fun loadKeyValueFile(file: java.io.File): Map<String, String> {
    if (!file.isFile) return emptyMap()
    val result = mutableMapOf<String, String>()
    file.readLines().forEach { rawLine ->
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith("#")) return@forEach
        val sep = line.indexOf('=')
        if (sep <= 0) return@forEach
        val key = line.substring(0, sep).trim()
        val value = line.substring(sep + 1).trim().removeSurrounding("\"").removeSurrounding("'")
        if (key.isNotEmpty() && value.isNotEmpty()) {
            result[key] = value
        }
    }
    return result
}

val localProps = Properties().apply {
    val localPropsFile = rootProject.file("local.properties")
    if (localPropsFile.isFile) {
        localPropsFile.inputStream().use { load(it) }
    }
}
val androidEnv = loadKeyValueFile(rootProject.file(".env"))

fun resolveConfigUrl(gradleProp: String, envKey: String, fallback: String): String {
    val fromGradle = (project.findProperty(gradleProp) as String?)?.trim()
    if (!fromGradle.isNullOrEmpty()) return fromGradle
    val fromLocalProps = localProps.getProperty(envKey)?.trim()
    if (!fromLocalProps.isNullOrEmpty()) return fromLocalProps
    val fromAndroidEnv = androidEnv[envKey]?.trim()
    if (!fromAndroidEnv.isNullOrEmpty()) return fromAndroidEnv
    return fallback
}

val releaseApiBaseUrl: String = resolveConfigUrl(
    gradleProp = "DHEXTRAS_API_BASE_URL",
    envKey = "ANDROID_RELEASE_API_BASE_URL",
    fallback = "https://api.dhextras.tecnomovil.example",
)

val debugApiBaseUrl: String = resolveConfigUrl(
    gradleProp = "DHEXTRAS_DEBUG_API_BASE_URL",
    envKey = "ANDROID_DEBUG_API_BASE_URL",
    fallback = "http://127.0.0.1:8000",
)

android {
    namespace = "com.dhextras.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dhextras.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"$debugApiBaseUrl\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            buildConfigField("String", "API_BASE_URL", "\"$releaseApiBaseUrl\"")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        create("localRelease") {
            initWith(getByName("release"))
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            buildConfigField("String", "API_BASE_URL", "\"$debugApiBaseUrl\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.foundation)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
