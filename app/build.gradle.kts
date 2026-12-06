// The app (A1-1; pre-build sections 3 and 7, RECORD -201). iOS only for now: iosArm64 for devices, iosSimulatorArm64 for
// the runner's simulator; no iosX64, as :brouter. No dependency on :brouter until Phase C (T1). :shared from RECORD -269.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        // RECORD -322: the database runs on iOS's own SQLite. sqlite-framework's cinterop names no iOS linker option, so the
        // test executables link libsqlite3 here, as the app does through iosApp/project.yml's -lsqlite3.
        target.binaries.withType<org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable>().configureEach { linkerOpts("-lsqlite3") }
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
            // How the app opens the database (RECORD -272, -322): one file, also compiled into :shared's iOS tests.
            kotlin.srcDir("src/iosDatabase/kotlin")
            dependencies {
                // Room's native driver over iOS's own libsqlite3 (the owner: "Switch to iOS's SQLite", RECORD -322, superseding
                // -272's bundled SQLite). The app links -lsqlite3 (iosApp/project.yml); no SQLite is compiled into the app.
                implementation(libs.sqlite.bundled) // PLANT
                // The Core Location wrapper's flow (dispatch 2026-12-03-location-adapter-ios): named, as :shared names it,
                // rather than reached through Compose.
                implementation(libs.coroutines.core)
            }
        }
        iosTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
        }
    }
}

// One SQLite in the app (RECORD -273; from RECORD -322, the owner: "Switch to iOS's SQLite", it is iOS's): MapLibre Native's
// static library carries its own SQLite 3.45.3 (member sqlite3.c.o). After every framework link,
// tools/strip-maplibre-sqlite.sh removes it from the framework's binary, refusing unless that member is exactly as expected
// and the framework carries no other SQLite, so Room's driver and MapLibre both bind their sqlite3 names from iOS's
// libsqlite3 at the app's link (-lsqlite3). Xcode's embed task copies the stripped framework from this task's output.
val stripMapLibreSqlite = rootProject.layout.projectDirectory.file("tools/strip-maplibre-sqlite.sh")
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinNativeLink>().configureEach {
    val isFramework = binary is org.jetbrains.kotlin.gradle.plugin.mpp.Framework
    val frameworkDir = binary.outputFile
    val baseName = binary.baseName
    val script = stripMapLibreSqlite.asFile
    if (isFramework) {
        inputs.file(script)
        doLast {
            val bin = File(frameworkDir, baseName)
            // Its lines go through Gradle's output (println), so they reach the build log; inheritIO would bypass it.
            val process = ProcessBuilder("bash", script.absolutePath, bin.absolutePath).redirectErrorStream(true).start()
            process.inputStream.bufferedReader().forEachLine { println(it) }
            val code = process.waitFor()
            if (code != 0) throw GradleException("tools/strip-maplibre-sqlite.sh failed on $bin (exit $code)")
        }
    }
}
