import java.util.Properties

plugins { id("com.android.application"); id("org.jetbrains.kotlin.plugin.compose") }

// adresse proposée pour les captures d'essai : lue dans local.properties, jamais dans le dépôt
val mailCaptures = Properties().apply { rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
    .getProperty("mail.captures", "")

android {
    buildFeatures { resValues = true }
    namespace = "pixane.app"
    compileSdk = 36
    buildToolsVersion = "36.1.0"
    defaultConfig {
        applicationId = "be.chrypox.pixanephoto"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += "arm64-v8a" }
    }
    buildTypes {
        debug { applicationIdSuffix = ".essai"; resValue("string", "mail_captures", mailCaptures); ndk { abiFilters += "x86_64" } } // à côté de la vraie application, jamais à sa place
        release { isMinifyEnabled = false }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    androidResources { noCompress += "onnx" }
    sourceSets["main"].assets.directories.add(layout.buildDirectory.dir("modeles").get().asFile.path)
}

// modèles IA : déjà sur le PC (dossier commun de la Suite), jamais dans le dépôt
val modeles = tasks.register<Copy>("modeles") {
    from(File(System.getenv("LOCALAPPDATA") ?: ".", "Pixane/modeles"))
    include("suivi-vision.onnx", "suivi-decodeur.onnx", "lama-pixane.onnx", "agrandir-x4.onnx")
    into(layout.buildDirectory.dir("modeles"))
}
tasks.named("preBuild") { dependsOn(modeles) }

dependencies {
    implementation(project(":coeur"))
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.32.0")
    implementation(platform("androidx.compose:compose-bom:2026.04.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
}
