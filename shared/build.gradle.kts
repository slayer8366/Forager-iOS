// Forager's shared domain code, built and tested here for iOS (dispatch 2026-12-01-shared-first-piece-ios; RECORD -234).
// The owner: the module lives "In Forager (Recommended)", and this repository takes it in by "Pin file plus fetch script
// (Recommended)". The planner's call, for the owner to keep or strike: this repository declares its own module over the
// fetched sources, because Forager's own shared/build.gradle.kts depends on Forager's root build (it applies the Kotlin
// plugin with no version). Targets as Forager's: jvm (JVM target 17), iosArm64 and iosSimulatorArm64.
//
// The main sources are not committed here. tools/fetch-shared.sh fetches Forager's shared/ at the commit in
// forager.pin into build/fetched/shared and refuses it unless the files on disk are the pinned git tree (design:
// docs/audits/2026-12-01-shared-first-piece-ios.md, section 2). The task is never up to date, so that check runs on every
// build that compiles this module, and a folder fetched for another pin is never compiled.
//
// The tests are this repository's own: kotlin.test copies of Forager's Android tests under names Kotlin/Native accepts,
// paired with the Android names in test-map.tsv (tools/shared-tests.py checks the pairing against the results).
//
// The shared database (dispatch 2026-12-03-shared-database-ios; RECORD -268, -269): from Forager 7f5e50e50 the fetched
// commonMain holds ForagerDatabase, its 18 entities, 8 DAOs and 21 migrations on Room 3 (androidx.room3), with an
// `expect object ForagerDatabaseConstructor` whose `actual` Room's compiler writes for each target. So this module runs
// Room's KSP for jvm, iosArm64 and iosSimulatorArm64, as Forager's own shared/build.gradle.kts there does. The database
// tests read Forager's exported schemas (app/schemas/...ForagerDatabase, 4.json to 24.json), fetched by the same script
// at the commit in forager-schemas.pin, which must be forager.pin's commit.
import java.security.MessageDigest
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.ksp)
}

val foragerPin = layout.projectDirectory.file("forager.pin")
val fetchScript = rootProject.layout.projectDirectory.file("tools/fetch-shared.sh")
// The task's declared output is the parent, so Gradle's own creation of output folders never makes an empty
// build/fetched/shared for the script to find.
val fetchedParent = layout.buildDirectory.dir("fetched")
val fetchedShared = fetchedParent.map { it.dir("shared") }
// :shared compiles only what the pin proves (dispatch 2026-12-01-shared-second-piece-ios, S3). The source sets' own folders
// under src/ are added to by kotlin.srcDir, not replaced, so a file put in src/commonMain here would be compiled beside the
// fetched code unchecked. This task refuses any file under src/ outside a test source set's folder, and the fetch depends
// on it, so every build that compiles the module runs it first. It is never up to date.
val ownSources = layout.projectDirectory.dir("src").asFile
val checkOwnSources by tasks.registering {
    description = "Refuses any file under shared/src outside the test source sets' folders: the main code is the pinned fetch only."
    outputs.upToDateWhen { false }
    val testFolders = provider { kotlin.sourceSets.names.filter { it.endsWith("Test") }.toSortedSet() }
    inputs.property("testFolders", testFolders.map { it.joinToString(",") })
    doLast {
        val allowed = testFolders.get()
        val files = if (ownSources.isDirectory) ownSources.walkTopDown().filter { it.isFile }.toList() else emptyList()
        val outside = files.map { it.relativeTo(ownSources).invariantSeparatorsPath }
            .filter { !it.contains('/') || it.substringBefore('/') !in allowed }
            .sorted()
        if (outside.isNotEmpty()) {
            throw GradleException(
                "REFUSED: ${outside.size} file(s) under shared/src outside the test source sets' folders " +
                    "(${allowed.joinToString(", ")}): ${outside.joinToString(", ") { "src/$it" }}. " +
                    ":shared compiles only the fetched, pinned folder (S3).",
            )
        }
        println("OK: shared/src holds ${files.size} files, all under test source sets' folders; no main source of this repository's own")
    }
}

val fetchForagerShared by tasks.registering(Exec::class) {
    description = "Fetches Forager's shared/ at the commit in forager.pin, refusing it unless the files on disk are the pinned tree."
    dependsOn(checkOwnSources)
    inputs.file(foragerPin)
    inputs.file(fetchScript)
    outputs.dir(fetchedParent)
    outputs.upToDateWhen { false }
    commandLine(
        "bash",
        fetchScript.asFile.absolutePath,
        foragerPin.asFile.absolutePath,
        fetchedShared.get().asFile.absolutePath,
    )
}

// Forager's exported schemas of ForagerDatabase, at the same commit as the code: the tests' MigrationTestHelper creates a
// version-4 database from 4.json and validates the migrated one against 24.json. Refused unless the two pin files name
// one commit, so the schemas can never be another commit's than the code under test.
val schemasPin = layout.projectDirectory.file("forager-schemas.pin")
// MigrationTestHelper reads <folder>/<the database's qualified name>/<version>.json, so the fetch lands in that subfolder.
val schemasRoot = fetchedParent.map { it.dir("schemas") }
val fetchedSchemas = schemasRoot.map { it.dir("com.zynergylabs.forager.app.data.local.ForagerDatabase") }
val fetchForagerSchemas by tasks.registering(Exec::class) {
    description = "Fetches Forager's exported ForagerDatabase schemas at the commit in forager-schemas.pin, which must be forager.pin's."
    dependsOn(fetchForagerShared)
    inputs.file(schemasPin)
    inputs.file(foragerPin)
    inputs.file(fetchScript)
    outputs.upToDateWhen { false }
    doFirst {
        fun commitOf(f: File): String =
            f.readLines().filter { it.startsWith("commit=") }.singleOrNull()?.substringAfter("=")
                ?: throw GradleException("FAILED: ${f.name} has no single 'commit=' line")
        val code = commitOf(foragerPin.asFile)
        val schemas = commitOf(schemasPin.asFile)
        if (code != schemas) {
            throw GradleException("REFUSED: forager-schemas.pin names commit $schemas, forager.pin $code; they must be one commit")
        }
        println("OK: forager-schemas.pin and forager.pin name one commit, $code")
    }
    commandLine(
        "bash",
        fetchScript.asFile.absolutePath,
        schemasPin.asFile.absolutePath,
        fetchedSchemas.get().asFile.absolutePath,
    )
}

// Forager's Android-made fixture databases (dispatch 2026-12-04-repositories-ios-build; RECORD -288, -291): the file written
// on an Android emulator by Android's own SQLite, read back here through the shared repositories on the JVM and the iOS
// simulator. Refused unless forager-fixture.pin names forager.pin's commit, and unless the file's SHA-256 is the pin's
// sha256=, which is Forager's own hash of it (AndroidMadeDatabaseTest.EMULATOR_SHA256). The test tasks depend on it, the
// test compiles do not: the tests find the file by the path generateSchemaPaths writes.
val fixturePin = layout.projectDirectory.file("forager-fixture.pin")
val fetchedFixture = fetchedParent.map { it.dir("android-made-database") }
fun pinValue(f: File, key: String): String =
    f.readLines().filter { it.startsWith("$key=") }.singleOrNull()?.substringAfter("=")
        ?: throw GradleException("FAILED: ${f.name} has no single '$key=' line")
// The same fetch and checks for each pinned fixture folder: the pin must name forager.pin's commit, the folder is fetched
// by tools/fetch-shared.sh and refused unless it is the pinned tree, and the file named by file= is refused unless its
// SHA-256 is the pin's sha256=.
fun registerPinnedFixture(taskName: String, pin: RegularFile, dest: Provider<Directory>, what: String) =
    tasks.register(taskName, Exec::class) {
        description = "Fetches $what at forager.pin's commit, refusing a wrong tree or hash."
        dependsOn(fetchForagerShared)
        inputs.file(pin)
        inputs.file(foragerPin)
        inputs.file(fetchScript)
        outputs.upToDateWhen { false }
        val pinFile = pin.asFile
        val codePin = foragerPin.asFile
        val destDir = dest.map { it.asFile }
        doFirst {
            val code = pinValue(codePin, "commit")
            val fixture = pinValue(pinFile, "commit")
            if (code != fixture) {
                throw GradleException("REFUSED: ${pinFile.name} names commit $fixture, forager.pin $code; they must be one commit")
            }
            println("OK: ${pinFile.name} and forager.pin name one commit, $code")
        }
        commandLine("bash", fetchScript.asFile.absolutePath, pinFile.absolutePath, dest.get().asFile.absolutePath)
        doLast {
            val name = pinValue(pinFile, "file")
            val want = pinValue(pinFile, "sha256")
            val file = File(destDir.get(), name)
            if (!file.isFile) throw GradleException("REFUSED: no $name in the fetched fixture folder ${destDir.get()}")
            val got = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
            if (got != want) {
                throw GradleException("REFUSED: $name is SHA-256 $got, ${pinFile.name} says $want")
            }
            println("OK: $name is SHA-256 $got (${file.length()} bytes), as ${pinFile.name} says")
        }
    }
val fetchForagerFixture = registerPinnedFixture("fetchForagerFixture", fixturePin, fetchedFixture, "Forager's Android-made fixture databases")

// Step 1's F (dispatch 2026-12-04-way-back-ios; RECORD -302, -303): Android's rows of the replayed walk, Forager's
// app/src/test/resources/fixtures/way-back-replay at forager.pin's commit, compared with the rows computed here by the
// copied WayBackReplayWalk (WayBackReplayComparisonTest). Checked as the fixture databases are.
val replayPin = layout.projectDirectory.file("forager-replay.pin")
val fetchedReplay = fetchedParent.map { it.dir("way-back-replay") }
val fetchForagerReplay = registerPinnedFixture("fetchForagerReplay", replayPin, fetchedReplay, "Forager's replayed-walk rows")

// The Journal (RECORD -348; Forager RECORD -2315, -2317): Android's GPX golden files, Forager's
// app/src/test/resources/fixtures/gpx-golden at forager.pin's commit, compared byte for byte with what the shared writer
// writes here (GpxGoldenComparisonTest), on the JVM and the iOS simulator. Checked as the fixture databases are.
val gpxPin = layout.projectDirectory.file("forager-gpx.pin")
val fetchedGpx = fetchedParent.map { it.dir("gpx-golden") }
val fetchForagerGpx = registerPinnedFixture("fetchForagerGpx", gpxPin, fetchedGpx, "Forager's GPX golden files")
// MGRS on iOS (dispatch 2026-12-07-mgrs-ios; RECORD -342; Forager RECORD -2311): Android's MGRS strings for 5,737 synthetic
// points, Forager's app/src/test/resources/fixtures/mgrs-golden at forager.pin's commit, compared byte for byte with the
// strings computed here (MgrsGoldenVectorsComparisonTest). Checked as the fixture databases are.
val mgrsPin = layout.projectDirectory.file("forager-mgrs.pin")
val fetchedMgrs = fetchedParent.map { it.dir("mgrs-golden") }
val fetchForagerMgrs = registerPinnedFixture("fetchForagerMgrs", mgrsPin, fetchedMgrs, "Forager's MGRS golden vectors")

// The tests find the schemas by absolute path: the iOS simulator's test process reads the host's file system (probe B2).
// The fixture's path is written here too, without fetching it, so the test compiles never wait on the fixture's fetch.
val generatedTestPaths = layout.buildDirectory.dir("generated/schema-paths")
val generateSchemaPaths by tasks.registering {
    description = "Writes the fetched schemas' and the fixture's absolute paths into Kotlin constants for the database tests."
    dependsOn(fetchForagerSchemas)
    val out = generatedTestPaths
    val dir = schemasRoot.map { it.asFile.absolutePath }
    val fixtureName = provider { pinValue(fixturePin.asFile, "file") }
    val fixture = fetchedFixture.map { it.asFile.absolutePath }
    val replayName = provider { pinValue(replayPin.asFile, "file") }
    val replay = fetchedReplay.map { it.asFile.absolutePath }
    val gpx = fetchedGpx.map { it.asFile.absolutePath }
    val mgrsName = provider { pinValue(mgrsPin.asFile, "file") }
    val mgrs = fetchedMgrs.map { it.asFile.absolutePath }
    outputs.dir(out)
    inputs.property("schemas", dir)
    inputs.property("fixture", fixture)
    inputs.property("fixtureName", fixtureName)
    inputs.property("replay", replay)
    inputs.property("replayName", replayName)
    inputs.property("gpx", gpx)
    inputs.property("mgrs", mgrs)
    inputs.property("mgrsName", mgrsName)
    doLast {
        val f = out.get().file("SchemaPaths.kt").asFile
        f.parentFile.mkdirs()
        f.writeText(
            "package com.zynergylabs.forager.app.data.local\n\n" +
                "/** Written by :shared:generateSchemaPaths: Forager's exported ForagerDatabase schemas, fetched at the pin. */\n" +
                "const val FORAGER_SCHEMA_DIR = \"${dir.get()}\"\n\n" +
                "/** Written by :shared:generateSchemaPaths: Forager's emulator-written fixture, fetched at the pin by :shared:fetchForagerFixture. */\n" +
                "const val FORAGER_FIXTURE_PATH = \"${fixture.get()}/${fixtureName.get()}\"\n\n" +
                "/** Written by :shared:generateSchemaPaths: Android's replayed-walk rows, fetched at the pin by :shared:fetchForagerReplay. */\n" +
                "const val FORAGER_REPLAY_PATH = \"${replay.get()}/${replayName.get()}\"\n\n" +
                "/** Written by :shared:generateSchemaPaths: Android's GPX golden files' folder, fetched at the pin by :shared:fetchForagerGpx. */\n" +
                "const val FORAGER_GPX_GOLDEN_DIR = \"${gpx.get()}\"\n\n" +
                "/** Written by :shared:generateSchemaPaths: Android's MGRS golden vectors, fetched at the pin by :shared:fetchForagerMgrs. */\n" +
                "const val FORAGER_MGRS_GOLDEN_PATH = \"${mgrs.get()}/${mgrsName.get()}\"\n",
        )
    }
}

// Every task that runs the tests needs the fixtures fetched and their hashes checked first.
tasks.matching { it.name == "jvmTest" || it.name == "iosSimulatorArm64Test" }.configureEach {
    dependsOn(fetchForagerFixture)
    dependsOn(fetchForagerReplay)
    dependsOn(fetchForagerGpx)
    dependsOn(fetchForagerMgrs)
}

// RECORD -291: Forager's AndroidMadeDatabase.kt (copied byte for byte) names java.io.File from pre-main 163efcecd, which
// commonTest cannot name, so it and its read test are compiled as platform code in jvmTest and in iosTest, where iosTest
// has a stand-in java.io.File (src/iosTest/kotlin/java/io/File.kt). The folder is under src/jvmTest, so checkOwnSources
// allows it.
val jvmAndIosTest = layout.projectDirectory.dir("src/jvmTest/jvmAndIos/kotlin")

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    // RECORD -322: the iOS tests run Room on iOS's own SQLite, as the app does; sqlite-framework's cinterop names no iOS
    // linker option, so the test executables link libsqlite3 here.
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.withType<org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable>().configureEach { linkerOpts("-lsqlite3") }
    }

    compilerOptions {
        // As Forager's shared/build.gradle.kts at 7f5e50e50: ForagerDatabaseConstructor is an `expect object` whose
        // `actual` Room's KSP writes; Kotlin marks expect/actual classes Beta and warns on each.
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(files(fetchedShared.map { it.dir("src/commonMain/kotlin") }).builtBy(fetchForagerShared))
            dependencies {
                // Room 3 at Forager's version (RECORD -268). api: the database's public types extend Room's.
                api(libs.room.runtime)
                // Step 1's leaves (RECORD -275): PressureProvider, RecordingHalts and LiveHeight import kotlinx.coroutines.flow.
                // Named here, as Forager's own build file names it, rather than reached through Room's dependencies.
                implementation(libs.coroutines.core)
                // Step 1's E (RECORD -294): ReturnWatch's lock, atomicfu's SynchronizedObject, as Forager's shared/build.gradle.kts
                // at d3149e27e names it. This repository's one atomicfu pin (0.33.0, :brouter's), not Forager's 0.28.0: :app's
                // framework resolves 0.33.0 whatever this says, so the simulator tests run the lock the app ships; the native
                // SynchronizedObject is the same source in 0.28.0 and 0.33.0 (docs/audits/2026-12-04-return-watch-ios.md, 3).
                implementation(libs.atomicfu)
            }
        }
        // RECORD -272: the iOS tests open the database through the app's own builder file, compiled here too, so the
        // simulator runs the driver and configuration the app ships (app/src/iosDatabase/kotlin; outside shared/src, so
        // checkOwnSources does not see it, and it is test code here). RECORD -322: that driver is Room's native one over
        // iOS's libsqlite3, and the iOS test binary carries no SQLite of its own (the bundled one is the JVM's only).
        // From Forager 970abaac5 (offline maps P1, Forager RECORD -2328) shared/ carries platform folders: the iOS and JVM
        // actuals of its expect declarations. Both compile from the same pinned fetch; nothing of this repository's own.
        iosMain {
            kotlin.srcDir(files(fetchedShared.map { it.dir("src/iosMain/kotlin") }).builtBy(fetchForagerShared))
        }
        jvmMain {
            kotlin.srcDir(files(fetchedShared.map { it.dir("src/jvmMain/kotlin") }).builtBy(fetchForagerShared))
        }
        iosTest {
            kotlin.srcDir(rootProject.layout.projectDirectory.dir("app/src/iosDatabase/kotlin"))
            kotlin.srcDir(jvmAndIosTest)
            dependencies {
                implementation(libs.sqlite.framework)
            }
        }
        jvmTest {
            kotlin.srcDir(jvmAndIosTest)
            dependencies {
                // The JVM tests' driver: androidx's bundled SQLite (the JVM has no system driver; the JVM is not the app).
                // Moved here from commonTest by RECORD -322, so the iOS test binary links iOS's SQLite only.
                implementation(libs.sqlite.bundled)
            }
        }
        commonTest {
            kotlin.srcDir(files(generatedTestPaths).builtBy(generateSchemaPaths))
            // Forager's own common tests, fetched with shared/ at the pin (from c38f2f5e2: RenameTrackUseCaseCommonTest), so
            // the rules both phones apply run here on the JVM and the iOS simulator as Forager runs them.
            kotlin.srcDir(files(fetchedShared.map { it.dir("src/commonTest/kotlin") }).builtBy(fetchForagerShared))
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.room.testing)
                implementation(libs.coroutines.test)
            }
        }
    }
}

// Room's compiler for each target, as Forager's shared/build.gradle.kts at 7f5e50e50.
dependencies {
    add("kspJvm", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
}

// Room writes the exported schema into this module's build folder (Forager's app/schemas/ is not in this repository),
// one folder per KSP task: kspKotlinJvm, kspKotlinIosArm64 and kspKotlinIosSimulatorArm64 each write their own 24.json,
// so no two tasks write one file (Forager's review S1, 2026-12-03: with one shared location and no file there, the three
// raced, two failures in four tries), and each target's export can be compared with Android's 24.json on its own.
val roomSchemas = layout.buildDirectory.dir("room-schemas")
tasks.withType<com.google.devtools.ksp.gradle.KspAATask>().configureEach {
    val out = roomSchemas.map { it.dir(name).asFile.path }
    kspConfig.processorOptions.put("room.schemaLocation", out)
}

// RECORD -355, -356 (the tests stay on iOS 26.2): the simulator tests run on the device named by IOS_TEST_SIMULATOR, which CI
// sets to the runner image's iPhone 17 Pro on iOS 26.2 (tools/ios-sim-check.sh). Without it the Kotlin Gradle plugin takes the
// first device of the first iOS runtime listed: iPhone 17 Pro on iOS 26.2 on the macos-26 image, a device on iOS 18.5 on
// macos-15. Unset (a local build), the plugin's own choice stands.
tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest>().configureEach {
    providers.environmentVariable("IOS_TEST_SIMULATOR").orNull?.let { device.set(it) }
}
