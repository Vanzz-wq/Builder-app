plugins {
    alias(libs.plugins.application)
    alias(libs.plugins.android)
    alias(libs.plugins.compose)
    alias(libs.plugins.ksp)
}

val samples by tasks.registering(Sync::class) {
    from("../sample-projects") {
        include("hello/main.builder", "pocket/src/**", "pocket/build.gradle",
            "pocket/settings.gradle", "pocket/gradle/verification-metadata.xml")
    }
    into(layout.buildDirectory.dir("sampleAssets"))
}

android {
    namespace = "dev.builderapp"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.builderapp"
        minSdk = 26
        targetSdk = 35
        versionCode = 4
        versionName = "0.2.0-alpha.3"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    testOptions.unitTests.isIncludeAndroidResources = true
    if (providers.gradleProperty("ciGraphics").isPresent) {
        testOptions.unitTests.all {
            it.systemProperty("robolectric.dependency.repo.url",
                "https://maven-central.storage-download.googleapis.com/maven2/")
        }
    }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("sampleAssets"))
    packaging.resources.excludes += setOf("META-INF/DEPENDENCIES", "META-INF/INDEX.LIST")
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:storage"))
    implementation(project(":core:security"))
    implementation(project(":core:toolchain"))
    implementation(project(":core:buildengine"))
    implementation(libs.room)
    ksp(libs.processor)
    implementation(libs.data)
    implementation(libs.activity)
    implementation(libs.compose)
    implementation(libs.lifecycle)
    implementation(libs.model)
    implementation(libs.coroutines)
    implementation(libs.document)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.composeTest)
}
tasks.named("preBuild") { dependsOn(samples) }
