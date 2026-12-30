plugins { alias(libs.plugins.jvm) }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
dependencies { testImplementation(libs.junit); testImplementation(project(":core:storage")) }
dependencies { implementation(libs.dex); implementation(libs.sign) }

tasks.test {
    val pocket = providers.gradleProperty("pocketApk")
    if (pocket.isPresent) {
        val apk = rootProject.file(pocket.get())
        inputs.file(apk)
        systemProperty("pocketApk", apk.absolutePath)
    }
}
