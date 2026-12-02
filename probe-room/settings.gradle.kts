// Probe B (dispatch 2026-12-02-step1-probes; RECORD -253): a standalone Gradle build, run with `./gradlew -p probe-room`,
// so the repository's own build (settings.gradle.kts, the catalog, :shared's own-sources gate) is not touched. Throwaway:
// branch probe/b-schema, never merged.
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            content { includeGroupByRegex("androidx\\..*") }
        }
        mavenCentral()
    }
}

rootProject.name = "probe-room"
