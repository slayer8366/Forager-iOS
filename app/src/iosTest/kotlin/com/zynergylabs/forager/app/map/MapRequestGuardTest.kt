package com.zynergylabs.forager.app.map

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * P6b, the planner's guard (2026-12-20): under test, no map request may reach a real outside host. A request is allowed only
 * under the tile base or a UI test's loopback bases; any other is refused, redirected to the tile base, and its host counted
 * (distinct hosts), with a line that names no URL. Bases here are made up from parts, as the app reads its own at run time.
 */
class MapRequestGuardTest {
    private val s = "https" + "://"
    private val h = "http" + "://"
    private val base = s + "tiles.example"
    private val loop = h + "loop.example:5000"

    @Test
    fun aRequestUnderAnAllowedBaseIsAllowed() {
        assertFalse(mapRequestRefused("$base/style/trail-v4.json", listOf(base, loop)))
        assertFalse(mapRequestRefused("$loop/topo/1/2/3.png", listOf(base, loop)))
        assertFalse(mapRequestRefused(base, listOf(base)))
        assertFalse(mapRequestRefused("$base?x=1", listOf(base)))
    }

    @Test
    fun anyOtherHostIsRefusedEvenWhenItsNameStartsLikeABase() {
        assertTrue(mapRequestRefused(s + "a.tile.other.example/1/2/3.png", listOf(base, loop)))
        assertTrue(mapRequestRefused(s + "tiles.examplex.org/a", listOf(base)))
        assertTrue(mapRequestRefused(base + ".evil.example/a", listOf(base)))
        assertTrue(mapRequestRefused(h + "localhost:5000/topo/1/2/3.png", listOf(base, loop)))
        assertTrue(mapRequestRefused("$base/a", emptyList()))
    }

    @Test
    fun theHostIsTheSchemeAndAuthority() {
        assertEquals(s + "a.tile.other.example", requestHost(s + "a.tile.other.example/1/2/3.png"))
        assertEquals(h + "localhost:5000", requestHost(h + "localhost:5000/topo/1/2/3.png?x=1"))
    }

    /** The placeholder base (-390), never the owner's server: the refusal goes to a name that never resolves. */
    private val placeholder = s + "tiles.invalid"

    @Test
    fun theGuardCountsDistinctHostsAndRedirectsToThePlaceholder() {
        val guard = MapRequestGuard()
        val lines = mutableListOf<String>()
        guard.log = { lines += it }
        assertEquals("$placeholder/refused-outside-host", guard.refuse(s + "x.example/1.png"))
        guard.refuse(s + "x.example/2.png")
        guard.refuse(s + "y.example/1.png")
        assertEquals(2, guard.refusedHosts.value.size)
        assertEquals(List(3) { "MAP GUARD: refused an outside host" }, lines)
    }

    @Test
    fun theGeneratedPlaceholderIsThePlaceholderInEveryBuild() {
        assertEquals(placeholder, TILE_SERVER_PLACEHOLDER_BASE)
    }

    @Test
    fun theRefusalTargetIsThePlaceholderWhateverTheTileBaseIs() {
        // A build given the owner's address: the tile base is another host, and the refusal still never goes there.
        val ownersBase = s + "owners-server.example"
        val guard = MapRequestGuard()
        guard.log = {}
        val outside = s + "a.tile.other.example/1/2/3.png"
        assertEquals("$placeholder/refused-outside-host", guardedRewrite(outside, null, listOf(ownersBase, loop), guard))
        assertEquals("$placeholder/refused-outside-host", guardedRewrite("$ownersBase/x", outside, listOf(ownersBase, loop), guard))
        // Allowed: the rewrite (or none) is kept.
        assertEquals(null, guardedRewrite("$ownersBase/style.json", null, listOf(ownersBase, loop), guard))
        assertEquals("$loop/topo/1/2/3.png", guardedRewrite(outside, "$loop/topo/1/2/3.png", listOf(ownersBase, loop), guard))
        assertEquals(1, guard.refusedHosts.value.size)
    }
}
