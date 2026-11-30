package com.zynergylabs.forager.app

import org.maplibre.nativeffi.Maplibre

/**
 * A2-1 (RECORD -225; docs/audits/2026-11-19-app-phase-a2/a2-1.md): one call into MapLibre Native's C library, so the
 * library reaches the app's link and not only the framework. The framework is static, so nothing of the engine lands in
 * the app unless something calls it. `Maplibre.cVersion()` calls the C function `mln_c_version`, which returns the C ABI
 * version and pulls in no other part of the engine. Nothing is drawn and nothing touches the network.
 */
fun mapEngineLinkLine(): String = "A2-1: MapLibre Native C ABI version ${Maplibre.cVersion()}"
