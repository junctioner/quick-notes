import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// One stable signing identity is shared by debug, release, local and CI builds.
// Local values live in android/keystore.properties (gitignored); CI injects env vars.
val signingPropertiesFile = rootProject.file("keystore.properties")
val signingProperties = Properties().apply {
    if (signingPropertiesFile.isFile) {
        signingPropertiesFile.inputStream().use { load(it) }
    }
}
fun signingValue(environmentName: String, propertyName: String): String? =
    System.getenv(environmentName)?.takeIf(String::isNotBlank)
        ?: signingProperties.getProperty(propertyName)?.takeIf(String::isNotBlank)

val signingStoreFilePath = signingValue("ANDROID_KEYSTORE_PATH", "storeFile")
val signingStorePassword = signingValue("ANDROID_KEYSTORE_PASSWORD", "storePassword")
val signingKeyAlias = signingValue("ANDROID_KEY_ALIAS", "keyAlias")
val signingKeyPassword = signingValue("ANDROID_KEY_PASSWORD", "keyPassword")
val stableSigningConfigured = listOf(
    signingStoreFilePath,
    signingStorePassword,
    signingKeyAlias,
    signingKeyPassword
).all { it != null }

if (listOf(signingStoreFilePath, signingStorePassword, signingKeyAlias, signingKeyPassword).any { it != null } &&
    !stableSigningConfigured
) {
    throw GradleException(
        "Stable signing is only partially configured. Set all four signing values in " +
            "android/keystore.properties or the ANDROID_KEYSTORE_* environment variables."
    )
}

if (stableSigningConfigured && !rootProject.file(signingStoreFilePath!!).isFile) {
    throw GradleException("Stable signing keystore not found: ${rootProject.file(signingStoreFilePath!!)}")
}

android {
    namespace = "com.junctioner.quicknotes"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.junctioner.quicknotes"
        minSdk = 26
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 1
        versionName = "0.1.0"
    }

    if (stableSigningConfigured) {
        signingConfigs {
            create("stable") {
                storeFile = rootProject.file(signingStoreFilePath!!)
                storePassword = signingStorePassword
                keyAlias = signingKeyAlias
                keyPassword = signingKeyPassword
            }
        }
        buildTypes {
            getByName("debug") {
                signingConfig = signingConfigs.getByName("stable")
            }
            getByName("release") {
                signingConfig = signingConfigs.getByName("stable")
            }
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

if (!stableSigningConfigured) {
    tasks.configureEach {
        if (name == "assembleDebug" || name == "assembleRelease") {
            doFirst {
                throw GradleException(
                    "Stable signing is not configured. See android/keystore.properties " +
                        "or the repository's stable signing setup instructions. Refusing to create an APK " +
                        "with an ephemeral debug key."
                )
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.jgit)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.room.testing)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
