// Banc d'essai sur PC : gradlew :banc:run --args="effacer photo.png dossier x y"
plugins { id("org.jetbrains.kotlin.jvm"); application }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 } }
dependencies { implementation(project(":coeur")); implementation("com.microsoft.onnxruntime:onnxruntime:1.32.0") }
application { mainClass = "BancKt"; applicationDefaultJvmArgs = listOf("-Xmx2g", "-Dfile.encoding=UTF-8") }
