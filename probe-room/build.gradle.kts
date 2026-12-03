// Probe B (dispatch 2026-12-02-step1-probes; RECORD -253): Forager's 18 entities and 21 migrations under Room in common
// code, built for jvm and iosSimulatorArm64. Throwaway, never merged. Versions exactly as Forager pins them at d4475197b
// (gradle/libs.versions.toml there: room 2.8.4, ksp 2.3.12, kotlin 2.4.21, kotlinx-coroutines 1.11.0). androidx.sqlite
// 2.6.2 is the version room-runtime 2.8.4's own module metadata requires.
// Probe B2 (dispatch 2026-12-02-room3-probe; RECORD -259): Room 3.0.3 (androidx.room3) in place of 2.8.4, and
// androidx.sqlite 2.7.1, the version room3-runtime 3.0.3's own module metadata requires. KSP and Kotlin unchanged.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform") version "2.4.21"
    id("com.google.devtools.ksp") version "2.3.12"
}

val room = "3.0.3"
val sqlite = "2.7.1"
val coroutines = "1.11.0"

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    iosSimulatorArm64()

    sourceSets {
        commonMain {
            dependencies {
                implementation("androidx.room3:room3-runtime:$room")
                implementation("androidx.sqlite:sqlite-bundled:$sqlite")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:$coroutines")
            }
        }
        commonTest {
            kotlin.srcDir(layout.buildDirectory.dir("generated/probe-paths"))
            dependencies {
                implementation(kotlin("test"))
                implementation("androidx.room3:room3-testing:$room")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:$coroutines")
            }
        }
    }
}

dependencies {
    add("kspJvm", "androidx.room3:room3-compiler:$room")
    add("kspIosSimulatorArm64", "androidx.room3:room3-compiler:$room")
}

// Where Room writes the exported schema. A property, so CI can run each target's KSP into its own folder and compare both
// with Android's 24.json.
ksp {
    val schemaOut = providers.gradleProperty("probe.schemaOut").getOrElse("$projectDir/build/room-schemas")
    arg("room.schemaLocation", schemaOut)
}

// The tests read Forager's schema files (the committed copies, checked against Forager by tools/copies.py) by absolute
// path; the iOS simulator's test process reads the host's file system.
val generateProbePaths by tasks.registering {
    val out = layout.buildDirectory.dir("generated/probe-paths")
    val schemas = layout.projectDirectory.dir("android-schemas").asFile.absolutePath
    outputs.dir(out)
    inputs.property("schemas", schemas)
    doLast {
        val f = out.get().file("ProbePaths.kt").asFile
        f.parentFile.mkdirs()
        f.writeText(
            "package com.zynergylabs.forager.app.data.local\n\n" +
                "const val ANDROID_SCHEMA_DIR = \"$schemas\"\n",
        )
    }
}
tasks.matching { it.name.contains("TestKotlin") }.configureEach {
    dependsOn(generateProbePaths)
}
