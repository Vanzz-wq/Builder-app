pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Keep the large host-only Android test runtime off shared CI Maven Central quotas.
        if (providers.gradleProperty("ciGraphics").isPresent) {
            maven("https://maven-central.storage-download.googleapis.com/maven2/") {
                content { includeGroup("org.robolectric") }
            }
        }
        mavenCentral()
    }
}
rootProject.name = "BuilderApp"
include(":app", ":core:common", ":core:buildengine", ":core:toolchain", ":core:security", ":core:storage")
