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
        versionCode = 5
        versionName = "0.2.2"
        ndk { abiFilters += "arm64-v8a" }
    }
    buildTypes {
        debug { applicationIdSuffix = ".essai"; resValue("string", "mail_captures", mailCaptures); ndk { abiFilters += "x86_64" } } // à côté de la vraie application, jamais à sa place
        // pour les proches qui essaient : captures, mais ni banc d'essai ni Internet ; s'installe par-dessus la version d'essai
        create("proche") {
            initWith(getByName("debug"))
            isDebuggable = false
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
        release {
            isMinifyEnabled = false
            // -Psimulee : la version publique sur la tablette simulée (captures des tutoriels), jamais à distribuer
            if (providers.gradleProperty("simulee").isPresent) { ndk { abiFilters += "x86_64" }; signingConfig = signingConfigs.getByName("debug") }
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    androidResources { noCompress += "onnx" }
    sourceSets["main"].assets.directories.add(layout.buildDirectory.dir("modeles").get().asFile.path)
    for (v in listOf("debug", "proche")) {
        sourceSets[v].kotlin.directories.add("src/captures/kotlin")
        sourceSets[v].res.directories.add("src/captures/res")
    }
    // -Pdemo=<dossier des traits> (avec -Psimulee) : pour filmer la démonstration, jamais à distribuer
    val demo = providers.gradleProperty("demo").orNull
    sourceSets["proche"].kotlin.directories.add("src/sansbanc/kotlin")
    sourceSets["release"].kotlin.directories.add(if (demo == null) "src/sansbanc/kotlin" else "src/demo/kotlin")
    if (demo != null) sourceSets["release"].assets.directories.add(demo)
    sourceSets["main"].assets.directories.add(layout.buildDirectory.dir("licences").get().asFile.path)
}

// modèles IA : déjà sur le PC (dossier commun de la Suite), jamais dans le dépôt
val modeles = tasks.register<Copy>("modeles") {
    from(File(System.getenv("LOCALAPPDATA") ?: ".", "Pixane/modeles"))
    include("suivi-vision.onnx", "suivi-decodeur.onnx", "lama-pixane.onnx", "agrandir-x4.onnx")
    into(layout.buildDirectory.dir("modeles"))
}
val licences = tasks.register<Copy>("licences") {
    from(rootDir) { include("LICENSE", "LICENSE.en.txt", "LICENCES_TIERS.md") }
    into(layout.buildDirectory.dir("licences"))
}
tasks.named("preBuild") { dependsOn(modeles, licences) }

dependencies {
    implementation(project(":coeur"))
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.32.0")
    implementation(platform("androidx.compose:compose-bom:2026.04.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
}
