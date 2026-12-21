package com.zynergylabs.forager.app.map

import kotlin.test.Test
import kotlin.test.assertTrue

/** P6b's User-Agent diagnosis: how its fields read for each of the cases the planner's run is to separate. */
class MapAgentDiagTest {
    @Test
    fun itCountsNamesOnlyAndReadsTheHooksFateFromTheLog() {
        MapAgentDiag.enabled = true
        MapAgentDiag.onLog("Created the MapLibre runtime on main", null)
        assertTrue("agentHook=accepted (runtime created, no decline logged)" in MapAgentDiag.text.value, MapAgentDiag.text.value)
        MapAgentDiag.onRewrite()
        MapAgentDiag.onHeaders(listOf("User-Agent"))
        val t = MapAgentDiag.text.value
        assertTrue("agentCalls=1;agentLast=User-Agent" in t, t)
        assertTrue("rewriteCalls=1" in t, t)
        assertTrue("Forager/" !in t, "a header value reached the probe: $t")
        MapAgentDiag.onLog("This platform declined the header transform; request interceptor headers are ignored", "unsupported")
        val d = MapAgentDiag.text.value
        assertTrue("agentHook=declined: This platform declined the header transform, request interceptor headers are ignored: unsupported" in d, d)
        assertTrue("agentLog=This platform declined" in d, d)
        MapAgentDiag.enabled = false
    }
}
