import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Opcional: coloque TMDB_API_KEY=suachave no local.properties para já vir preenchida.
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val tmdbKeyFromProps: String = localProps.getProperty("TMDB_API_KEY") ?: ""

// Chave de assinatura própria (fora do Git). Sem ela, o release é assinado com a chave de debug.
// Veja o README: app/keystore.properties com storeFile, storePassword, keyAlias e keyPassword.
val keystoreProps = Properties().apply {
    val file = rootProject.file("app/keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val hasReleaseKey = keystoreProps.getProperty("storeFile") != null ||
    System.getenv("REELIO_KEYSTORE_PATH") != null

android {
    namespace = "io.github.pernambucopirate.reelio"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.pernambucopirate.reelio"
        // Android 5.0+. APIs mais novas são usadas só quando o aparelho tem (ver Build.VERSION.SDK_INT).
        minSdk = 21
        targetSdk = 35
        versionCode = 3
        versionName = "2.0.0"
        buildConfigField("String", "TMDB_API_KEY", "\"$tmdbKeyFromProps\"")
    }

    signingConfigs {
        create("release") {
            if (hasReleaseKey) {
                storeFile = file(System.getenv("REELIO_KEYSTORE_PATH") ?: keystoreProps.getProperty("storeFile"))
                storePassword = System.getenv("REELIO_KEYSTORE_PASSWORD") ?: keystoreProps.getProperty("storePassword")
                keyAlias = System.getenv("REELIO_KEY_ALIAS") ?: keystoreProps.getProperty("keyAlias")
                keyPassword = System.getenv("REELIO_KEY_PASSWORD") ?: keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Com chave própria, usa ela; senão, a de debug (dá para instalar direto no celular).
            signingConfig = if (hasReleaseKey) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        // java.time (datas) em Android anteriores ao 8.
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // F-Droid e IzzyOnDroid pedem que o bloco de dependências criptografado não vá no APK.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    lint {
        // Traduções novas podem chegar aos poucos pela comunidade.
        disable += "MissingTranslation"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.coil.compose)
}
