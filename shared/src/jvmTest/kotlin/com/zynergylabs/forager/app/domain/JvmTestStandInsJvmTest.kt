package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The common stand-ins against the JVM classes they stand in for (JvmTestStandIns.kt), bit for bit. */
class JvmTestStandInsJvmTest {
    @Test
    fun jdkRandomGivesJavaUtilRandomsDoublesAndGaussians() {
        for (seed in listOf(0L, 1L, 7L, 42L, -1L, 123_456_789_012L)) {
            val jdk = java.util.Random(seed)
            val port = JdkRandom(seed)
            repeat(5_000) { i ->
                if (i % 3 == 0) {
                    assertEquals(jdk.nextDouble().toRawBits(), port.nextDouble().toRawBits(), "nextDouble, seed $seed, draw $i")
                } else {
                    assertEquals(jdk.nextGaussian().toRawBits(), port.nextGaussian().toRawBits(), "nextGaussian, seed $seed, draw $i")
                }
            }
        }
    }

    @Test
    fun jdkToRadiansIsMathToRadians() {
        for (d in listOf(0.0, 1.0, -1.0, 45.0, 89.95, 180.0, -122.0, 1e-9, 359.999)) {
            assertEquals(Math.toRadians(d).toRawBits(), jdkToRadians(d).toRawBits(), "toRadians($d)")
        }
    }
}
