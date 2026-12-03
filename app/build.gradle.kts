// The app (A1-1; pre-build sections 3 and 7, RECORD -201). iOS only for now: iosArm64 for devices, iosSimulatorArm64 for
// the runner's simulator; no iosX64, as :brouter. No dependency on :brouter until Phase C (T1). :shared from RECORD -269.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        // Static (T7): it links into the app executable, so nothing is embedded or signed at run time. A technical
        // name, not the app's display name.
        target.binaries.framework {
            baseName = "ForagerApp"
            isStatic = true
            // The shared database (RECORD -269): :shared is exported, so its public classes (ForagerDatabase, its DAOs,
            // entities, migrations and the generated ForagerDatabaseConstructor) are kept in the framework and its header,
            // with the Room runtime they need, before any app code calls them.
            export(project(":shared"))
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            // A2-1 (RECORD -225): linked, nothing drawn yet.
            implementation(libs.maplibre.compose)
            // Forager's shared code, the database among it (RECORD -269). api, as the framework's export requires.
            api(project(":shared"))
        }
        iosMain {
            // How the app opens the database (RECORD -272): one file, also compiled into :shared's iOS tests.
            kotlin.srcDir("src/iosDatabase/kotlin")
            dependencies {
                // androidx's bundled SQLite, shipped in the app (the owner: "Bundled SQLite (Recommended)", RECORD -272).
                implementation(libs.sqlite.bundled)
            }
        }
    }
}

// Strip control (throwaway, never merged; RECORD -273): the step that removes MapLibre Native's SQLite is removed.
