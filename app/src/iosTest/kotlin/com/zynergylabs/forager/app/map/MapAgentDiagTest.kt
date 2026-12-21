package com.zynergylabs.forager.app.map

import kotlin.test.Test
import kotlin.test.assertEquals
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
        // The owner's "Set it under the library": whether the network layer took our agent, as the Swift piece reports it.
        MapAgentDiag.agentManager = "set"
        assertTrue("agentManager=set" in MapAgentDiag.text.value, MapAgentDiag.text.value)
        MapAgentDiag.agentManager = "absent: no MLNNativeNetworkManager class"
        assertTrue("agentManager=absent: no MLNNativeNetworkManager class" in MapAgentDiag.text.value, MapAgentDiag.text.value)
        // The probe header, test launches only: the hook's own, alone.
        assertEquals(mapOf("X-Forager-Probe" to "hook"), MapAgentDiag.probeHeaders(emptyMap()))
        MapAgentDiag.enabled = false
        assertEquals(emptyMap(), MapAgentDiag.probeHeaders(emptyMap()))
    }
}
