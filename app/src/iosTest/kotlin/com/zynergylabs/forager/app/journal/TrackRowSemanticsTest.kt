package com.zynergylabs.forager.app.journal

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.frame.FrameMessages
import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import com.zynergylabs.forager.app.frame.frameColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The review's S13: what VoiceOver gets from a track's row: one element reading its title and its second line, with the
 * long-press menu's actions as custom actions ("Share", "Rename", "Delete"; no Delete on a track still recording), and the
 * Delete action doing what the swipe does. On the simulator, by semantics: it is what VoiceOver reads and sends.
 */
@OptIn(ExperimentalTestApi::class)
class TrackRowSemanticsTest {
    private object Texts : JournalTexts {
        override fun dateTime(epochMillis: Long) = "DATE($epochMillis)"
        override val unit = DistanceUnit.KILOMETERS
        override val decimalSeparator = '.'
    }

    private fun state(messages: FrameMessages, tracks: List<Track>) = JournalState(
        source = JournalTrackSource { Result.success(tracks) },
        actions = JournalActions(
            delete = TrackDelete { Result.success(Unit) },
            rename = TrackRename { _, _ -> Result.success(Unit) },
            gpx = GpxFileWriter { GpxFile.NotWritten(IllegalStateException("test")) },
        ),
        messages = messages,
        share = object : FrameShare {
            override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = onFinished(FrameShareResult.CANCELLED)
        },
        remover = SharedFileRemover { },
        prompt = RenamePrompt { _, _, _, _ -> },
        texts = Texts,
        scope = CoroutineScope(Dispatchers.Unconfined),
        log = {},
    )

    @Test
    fun aRowReadsItsTitleAndLineAndOffersTheMenusActions() = runComposeUiTest {
        val messages = FrameMessages()
        val done = Track("done", "Ridge loop", 0L, 130L * 60_000L, emptyList())
        val recording = Track("rec", null, 5L, null, emptyList())
        val state = state(messages, listOf(done, recording))
        setContent {
            val colors = frameColors()
            Column {
                listOf(done, recording).forEach { t -> TrackRowView(t, state, colors, false, {}, {}, {}) }
            }
        }
        state.load()
        waitForIdle()
        val row = onNodeWithTag(trackRowTag("done")).fetchSemanticsNode().config
        val text = row.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" | ") { it.text }
        assertTrue("Ridge loop" in text && "0 m · Under 1 min" in text, "the row reads '$text'")
        assertEquals(listOf("Share", "Rename", "Delete"), row.getOrNull(SemanticsActions.CustomActions).orEmpty().map { it.label })
        val rec = onNodeWithTag(trackRowTag("rec")).fetchSemanticsNode().config
        assertEquals(listOf("Share", "Rename"), rec.getOrNull(SemanticsActions.CustomActions).orEmpty().map { it.label }, "Delete offered while recording")
        row.getOrNull(SemanticsActions.CustomActions).orEmpty().first { it.label == "Delete" }.action()
        waitForIdle()
        assertEquals("Track deleted", messages.current?.message?.text)
        println("ROW text='$text' actions=Share,Rename,Delete; recording row Share,Rename")
    }
}
