package com.zynergylabs.forager.app.domain

import java.io.File

actual fun readTextFile(path: String): String = File(path).readText(Charsets.UTF_8)
