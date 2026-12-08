package com.zynergylabs.forager.app.journal

import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.darwin.NSObjectProtocol

/**
 * Tells the Journal when the app leaves the screen for the background (the review's S6), so it writes its pending deletes:
 * Android writes its pending one when its screen is cleared (`TrackRecordingPendingDeletes.commitOnCleared`, from the
 * ViewModel's `onCleared`). Not on resigning active: a notification banner, Control Centre or a call resigns the app while
 * it stays on screen, with Undo still in reach. A backgrounded app may be ended without notice, so this is the last
 * moment the write is sure to be asked for. The block runs on the thread that posts, which for UIKit's is the main one.
 */
class JournalLeaveWatch private constructor(private val token: NSObjectProtocol) {
    fun stop() = NSNotificationCenter.defaultCenter.removeObserver(token)

    companion object {
        fun start(onLeave: () -> Unit): JournalLeaveWatch = JournalLeaveWatch(
            NSNotificationCenter.defaultCenter.addObserverForName(UIApplicationDidEnterBackgroundNotification, null, null) { _ -> onLeave() },
        )
    }
}
