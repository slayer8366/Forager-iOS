package com.zynergylabs.forager.app.domain

import kotlin.math.ln

// No StrictMath on Kotlin/Native: Apple's libm log, which may differ from StrictMath.log in the last place.
actual fun strictLog(x: Double): Double = ln(x)
