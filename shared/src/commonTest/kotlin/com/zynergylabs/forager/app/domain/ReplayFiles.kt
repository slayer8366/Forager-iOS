package com.zynergylabs.forager.app.domain

/** The whole of a text file on the host, as UTF-8 (the replayed walk's fixture; the simulator reads the host's files). */
expect fun readTextFile(path: String): String
