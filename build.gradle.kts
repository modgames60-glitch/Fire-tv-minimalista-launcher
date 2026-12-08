plugins {
    id("com.android.application") version "8.5.2"
    id("org.jetbrains.kotlin.android") version "1.9.24"
}

android {
    namespace = "com.fireminimal.launcher"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.fireminimal.launcher"
        minSdk = 22          // Fire OS 5 em diante
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    // Projeto sem pastas: manifesto na raiz
    sourceSets.getByName("main").manifest.srcFile("AndroidManifest.xml")

    buildTypes {
        release {
            isMinifyEnabled = false
            // assina com a chave debug para o APK ser instalável direto
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

// Projeto sem pastas: todos os .kt ficam na raiz
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    source(fileTree(projectDir) { include("*.kt") })
}
