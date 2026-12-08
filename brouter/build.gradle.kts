// The BRouter port: one KMP library module (Phase 1 report, item C). Kotlin 2.3.10 exactly; targets jvm (JVM target 17),
// iosArm64 and iosSimulatorArm64; no androidTarget and no iosX64 (item C, "Targets"; item G, "The macOS label").
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

// Item D: the oracle is BRouter 1.7.10's read-only release jar, fetched and checked by tools/fetch-oracle.sh into
// build/oracle. Nothing is committed. Only jvmTest sees it; it never reaches commonMain or the iOS targets.
val oracleDir = layout.buildDirectory.dir("oracle")
val oracleJar = oracleDir.map { it.file("brouter-1.7.10-ro.jar") }
val fetchOracle by tasks.registering(Exec::class) {
    description = "Fetches BRouter 1.7.10's release zip and its -ro jar, refusing either unless it matches its pins."
    val scripts = rootProject.layout.projectDirectory.dir("tools")
    inputs.file(scripts.file("fetch-oracle.sh"))
    inputs.file(scripts.file("fetch-pinned.sh"))
    outputs.dir(oracleDir)
    commandLine("bash", scripts.file("fetch-oracle.sh").asFile.absolutePath, oracleDir.get().asFile.absolutePath)
}

// Step 2b (Amendment 3, Part B): bionic's msun cos and atan2 built from their pinned C sources with Android's flags, the
// reference the port is compared against. tools/msun-ref/build-ref.sh fails unless the sources match their pins, clang
// and gcc agree, and the outputs carry the research's SHA-256. Only jvmTest reads it; commonTest reads the committed
// copy (MsunReference.kt), which jvmTest checks against this build line for line.
val msunRefDir = layout.buildDirectory.dir("msun-ref")
val msunReference by tasks.registering(Exec::class) {
    description = "Builds bionic's msun cos and atan2 from pinned sources and runs them over the step 2b inputs."
    val refTools = rootProject.layout.projectDirectory.dir("tools/msun-ref")
    inputs.dir(refTools)
    inputs.file(rootProject.layout.projectDirectory.file("tools/fetch-pinned.sh"))
    outputs.dir(msunRefDir)
    commandLine("bash", refTools.file("build-ref.sh").asFile.absolutePath, msunRefDir.get().asFile.absolutePath)
}

// Item I, step 1 (Amendment 3 Part B; RECORD -45): the four brouter.de tiles and F0's fixture, fetched from the
// Forager-iOS release by tools/fetch-tiles.sh into build/tiles, each refused unless its size and SHA-256 match
// tools/tile-pins.tsv (a byte-for-byte copy of the release's own pin file). Nothing is committed. jvmTest is the first
// task whose tests read a tile (tiles/TilePinsTest), so the fetch hangs off it; only jvmTest sees the tiles.
val tilesRelease = "https://github.com/slayer8366/Forager-iOS/releases/download/brouter-tiles-2026-10-30"
val tilesDir = layout.buildDirectory.dir("tiles")
val tilePins = rootProject.layout.projectDirectory.file("tools/tile-pins.tsv")
val fetchTiles by tasks.registering(Exec::class) {
    description = "Fetches the pinned tiles from the brouter-tiles-2026-10-30 release, refusing any that differs from its pin."
    val scripts = rootProject.layout.projectDirectory.dir("tools")
    inputs.file(scripts.file("fetch-tiles.sh"))
    inputs.file(scripts.file("fetch-pinned.sh"))
    inputs.file(tilePins)
    inputs.property("release", tilesRelease)
    outputs.dir(tilesDir)
    commandLine(
        "bash",
        scripts.file("fetch-tiles.sh").asFile.absolutePath,
        tilesDir.get().asFile.absolutePath,
        tilesRelease,
        tilePins.asFile.absolutePath,
    )
}

// The cosine rows' tiles (session 72's dispatch 5; session 75): the five brouter.de tiles of the release
// brouter-cos-tiles-2026-11-17, fetched by tools/fetch-tiles.sh into build/tiles-cos, each refused unless its size and
// SHA-256 match tools/tile-pins-cos.tsv (a byte-for-byte copy of that release's own pin file). A folder of their own:
// RGenerator and LBGenerator list build/tiles/segments, so a tile there would reshuffle R, CR and LB (s72 §3.2).
val cosTilesRelease = "https://github.com/slayer8366/Forager-iOS/releases/download/brouter-cos-tiles-2026-11-17"
val cosTilesDir = layout.buildDirectory.dir("tiles-cos")
val cosTilePins = rootProject.layout.projectDirectory.file("tools/tile-pins-cos.tsv")
val fetchCosTiles by tasks.registering(Exec::class) {
    description = "Fetches the cosine rows' tiles from the brouter-cos-tiles-2026-11-17 release, refusing any that differs from its pin."
    val scripts = rootProject.layout.projectDirectory.dir("tools")
    inputs.file(scripts.file("fetch-tiles.sh"))
    inputs.file(scripts.file("fetch-pinned.sh"))
    inputs.file(cosTilePins)
    inputs.property("release", cosTilesRelease)
    outputs.dir(cosTilesDir)
    commandLine(
        "bash",
        scripts.file("fetch-tiles.sh").asFile.absolutePath,
        cosTilesDir.get().asFile.absolutePath,
        cosTilesRelease,
        cosTilePins.asFile.absolutePath,
    )
}

// Stratum F0h (RECORD -58): Forager's heighted Harriman square, fetched by tools/fetch-f0h.sh from Forager's raw file at
// commit d6e2a0415 into build/tiles-f0h/f0h, refused unless its size and SHA-256 match the pins in that script. Not in
// the tile release or tools/tile-pins.tsv. Wired here as on brouter-port (RECORD -74): a fetch the oracle's test JVM
// depends on, and a folder property (TestTiles.f0h).
val f0hDir = layout.buildDirectory.dir("tiles-f0h")
val fetchF0h by tasks.registering(Exec::class) {
    description = "Fetches F0h's heighted W75_N40.rd5 from Forager at d6e2a0415, refusing it unless it matches its pins."
    val scripts = rootProject.layout.projectDirectory.dir("tools")
    inputs.file(scripts.file("fetch-f0h.sh"))
    inputs.file(scripts.file("fetch-pinned.sh"))
    outputs.dir(f0hDir)
    commandLine("bash", scripts.file("fetch-f0h.sh").asFile.absolutePath, f0hDir.get().asFile.absolutePath)
}

// Step 5d's route-ways test (RECORD -65, -74): Forager's drop-off square and points.json at a0535ece, fetched by
// tools/fetch-dropoff.sh into build/tiles-dropoff/dropoff, each refused unless it matches its pins in that script.
val dropoffDir = layout.buildDirectory.dir("tiles-dropoff")
val fetchDropoff by tasks.registering(Exec::class) {
    description = "Fetches Forager's drop-off W75_N40.rd5 and points.json at a0535ece, refusing either unless it matches its pins."
    val scripts = rootProject.layout.projectDirectory.dir("tools")
    inputs.file(scripts.file("fetch-dropoff.sh"))
    inputs.file(scripts.file("fetch-pinned.sh"))
    outputs.dir(dropoffDir)
    commandLine("bash", scripts.file("fetch-dropoff.sh").asFile.absolutePath, dropoffDir.get().asFile.absolutePath)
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
        commonMain.dependencies {
            // api: okio's Path is in the entry point's signatures (item C, "what the port exposes").
            api(libs.okio)
            // ProfileCache's lock (RECORD -91): SynchronizedObject; implementation, so it stays out of the port's signatures.
            implementation(libs.atomicfu)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        jvmTest.dependencies {
            implementation(files(oracleJar).builtBy(fetchOracle))
            // The coverage reader (E3Coverage): R6's .exec read against the oracle jar's own class files.
            implementation(libs.jacoco.core)
        }
    }
}

// Step 1b (Amendment 3 Part B; RECORD -46): R6's JaCoCo agent, the latest org.jacoco.agent release in Maven Central's
// metadata on 2026-10-30, pinned by size and SHA-256 in tools/fetch-jacoco.sh. Only the e3Strata task reads it.
val jacocoDir = layout.buildDirectory.dir("jacoco-agent")
val fetchJacoco by tasks.registering(Exec::class) {
    description = "Fetches JaCoCo's runtime agent for E3's R6, refusing it unless it matches its pin."
    val scripts = rootProject.layout.projectDirectory.dir("tools")
    inputs.file(scripts.file("fetch-jacoco.sh"))
    inputs.file(scripts.file("fetch-pinned.sh"))
    outputs.dir(jacocoDir)
    commandLine("bash", scripts.file("fetch-jacoco.sh").asFile.absolutePath, jacocoDir.get().asFile.absolutePath)
}

// The oracle's test JVM, shared by jvmTest and e3Strata.
fun Test.oracleJvm() {
    dependsOn(fetchOracle, msunReference, fetchTiles, fetchF0h, fetchDropoff, fetchCosTiles)
    systemProperty("brouter.oracle.dir", oracleDir.get().asFile.absolutePath)
    systemProperty("brouter.tiles.dir", tilesDir.get().asFile.absolutePath)
    systemProperty("brouter.tiles.cos.dir", cosTilesDir.get().asFile.absolutePath)
    systemProperty("brouter.tiles.cos.pins", cosTilePins.asFile.absolutePath)
    systemProperty("brouter.tiles.f0h.dir", f0hDir.get().asFile.absolutePath)
    systemProperty("brouter.tiles.dropoff.dir", dropoffDir.get().asFile.absolutePath)
    systemProperty("brouter.tiles.pins", tilePins.asFile.absolutePath)
    systemProperty("brouter.msunref.dir", msunRefDir.get().asFile.absolutePath)
    // The planner's call (RECORD -24): the oracle runs with libm's intrinsics off, so HotSpot's Math.cos is fdlibm's.
    // -XX:-UseLibmIntrinsic exists only on x86 (RECORD -21). An aarch64 HotSpot refuses it and does not start: seen on
    // macos-26 (RECORD -37; tools/jvm-probe/probe.sh): "Unrecognized VM option 'UseLibmIntrinsic'", exit 1. aarch64's own
    // switch is -XX:DisableIntrinsic=_dcos (RECORD -21); on that runner it takes Math.cos from 11,628 of 200,000 inputs
    // unequal to StrictMath.cos (fdlibm) to 0, interpreted and JIT-compiled alike. The test JVM is the JVM running Gradle
    // (no toolchain is set), so that JVM's os.arch picks. Any other arch is refused rather than run with a guessed flag.
    when (val arch = providers.systemProperty("os.arch").get()) {
        "amd64", "x86_64" -> jvmArgs("-XX:+UnlockDiagnosticVMOptions", "-XX:-UseLibmIntrinsic")
        "aarch64" -> jvmArgs("-XX:+UnlockDiagnosticVMOptions", "-XX:DisableIntrinsic=_dcos")
        else -> throw GradleException("brouter jvmTest: no libm intrinsic setting for os.arch '$arch' (RECORD -37)")
    }
    testLogging {
        events("passed", "skipped", "failed")
        showStandardStreams = true
    }
}

// Phase 1 report, E1 [FBD]: "The expensive runs are not per push." E3's stratum runs (the e3.strata package) belong to a
// task run when expected values are written or rewritten, so jvmTest leaves them out and e3Strata runs only them.
val e3StrataPackage = "com.zynergylabs.forager.brouter.oracle.e3.strata.*"
val jvmTestTask = tasks.named<Test>("jvmTest") {
    oracleJvm()
    filter { excludeTestsMatching(e3StrataPackage) }
    // Step 5b: NodeHashMapOrderTest reads java.util.HashMap's table to see its tree bins and to refuse equal-hash ones.
    // Reflection only; nothing in the oracle changes.
    jvmArgs("--add-opens=java.base/java.util=ALL-UNNAMED")
    // RECORD -165 ("Add the flag (Recommended)"): SearchBoundaryTest compares every throw's message, and a JIT-compiled
    // implicit exception can be thrown preallocated with no message. jvmTest only; not oracleJvm(), which e3Strata shares.
    jvmArgs("-XX:-OmitStackTraceInFastThrow")
}
// RECORD -47: e3Strata runs on the oracle's JDK, Temurin 21.0.13+9 amd64 (CI's, RECORD -46), never on whatever JDK runs
// Gradle: identity-hash order, which E3 tests, is the running JVM's. tools/fetch-temurin.sh fetches it pinned and prints
// its home; pass that as -Pbrouter.e3.jdk=<home>. Every regime's JVM is started from the test JVM's java.home
// (E3Launcher), so it is this JDK too. E3Strata.jdk checks vendor, version and arch inside the run and prints them.
val e3Jdk = providers.gradleProperty("brouter.e3.jdk")
tasks.register<Test>("e3Strata") {
    description = "E3's six-regime oracle runs over the built strata (Phase 1 report, E3). Not part of check."
    group = "verification"
    oracleJvm()
    if (e3Jdk.isPresent) executable = File(e3Jdk.get(), "bin/java").absolutePath
    doFirst {
        if (!e3Jdk.isPresent) {
            throw GradleException("e3Strata runs on the oracle's JDK only (RECORD -47): run tools/fetch-temurin.sh and pass -Pbrouter.e3.jdk=<home>")
        }
    }
    dependsOn(fetchJacoco)
    testClassesDirs = jvmTestTask.get().testClassesDirs
    classpath = jvmTestTask.get().classpath
    systemProperty("brouter.jacoco.agent", jacocoDir.get().file("jacocoagent-0.8.16-runtime.jar").asFile.absolutePath)
    systemProperty("brouter.e3.work", layout.buildDirectory.dir("e3").get().asFile.absolutePath)
    filter { includeTestsMatching(e3StrataPackage) }
}

// RECORD -355, -356 (the tests stay on iOS 26.2): the simulator tests run on the device named by IOS_TEST_SIMULATOR, which CI
// sets to the runner image's iPhone 17 Pro on iOS 26.2 (tools/ios-sim-check.sh). Without it the Kotlin Gradle plugin takes the
// first device of the first iOS runtime listed: iPhone 17 Pro on iOS 26.2 on the macos-26 image, a device on iOS 18.5 on
// macos-15. Unset (a local build), the plugin's own choice stands.
tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest>().configureEach {
    providers.environmentVariable("IOS_TEST_SIMULATOR").orNull?.let { device.set(it) }
}
