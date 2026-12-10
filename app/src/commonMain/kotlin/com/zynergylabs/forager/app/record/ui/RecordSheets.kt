package com.zynergylabs.forager.app.record.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH
import com.zynergylabs.forager.app.record.RecordWords

/**
 * The Stop sheet (RECORD -305 answer 2, "Confirm from the bottom"; Forager -2288): Android's two actions, Stop first, in
 * the frame's sheet host. Stop is the destructive one and reads in red; Keep is plain.
 */
@Composable
fun StopSheetContent(colors: FrameColors, onStop: () -> Unit, onKeep: () -> Unit) {
    // Android's spoken title on the sheet's own content (`StopRecordingSheet.kt:78-90`; RECORD -2296, the owner: "Set Stop apart
    // + spoken title"): read as the sheet opens, never drawn; Stop in the error colour marks it as the destructive choice.
    Column(
        Modifier.fillMaxWidth().semantics { paneTitle = RecordWords.SHEET_PANE_TITLE }.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SheetButton(RecordWords.SHEET_STOP, signalRed(colors.dark), colors, STOP_SHEET_STOP_TAG, onStop)
        SheetButton(RecordWords.SHEET_KEEP, colors.onChrome, colors, STOP_SHEET_KEEP_TAG, onKeep)
    }
}

/**
 * "Exit navigation?" (RECORD -305 answer 3; Forager -2293: during the return only, never while "Arrived" is held), Android's
 * title, line and two actions, in the frame's sheet host ("Android's, iPhone rules").
 */
@Composable
fun ExitNavigationContent(colors: FrameColors, onExit: () -> Unit, onKeep: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(
            RecordWords.EXIT_TITLE,
            Modifier.testTag(EXIT_PROMPT_TITLE_TAG),
            style = TextStyle(color = colors.onChrome, fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
        )
        BasicText(RecordWords.EXIT_TEXT, style = TextStyle(color = colors.onChromeVariant, fontSize = 15.sp))
        SheetButton(RecordWords.EXIT_CONFIRM, colors.primary, colors, EXIT_PROMPT_CONFIRM_TAG, onExit)
        SheetButton(RecordWords.EXIT_KEEP, colors.onChrome, colors, EXIT_PROMPT_KEEP_TAG, onKeep)
    }
}

@Composable
private fun SheetButton(text: String, textColor: Color, colors: FrameColors, tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MIN_TOUCH + 4.dp)
            .background(colors.page, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, style = TextStyle(color = textColor, fontSize = 17.sp, fontWeight = FontWeight.Medium)) }
}

const val STOP_SHEET_STOP_TAG = "record.sheet.stop"
const val STOP_SHEET_KEEP_TAG = "record.sheet.keep"
const val EXIT_PROMPT_TITLE_TAG = "record.exit.title"
const val EXIT_PROMPT_CONFIRM_TAG = "record.exit.confirm"
const val EXIT_PROMPT_KEEP_TAG = "record.exit.keep"
