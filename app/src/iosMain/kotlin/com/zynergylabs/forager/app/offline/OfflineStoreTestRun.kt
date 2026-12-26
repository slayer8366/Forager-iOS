package com.zynergylabs.forager.app.offline

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.data.local.OfflineRegionDao
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.frame.nowEpochMillis
import com.zynergylabs.forager.app.map.IOException
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.offline.offlineStorage
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile
import platform.UIKit.UIScreen
import platform.UIKit.UIViewController

/*
 * P3's simulator harness (RECORD -390): the real adapter ([IosOfflineMapRepository] over MapLibre's store in Application
 * Support) against the UI tests' loopback tile server, as P0 (RECORD -392) did. A debug binary only, with the argument
 * `offline-store-test`; nothing in the product path calls it. The servers' bases come only from the environment
 * (OFFLINE_TEST_BASE, a listening loopback server; OFFLINE_TEST_DEAD_BASE, a loopback port nothing listens on), set by
 * app.yml's step through the UI test; no file names them. Lines carry ids, counts and states, never a URL.
 */

const val OFFLINE_STORE_TEST_ARGUMENT = "offline-store-test"
const val OFFLINE_STORE_TEST_PHASE_PREFIX = "offline-store-phase="
const val OFFLINE_STORE_TEST_TAG = "offline.store"
private const val TEST_FOLDER = "OfflineStoreTest"

/** C's bound: its 5 s pause limit plus time for MapLibre to report the unreachable style. */
private const val C_BOUND_MS = 60_000L

/** The test's areas, all at the synthetic point 0,0 (RECORD -331). */
private val AREA_A = Region(0.0, 0.0, 1)
private val AREA_B = Region(0.0, 0.0, 2)
private val AREA_C = Region(0.0, 0.0, 1)
private val AREA_D = Region(0.0, 0.0, 4)

/** Counts the store's pause and resume calls, for the leave-and-come-back phase. */
private class CountingStore(private val inner: PackStore) : PackStore by inner {
    var pauses = 0
    var resumes = 0

    override fun pause(pack: StoredPack) {
        pauses++
        inner.pause(pack)
    }

    override fun resume(pack: StoredPack) {
        resumes++
        inner.resume(pack)
    }
}

private class Run(val phase: String) {
    /** When the harness was made, at launch: the away lines' times count from it (t=<ms since launch>). */
    val startMs: Long = nowEpochMillis()

    fun sinceLaunchMs(): Long = nowEpochMillis() - startMs

    val base: String? = env("OFFLINE_TEST_BASE")
    val deadBase: String? = env("OFFLINE_TEST_DEAD_BASE")
    val lines = mutableListOf<String>()
    val text = MutableStateFlow("running")

    /** A last segment replaced on each change, not kept: D's progress now, for the test to wait on (never printed to the log). */
    private var live: String? = null

    fun say(line: String) {
        lines += line
        println("OFFLINE-STORE $line")
        text.value = (lines + listOfNotNull(live)).joinToString(";")
    }

    fun live(line: String) {
        live = line
        text.value = (lines + line).joinToString(";")
    }
}

/** The harness's view controller when its argument is present in a debug binary, else null. */
@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun offlineStoreTestViewController(arguments: List<String>): UIViewController? {
    if (OFFLINE_STORE_TEST_ARGUMENT !in arguments || !kotlin.native.Platform.isDebugBinary) return null
    configureMapStore()
    val phase = arguments.firstOrNull { it.startsWith(OFFLINE_STORE_TEST_PHASE_PREFIX) }?.removePrefix(OFFLINE_STORE_TEST_PHASE_PREFIX) ?: "none"
    val run = Run(phase)
    run.say("launched phase=$phase base=${if (run.base == null) "absent" else "present"} dead=${if (run.deadBase == null) "absent" else "present"}")
    return ComposeUIViewController { Screen(run) }
}

@Composable
private fun Screen(run: Run) {
    var text by remember { mutableStateOf("running") }
    LaunchedEffect(Unit) { run.text.collect { text = it } }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.size(1.dp).semantics { contentDescription = text }.testTag(OFFLINE_STORE_TEST_TAG))
        com.zynergylabs.forager.app.map.MapGuardProbe()
        BasicText(text.takeLast(300))
    }
    LaunchedEffect(Unit) {
        try {
            val db = ForagerRepositories.open(testFolder() + "/forager-test.db")
            val dao = db.database.offlineRegionDao()
            when (run.phase) {
                "download" -> download(run, dao)
                "away" -> away(run, dao)
                "relaunch" -> relaunch(run, dao)
                else -> run.say("FAIL unknown phase")
            }
        } catch (e: Exception) {
            run.say("FAIL exception=${e::class.simpleName}")
        }
        run.say("done")
    }
}

private fun repository(
    run: Run,
    dao: OfflineRegionDao,
    base: String?,
    store: PackStore = realStore(),
    pauseLimitMs: Long = 300_000L,
    stylePath: String = "/direct/style.json",
) =
    IosOfflineMapRepository(
        store = store,
        dao = dao,
        styleUrl = { (base ?: "") + stylePath },
        foreground = IosForeground.inFront,
        nowMs = ::nowEpochMillis,
        warn = { run.say("warn ${it.take(120)}") },
        pauseLimitMs = pauseLimitMs,
    )

private fun realStore(): PackStore =
    MapLibrePackStore({ DefaultMapRuntime.instance.offlineStorage }, UIScreen.mainScreen.scale.toFloat(), MainScope())

/** Phase 1, server up: A completes; B is listed again and again while it downloads and survives; C, on a dead port, fails. */
private suspend fun download(run: Run, dao: OfflineRegionDao) {
    if (run.base == null || run.deadBase == null) return run.say("FAIL no base in the environment")
    val repo = repository(run, dao, run.base)
    val a = repo.download("Area A", AREA_A) { _, _ -> }
    val aId = a.getOrNull()?.id
    run.say("download A ${if (a.isSuccess) "ok" else "failed ${a.exceptionOrNull()?.let { it::class.simpleName }}"} id=${aId ?: -1} tiles=${a.getOrNull()?.tileCount ?: -1} bytes=${a.getOrNull()?.sizeBytes ?: -1} row=${aId?.let { dao.getById(it) != null } ?: false}")
    var listsDuring = 0
    var bInFlightSeen = false
    val b = coroutineScope {
        val job = async { withTimeoutOrNull(180_000L) { repo.download("Area B", AREA_B) { _, _ -> } } ?: Result.failure(IOException("B did not finish in 180 s")) }
        while (!job.isCompleted) {
            if (repo.inFlightIds().isNotEmpty()) bInFlightSeen = true
            repo.listRegions()
            listsDuring++
            delay(150)
        }
        job.await()
    }
    val bId = b.getOrNull()?.id
    run.say("in-flight lists.during=$listsDuring inflight.seen=$bInFlightSeen download B ${if (b.isSuccess) "ok" else "failed"} id=${bId ?: -1}")
    // C: its style on a port nothing listens on; with a 5 s pause limit, the download fails and its half-done area goes.
    val dead = repository(run, dao, run.deadBase, pauseLimitMs = 5_000L)
    val before = realStore().packs().map { it.id }.toSet()
    // Bounded well below the UI test's 600 s (the planner): with no error from MapLibre for an unreachable style the download
    // would wait for ever, as Android's does; here that is a failure of its own, said in words, never a retry.
    val c = withTimeoutOrNull(C_BOUND_MS) { dead.download("Area C", AREA_C) { _, _ -> } }
    if (c == null) {
        run.say("FAIL half-done C: no error reported for an unreachable style in ${C_BOUND_MS / 1000} s")
        return
    }
    val after = realStore().packs().map { it.id }.toSet()
    run.say(
        "half-done C ${if (c.isFailure) "failed" else "ok"} ioexception=${c.exceptionOrNull() is IOException} " +
            "cause=${c.exceptionOrNull()?.message?.contains("without progress") == true} packs.before=${before.size} " +
            "packs.after=${after.size} new.left=${(after - before).size} rows=${dao.getAll().size}",
    )
    idsLine(run, dao, "after-download")
    writeIds(listOfNotNull(aId, bId))
}

/**
 * Phase 2, server up and slow: D downloads; the test sends the app away and back; the store must be paused and resumed.
 * Each line carries t=<ms since launch>. While D downloads, the app's leaving and coming back are written with D's progress at
 * that moment ("left D done=… total=…", "back D …"), so the test can tell whether D was still downloading when the app left
 * (app 50634389809: Home 0.14 s after "D started", D already finished). Once D has finished nothing more is watched: no "left"
 * line after "D finished".
 */
private suspend fun away(run: Run, dao: OfflineRegionDao) {
    if (run.base == null) return run.say("FAIL no base in the environment")
    val store = CountingStore(realStore())
    // D alone against the server's slow route (/slow/style.json: every tile held 1.5 s, the pass's other tests unslowed), so
    // D lasts well past the moment Home lands (app 50831495785: the app left with 7 of 94 to go).
    val repo = repository(run, dao, run.base, store = store, stylePath = "/slow/style.json")
    var reported = false
    var done = 0
    var total = 0
    // Every progress D reports while the app is away, for "back D" (earlier runs read "left D done=84" then "back D done=50").
    var away = false
    var awayReports = 0
    var awayMin = Int.MAX_VALUE
    var awayMax = Int.MIN_VALUE
    var awayFirstMs = -1L
    var awayLastMs = -1L
    var awayFirstDone = -1
    var awayLastDone = -1
    var firstAfterBack: String? = null
    var loggedTotal = -1
    val d = coroutineScope {
        val watch = launch {
            var front = IosForeground.inFront.value
            IosForeground.inFront.collect { now ->
                if (!now && front) {
                    away = true
                    run.say("left D done=$done total=$total t=${run.sinceLaunchMs()}")
                }
                if (now && !front) {
                    away = false
                    val span = if (awayReports == 0) "none" else "min=$awayMin away.max=$awayMax away.first=$awayFirstMs away.last=$awayLastMs away.firstDone=$awayFirstDone away.lastDone=$awayLastDone"
                    run.say("back D done=$done total=$total t=${run.sinceLaunchMs()} away.reports=$awayReports away.$span")
                    firstAfterBack = ""
                }
                front = now
            }
        }
        val result = repo.download("Area D", AREA_D) { n, of ->
            done = n
            total = of
            val at = run.sinceLaunchMs()
            if (away) {
                awayReports++
                awayMin = minOf(awayMin, n)
                awayMax = maxOf(awayMax, n)
                if (awayFirstMs < 0) {
                    awayFirstMs = at
                    awayFirstDone = n
                }
                awayLastMs = at
                awayLastDone = n
            } else if (firstAfterBack == "") {
                firstAfterBack = "D after back done=$n total=$of t=$at"
                run.say(firstAfterBack!!)
            }
            if (n > 0 && !reported) {
                reported = true
                run.say("D started done=$n total=$of t=$at")
            }
            // Each change of D's total, logged: MapLibre's total grows as it lays the area out (app 50926523503: the test waited
            // 11 s for a total of 50), and starts again on a resume ("D after back done=0 total=1").
            if (of != loggedTotal) {
                loggedTotal = of
                run.say("D total=$of done=$n t=$at${if (away) " away" else ""}")
            }
            run.live("D now done=$n total=$of t=$at")
        }
        run.say("D finished done=$done total=$total t=${run.sinceLaunchMs()}")
        watch.cancel()
        result
    }
    run.say("away D ${if (d.isSuccess) "ok" else "failed"} id=${d.getOrNull()?.id ?: -1} pauses=${store.pauses} resumes=${store.resumes} t=${run.sinceLaunchMs()}")
    writeIds(readIds() + listOfNotNull(d.getOrNull()?.id))
}

/** Phase 3, server stopped, relaunched: the areas and their ids as before; one deleted, pack then row. */
private suspend fun relaunch(run: Run, dao: OfflineRegionDao) {
    val repo = repository(run, dao, run.base)
    val saved = readIds().sorted()
    val listed = repo.listRegions().getOrElse { run.say("FAIL list ${it::class.simpleName}"); emptyList() }
    run.say("relaunch listed=${listed.size} ids.listed=${listed.map { it.id }.sorted().joinToString(",")} ids.saved=${saved.joinToString(",")} same=${listed.map { it.id }.sorted() == saved}")
    idsLine(run, dao, "after-relaunch")
    val first = saved.firstOrNull() ?: return run.say("FAIL no saved id")
    val bytesBefore = bytes(mapStorePath())
    val deleted = repo.deleteRegion(first)
    val packsAfter = realStore().packs().map { it.id }
    run.say(
        "delete id=$first ${if (deleted.isSuccess) "ok" else "failed"} pack.gone=${first !in packsAfter} row.gone=${dao.getById(first) == null} " +
            "listed.after=${repo.listRegions().getOrNull()?.size ?: -1} store.bytes.before=$bytesBefore after=${bytes(mapStorePath())}",
    )
}

/** Every area's id as the store's packs give it (read by [regionIdOf], its hash checked) against the rows'. */
private suspend fun idsLine(run: Run, dao: OfflineRegionDao, label: String) {
    val packIds = realStore().packs().map { it.id }.sorted()
    val rowIds = dao.getAll().map { it.id }.sorted()
    run.say("ids $label packs=${packIds.joinToString(",")} rows=${rowIds.joinToString(",")} same=${packIds == rowIds}")
}

private fun env(name: String): String? = (NSProcessInfo.processInfo.environment[name] as? String)?.takeIf { it.isNotBlank() }

@OptIn(ExperimentalForeignApi::class)
private fun testFolder(): String {
    val folder = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String) + "/" + TEST_FOLDER
    NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
    return folder
}

@OptIn(ExperimentalForeignApi::class)
private fun writeIds(ids: List<Long>) {
    @Suppress("CAST_NEVER_SUCCEEDS")
    (ids.joinToString(",") as NSString).writeToFile(testFolder() + "/ids.txt", atomically = true, encoding = NSUTF8StringEncoding, error = null)
}

@OptIn(ExperimentalForeignApi::class)
private fun readIds(): List<Long> =
    NSString.stringWithContentsOfFile(testFolder() + "/ids.txt", NSUTF8StringEncoding, null)
        ?.split(",")?.mapNotNull { it.trim().toLongOrNull() }.orEmpty()

@OptIn(ExperimentalForeignApi::class)
private fun bytes(path: String): Long =
    (NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null)?.get(NSFileSize) as? NSNumber)?.longLongValue ?: -1
