package com.zynergylabs.forager.app.net

import com.zynergylabs.forager.app.frame.frameTestArgumentsAllowed

/** The debug seam (P6c): the simulator's path cannot be cut, so the UI tests launch with a fake signal they can flip. */
internal const val FAKE_SIGNAL_ARGUMENT = "fake-signal"

/** With [FAKE_SIGNAL_ARGUMENT]: the fake starts with no signal (a launch with no signal draws from the downloads at once). */
internal const val FAKE_SIGNAL_OFF_ARGUMENT = "fake-signal-off"

/**
 * The process's signal: [FakeNetworkSignal] when the launch asks for it in a debug binary ([testsAllowed], as the UI
 * tests' other arguments; a Release build ignores it), else the real watch, [IosNetworkSignal].
 */
internal fun networkSignalFor(arguments: List<String>, testsAllowed: Boolean = frameTestArgumentsAllowed()): NetworkSignal =
    // PLANT P5 (P6c): the fake ignored.
    if (false && testsAllowed && FAKE_SIGNAL_ARGUMENT in arguments) {
        FakeNetworkSignal(validated = FAKE_SIGNAL_OFF_ARGUMENT !in arguments)
    } else {
        IosNetworkSignal()
    }
