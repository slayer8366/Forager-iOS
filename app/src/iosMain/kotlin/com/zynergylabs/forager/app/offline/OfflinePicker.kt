package com.zynergylabs.forager.app.offline

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.budgetTilesUsed
import com.zynergylabs.forager.app.domain.estimateServedOfflineTileCount
import com.zynergylabs.forager.app.domain.model.DistanceUnit
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.defaultOfflineMapRadiusKm
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH
import com.zynergylabs.forager.app.frame.frameBaseStyle
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.journal.DELETE_RED
import com.zynergylabs.forager.app.journal.DELETE_RED_ON_DARK
import com.zynergylabs.forager.app.journal.OfflineMapsSlots
import com.zynergylabs.forager.app.journal.bodyMedium
import com.zynergylabs.forager.app.journal.bodySmall
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.spatialk.geojson.Position

/*
 * P5 (RECORD -390; the planner's rulings 2026-12-19): the picker at the top of the Journal's Offline maps part, as
 * Android's panel (Forager pre-main `ui/availability/AvailabilityOfflineMapsUi.kt:129-389`): a map with a pin fixed at its
 * centre and "Pin at" under it, the name, the radius (iPhone's own slider in Forager's colours, whole kilometres 1 to 24),
 * the tile estimate against the budget, Download Maps, the confirmation, and the status under it. The download is the
 * process's ([OfflineDownloads]), never the picker's.
 *
 * The map: the frame's server style ([frameBaseStyle] (true), P2's one BaseStyle.Uri); with the placeholder base it draws
 * nothing on the simulator, and under the UI tests a request interceptor fills it from the loopback server. Its drags are
 * its own: MapLibre Compose's map takes its pointer input before any parent sees it (Compose hands a gesture to the
 * innermost node first), so a pan on it moves the map, not the Journal's list around it; the UI test drags it and reads
 * "Pin at" move.
 */

/** The Journal's Offline maps slots: the picker, and the downloads' ends for the list to read again (the planner's seam). */
class IosOfflineMapsSlots(
    private val downloads: OfflineDownloads,
    private val position: () -> Pair<Double, Double>?,
    private val unit: () -> DistanceUnit,
    private val confirm: DownloadConfirm = IosDownloadConfirm,
) : OfflineMapsSlots {
    override val downloadsEnded: Flow<Unit> = downloads.ended

    @Composable
    override fun Picker(modifier: Modifier) = OfflinePicker(downloads, position, unit, confirm, modifier)
}

const val PICKER_TAG = "offline.picker"
const val PICKER_MAP_TAG = "offline.picker.map"
const val PICKER_PIN_AT_TAG = "offline.picker.pinat"
const val PICKER_NAME_TAG = "offline.picker.name"
const val PICKER_RADIUS_TAG = "offline.picker.radius"
const val PICKER_ESTIMATE_TAG = "offline.picker.estimate"
const val PICKER_DOWNLOAD_TAG = "offline.picker.download"
const val PICKER_STATUS_TAG = "offline.picker.status"

@Composable
internal fun OfflinePicker(
    downloads: OfflineDownloads,
    position: () -> Pair<Double, Double>?,
    unit: () -> DistanceUnit,
    confirm: DownloadConfirm,
    modifier: Modifier = Modifier,
) {
    val colors = frameColors()
    val shownUnit = remember { unit() }
    val status by downloads.status.collectAsState()
    val areas by downloads.areas.collectAsState()
    LaunchedEffect(Unit) { downloads.refresh() }
    // Where it opens (the owner's Q3, "Whole world (Recommended)"): the last area picked, else the phone's position, else
    // no camera at all, the whole world; no coordinate in the code.
    val opening = remember {
        downloads.lastPicked() ?: position()?.let { (lat, lng) -> Region(lat, lng, defaultOfflineMapRadiusKm(shownUnit)) }
    }
    var radiusKm by remember { mutableStateOf(OfflineMapRepository.clampRadiusKm(opening?.radiusKm ?: defaultOfflineMapRadiusKm(shownUnit))) }
    var radiusTouched by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val mapState = rememberMapState(baseStyle = frameBaseStyle(true))
    val pickerScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(status) { if (status == PickerStatus.Succeeded) name = "" }

    Column(modifier.fillMaxWidth().semantics { contentDescription = "Offline maps picker" }.testTag(PICKER_TAG)) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(4f / 3f).testTag(PICKER_MAP_TAG)) {
            val widthDp = maxWidth.value.toDouble()
            // The zoom follows the radius (Android's zoomForRadiusKm): at the opening area, and on every radius change.
            LaunchedEffect(radiusKm, widthDp) {
                val centre = mapState.cameraPosition.center
                if (opening != null || radiusTouched) {
                    val target = if (!radiusTouched && opening != null) Position(opening.lng, opening.lat) else centre
                    mapState.animateCamera(CameraUpdate(center = target, zoom = zoomForRadiusKm(radiusKm, target.latitude, widthDp)))
                }
            }
            MaplibreMap(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f), state = mapState, overlay = {})
            CentrePin(colors, Modifier.align(Alignment.Center))
        }
        val centre = mapState.cameraPosition.center
        val pinIsAPlace = centre.latitude in -90.0..90.0 && centre.longitude in -180.0..180.0
        val pinRegion = Region(centre.latitude.coerceIn(-90.0, 90.0), centre.longitude.coerceIn(-180.0, 180.0), radiusKm)
        val pinAt = pinAtText(centre.latitude, centre.longitude)
        BasicText(
            pinAt,
            Modifier.padding(horizontal = 16.dp, vertical = 6.dp).semantics { contentDescription = pinAt }.testTag(PICKER_PIN_AT_TAG),
            style = bodySmall(colors),
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NameField(name, colors) { name = it }
            BasicText(radiusLine(radiusKm, shownUnit), style = bodyMedium(colors))
            IosRadiusSlider(radiusKm, colors, Modifier.fillMaxWidth().height(36.dp)) {
                radiusTouched = true
                radiusKm = OfflineMapRepository.clampRadiusKm(it)
            }
            val estimate = estimateServedOfflineTileCount(pinRegion)
            val remaining = OfflineMapRepository.TILE_COUNT_LIMIT - areas.budgetTilesUsed()
            val estimateText = estimateLine(estimate, remaining)
            BasicText(
                estimateText,
                Modifier.semantics { contentDescription = estimateText }.testTag(PICKER_ESTIMATE_TAG),
                style = bodySmall(colors).let { if (estimate > remaining) it.copy(color = errorColour(colors)) else it },
            )
            val enabled = pinIsAPlace && status !is PickerStatus.Downloading
            DownloadButton(enabled, colors) {
                // PLANT 3: the download run in the picker's own scope, so it ends when the picker leaves the composition.
                confirm.ask(CONFIRM_TITLE, confirmBody(name, radiusKm, shownUnit, estimate)) { pickerScope.launch { downloads.run(name, pinRegion) } }
            }
            StatusUnder(status, downloads.statusLine(), colors)
        }
        BasicText(OFFLINE_US_CONTINENTAL_NOTE, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = bodySmall(colors))
    }
}

private fun errorColour(colors: FrameColors): Color = if (colors.dark) DELETE_RED_ON_DARK else DELETE_RED

/** The pin at the map's centre, in Forager's primary colour: a head over a point at the centre. */
@Composable
private fun CentrePin(colors: FrameColors, modifier: Modifier) {
    Canvas(modifier.size(28.dp, 40.dp).semantics { contentDescription = "Pin" }) {
        val w = size.width
        val h = size.height
        drawLine(colors.primary, Offset(w / 2, h * 0.45f), Offset(w / 2, h / 2), strokeWidth = 3f)
        drawCircle(Color.White, radius = w * 0.36f, center = Offset(w / 2, h * 0.22f))
        drawCircle(colors.primary, radius = w * 0.28f, center = Offset(w / 2, h * 0.22f))
        drawLine(colors.primary, Offset(w / 2, h * 0.4f), Offset(w / 2, h * 0.5f), strokeWidth = 4f)
    }
}

@Composable
private fun NameField(name: String, colors: FrameColors, onChange: (String) -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = MIN_TOUCH).border(1.dp, colors.hairline, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        if (name.isEmpty()) BasicText(NAME_LABEL, style = bodyMedium(colors).copy(color = colors.onChromeVariant))
        BasicTextField(
            value = name,
            onValueChange = onChange,
            singleLine = true,
            textStyle = bodyMedium(colors),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = NAME_LABEL }.testTag(PICKER_NAME_TAG),
        )
    }
}

@Composable
private fun DownloadButton(enabled: Boolean, colors: FrameColors, onClick: () -> Unit) {
    val fill = if (enabled) colors.primary else colors.primary.copy(alpha = 0.38f)
    val text = if (colors.dark) Color(0xFF10261A) else Color.White
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MIN_TOUCH)
            .clip(RoundedCornerShape(24.dp))
            .background(fill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = DOWNLOAD_MAPS
                if (!enabled) disabled()
            }
            .testTag(PICKER_DOWNLOAD_TAG),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(DOWNLOAD_MAPS, style = TextStyle(color = text, fontSize = 14.sp, fontWeight = FontWeight.Medium))
    }
}

/** Android's status under the controls: a bar and the percent (or Paused, or "Starting download…"), or the failure words. */
@Composable
private fun StatusUnder(status: PickerStatus, line: String?, colors: FrameColors) {
    if (line == null) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (status is PickerStatus.Downloading) {
            val fraction = if (status.total > 0) status.downloaded.toFloat() / status.total else 0f
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(colors.primary.copy(alpha = 0.2f))) {
                Box(Modifier.fillMaxWidth(fraction).height(4.dp).background(colors.primary))
            }
        }
        val style = bodySmall(colors).let { if (status is PickerStatus.Failed) it.copy(color = errorColour(colors)) else it }
        BasicText(line, Modifier.semantics { contentDescription = line }.testTag(PICKER_STATUS_TAG), style = style)
    }
}
