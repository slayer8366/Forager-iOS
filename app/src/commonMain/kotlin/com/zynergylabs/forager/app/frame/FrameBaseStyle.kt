package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.A2_LOCAL_STYLE_JSON
import org.maplibre.compose.style.BaseStyle

/** TEST-FIRST STUB: A2-2's local style whatever [fromServer] says. */
internal fun frameBaseStyle(fromServer: Boolean): BaseStyle = BaseStyle.Json(A2_LOCAL_STYLE_JSON)
