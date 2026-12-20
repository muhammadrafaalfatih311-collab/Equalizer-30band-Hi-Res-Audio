import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

/**
 * Helper aman untuk membaca GOOGLE_API_KEY tanpa hardcode di kode sumber:
 * 1. Prioritas pertama: file local.properties (diabaikan oleh Git)
 * 2. Fallback: environment variable GOOGLE_API_KEY (CI/CD GitHub Actions)
 * 3. Default: string kosong "" (aplikasi tetap berjalan 100% offline)
 */
fun readGoogleApiKey(): String {
    val localPropsFile = rootProject.file("local.properties")
    if (localPropsFile.exists()) {
        val props = Properties()
        localPropsFile.inputStream().use { props.load(it) }
        val key = props.getProperty("GOOGLE_API_KEY")?.trim()
        if (!key.isNullOrEmpty()) return key
    }
    return System.getenv("GOOGLE_API_KEY")?.trim().orEmpty()
}

fun escapeBuildConfigString(value: String): String {
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "")
        .replace("\r", "")
}

val googleApiKey = escapeBuildConfigString(readGoogleApiKey())

android {
    namespace = "com.rafa.pro30banddsp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.rafa.pro30banddsp"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField("String", "GOOGLE_API_KEY", "\"$googleApiKey\"")
    }

    signingConfigs {
        val ksPath = System.getenv("KEYSTORE_FILE")?.trim()
        val ksPassword = System.getenv("KEYSTORE_PASSWORD")
        val kAlias = System.getenv("KEY_ALIAS")
        val kPassword = System.getenv("KEY_PASSWORD")

        if (!ksPath.isNullOrEmpty() &&
            !ksPassword.isNullOrEmpty() &&
            !kAlias.isNullOrEmpty() &&
            !kPassword.isNullOrEmpty()
        ) {
            val ksFile = file(ksPath)
            if (ksFile.exists()) {
                create("release") {
                    storeFile = ksFile
                    storePassword = ksPassword
                    keyAlias = kAlias
                    keyPassword = kPassword
                }
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let { releaseSigning ->
                signingConfig = releaseSigning
            }
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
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

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
