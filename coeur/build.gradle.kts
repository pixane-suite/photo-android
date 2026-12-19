// Les calculs (IA comprise), sans rien d'Android : le même code tourne sur la tablette et sur le banc d'essai du PC.
plugins { id("org.jetbrains.kotlin.jvm") }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 } }
dependencies { compileOnly("com.microsoft.onnxruntime:onnxruntime:1.32.0") }
