package com.zynergylabs.forager.app.location

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.CoreLocation.CLLocationManager
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.WeakReference
import kotlin.native.runtime.GC
import kotlin.native.runtime.NativeRuntimeApi

/** The launch argument that starts [LocationCancelRun] (`simctl launch ... <bundle id> g-cancel`). */
const val G_CANCEL_ARGUMENT = "g-cancel"

/** How many fixes the cancelled collection takes before it is cancelled. */
const val G_CANCEL_AFTER_FIXES = 10

/**
 * The review's S2 on the simulator (`docs/audits/2026-12-03-location-adapter-ios-review.md`; RECORD -284): one collection
 * of [CoreLocationWrapper] over a **real** `CLLocationManager`, cancelled mid-route after [G_CANCEL_AFTER_FIXES] fixes, then
 * watched for its manager's release. Lines: `G: cancel manager <the manager's description, with its address>` (app.yml
 * matches it to Core Location's own "invoking #delegate" log lines), the usual `G: fix` lines, `G: cancelling at <ms> after
 * <n> fixes`, and every 2 s after it `G: manager released <true|false> at <ms>` (after `GC.collect()`), until released or
 * 30 s. Nothing here runs without the argument.
 */
@OptIn(ExperimentalNativeApi::class, NativeRuntimeApi::class)
object LocationCancelRun {
    fun start() {
        println("G: launched with $G_CANCEL_ARGUMENT")
        var ref: WeakReference<CLLocationManager>? = null
        var cancelledAt: Long? = null
        val factory = {
            CLLocationManager().also {
                ref = WeakReference(it)
                println("G: cancel manager $it")
            }
        }
        val collecting = MainScope()
        var n = 0
        collecting.launch {
            CoreLocationWrapper(factory, Dispatchers.Main).events.collect { event ->
                when (event) {
                    is CoreLocationEvent.Fix -> {
                        println(LocationRun.fixLine(++n, event.fix))
                        if (n == G_CANCEL_AFTER_FIXES) {
                            cancelledAt = nowMillis()
                            println("G: cancelling at $cancelledAt after $n fixes")
                            collecting.cancel()
                        }
                    }
                    is CoreLocationEvent.Denied -> println("G: denied ${event.authorization}")
                    is CoreLocationEvent.Failed -> println("G: failed ${event.domain} ${event.code} ${event.description}")
                }
            }
        }
        MainScope().launch {
            var checks = 0
            while (checks < 15) {
                delay(2_000)
                if (cancelledAt == null) continue
                checks++
                GC.collect()
                val released = ref?.value == null
                println("G: manager released $released at ${nowMillis()} (${stateNow()})")
                if (released) break
            }
        }
    }

    private fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

    private fun stateNow(): String = LocationRun.stateName(UIApplication.sharedApplication.applicationState)
}
