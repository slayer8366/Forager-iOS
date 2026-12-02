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
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

val foragerPin = layout.projectDirectory.file("forager.pin")
val fetchScript = rootProject.layout.projectDirectory.file("tools/fetch-shared.sh")
// The task's declared output is the parent, so Gradle's own creation of output folders never makes an empty
// build/fetched/shared for the script to find.
val fetchedParent = layout.buildDirectory.dir("fetched")
val fetchedShared = fetchedParent.map { it.dir("shared") }
val fetchForagerShared by tasks.registering(Exec::class) {
    description = "Fetches Forager's shared/ at the commit in forager.pin, refusing it unless the files on disk are the pinned tree."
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

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain {
            kotlin.srcDir(files(fetchedShared.map { it.dir("src/commonMain/kotlin") }).builtBy(fetchForagerShared))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
