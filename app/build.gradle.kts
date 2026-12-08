// The app (A1-1; pre-build sections 3 and 7, RECORD -201). iOS only for now: iosArm64 for devices, iosSimulatorArm64 for
// the runner's simulator; no iosX64, as :brouter. No dependency on :brouter until Phase C (T1). :shared from RECORD -269.
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// RECORD -328: MapLibre Native's runtime cinterop klib (maplibre-native-ffi-runtime-metal), the one carrying
// libmaplibre-native-c.a, by its file name in the Gradle cache (metal-<target>Cinterop-maplibreNativeRuntimeMain.klib).
val MAPLIBRE_RUNTIME_KLIB = "Cinterop-maplibreNativeRuntimeMain"

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        // RECORD -322: the database runs on iOS's own SQLite. sqlite-framework's cinterop names no iOS linker option, so the
        // test executables link libsqlite3 here, as the app does through iosApp/project.yml's -lsqlite3.
        target.binaries.withType<org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable>().configureEach { linkerOpts("-lsqlite3") }
        // RECORD -328 (the owner: "Strip it from tests too (Recommended)"): the test executable is linked from the klibs,
        // so MapLibre Native's own SQLite (3.45.3, member sqlite3.c.o of the runtime klib's libmaplibre-native-c.a) would be
        // the SQLite there, ahead of -lsqlite3 (app run 47610345280). The test compilation takes, in place of that klib, a
        // copy whose library went through tools/strip-maplibre-sqlite.sh; the native link reads its libraries from the
        // compilation's compileDependencyFiles (KGP 2.4.21, KotlinNativeLink.libraries), so the tests run iOS's SQLite, as
        // the app does. The framework keeps its own strip below.
        val test = target.compilations.getByName("test")
        val original = test.compileDependencyFiles
        val stripped = tasks.register<StripMapLibreSqliteKlib>("stripMapLibreSqliteKlib" + target.name.replaceFirstChar { it.uppercase() } + "Test") {
            source.from(original.filter { it.name.contains(MAPLIBRE_RUNTIME_KLIB) })
            script.set(rootProject.layout.projectDirectory.file("tools/strip-maplibre-sqlite.sh"))
            klib.set(layout.buildDirectory.file("stripped-klibs/${target.name}/maplibre-native-runtime-stripped.klib"))
        }
        test.compileDependencyFiles = files(original.filter { !it.name.contains(MAPLIBRE_RUNTIME_KLIB) }, stripped.flatMap { it.klib })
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
                implementation(libs.sqlite.framework)
                // The Core Location wrapper's flow (dispatch 2026-12-03-location-adapter-ios): named, as :shared names it,
                // rather than reached through Compose.
                implementation(libs.coroutines.core)
            }
        }
        iosTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
            // The frame's sheet tests drive its VoiceOver actions by semantics (RECORD -331, the review's S3).
            implementation(libs.compose.ui.test)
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


/**
 * Copies MapLibre Native's runtime klib with its libmaplibre-native-c.a passed through tools/strip-maplibre-sqlite.sh (the
 * script's refusals apply: exactly one sqlite3.c.o carrying MapLibre's source id, no other SQLite left). Refuses unless
 * exactly one klib and exactly one libmaplibre-native-c.a are found. The script's lines reach the build log.
 */
abstract class StripMapLibreSqliteKlib : DefaultTask() {
    @get:InputFiles abstract val source: ConfigurableFileCollection
    @get:InputFile abstract val script: RegularFileProperty
    @get:OutputFile abstract val klib: RegularFileProperty

    @TaskAction
    fun strip() {
        val inputs = source.files.toList()
        if (inputs.size != 1) throw GradleException("stripMapLibreSqliteKlib: ${inputs.size} klibs named *$MAPLIBRE_RUNTIME_KLIB_NAME*, not 1: $inputs")
        val input = inputs.single()
        val work = File(temporaryDir, "unpacked").apply { deleteRecursively(); mkdirs() }
        ZipFile(input).use { zip ->
            zip.entries().asSequence().forEach { e ->
                val out = File(work, e.name)
                if (!out.canonicalPath.startsWith(work.canonicalPath + File.separator)) throw GradleException("stripMapLibreSqliteKlib: entry outside the folder: ${e.name}")
                if (e.isDirectory) out.mkdirs() else { out.parentFile.mkdirs(); zip.getInputStream(e).use { i -> out.outputStream().use { i.copyTo(it) } } }
            }
        }
        val libs = work.walkTopDown().filter { it.isFile && it.name == "libmaplibre-native-c.a" }.toList()
        if (libs.size != 1) throw GradleException("stripMapLibreSqliteKlib: ${libs.size} libmaplibre-native-c.a in $input, not 1")
        val process = ProcessBuilder("bash", script.get().asFile.absolutePath, libs.single().absolutePath).redirectErrorStream(true).start()
        process.inputStream.bufferedReader().forEachLine { println(it) }
        val code = process.waitFor()
        if (code != 0) throw GradleException("tools/strip-maplibre-sqlite.sh failed on ${libs.single()} from $input (exit $code)")
        val target = klib.get().asFile
        target.parentFile.mkdirs()
        ZipOutputStream(target.outputStream()).use { zos ->
            work.walkTopDown().filter { it != work }.sortedBy { it.relativeTo(work).invariantSeparatorsPath }.forEach { f ->
                val name = f.relativeTo(work).invariantSeparatorsPath + if (f.isDirectory) "/" else ""
                zos.putNextEntry(ZipEntry(name))
                if (f.isFile) f.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
        println("OK: stripMapLibreSqliteKlib: ${input.name} copied to $target with MapLibre Native's SQLite stripped from its libmaplibre-native-c.a")
    }

    private companion object { const val MAPLIBRE_RUNTIME_KLIB_NAME = "Cinterop-maplibreNativeRuntimeMain" }
}

// RECORD -355, -356 (the tests stay on iOS 26.2): the simulator tests run on the device named by IOS_TEST_SIMULATOR, which CI
// sets to the runner image's iPhone 17 Pro on iOS 26.2 (tools/ios-sim-check.sh). Without it the Kotlin Gradle plugin takes the
// first device of the first iOS runtime listed: iPhone 17 Pro on iOS 26.2 on the macos-26 image, a device on iOS 18.5 on
// macos-15. Unset (a local build), the plugin's own choice stands.
tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest>().configureEach {
    providers.environmentVariable("IOS_TEST_SIMULATOR").orNull?.let { device.set(it) }
}
