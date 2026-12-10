# Two frame UI test failures read from their runs (2026-12-08)

## 1. "Dismiss did not dismiss" (app 48192803485 app-ui, app-step2-screen 06f3d1c; app 48227368824 app-ui attempt 1, app-night-mode e41ecf9)

**Observed.** Both taps went to (366, 740) for 0.05 s (the Synthesized Event attachments). The step-2 run's own screenshot puts
the ✕ there: the bar 12 pt above the tab bar (top 776 on the 402 by 874 window), the ✕ its right-hand 48 pt square, so the
touch was at the ✕'s centre, on the bar's own box, not on a slot's layer, the panel's outside box (the panel was closed) or the
sheet host (no sheet). The taps came 20 s (step 2) and 14 s (night mode) after launch, not in the first seconds. After each,
the test found `frame.message` present at every check for 5 s (8 checks, then 17).

**Read.** Nothing in either branch posts a message in this launch but the test mode's one sticky message
(`FrameTestMode.kt:50`, once per process, `MapFrameLaunch.kt:64`); `FrameMessages.dismiss` ends the current message and shows
the next waiting one (`FrameMessages.kt:79` to `:93`), and none waits, so a dismiss that ran cannot leave a bar by re-posting.

**Not told apart.** Either the touch never reached the ✕'s handler (the bar still drawn), or it did and the accessibility tree
kept the bar's element after Compose removed it. The test reads presence through the accessibility tree only, the run kept
no screenshot after the tap, and the recording was not decoded here. **Evidence added (9624ede):** the probe reports
`message` (the queue's current text, or none) and `dismissTaps` (counted in the ✕'s click handler); a missed dismiss keeps a
screenshot and prints the probe. dismissTaps 0: the touch was lost before the handler (a product question). 1 with
message=none: the queue is empty, the tree is stale. 1 with the message still current: dismiss did not end it.

## 2. The white 84 by 84 sample (48192803485, testTheDotFollowsAnInjectedLocation, line 51)

**Observed.** The test failed 2.4 s after the probe first existed (t 9.75 s to 12.10 s): the bare-map sample 120 pt left of
the centre was near-white in all 7056 pixels, right after "dot drawn" passed. The test style's map is one blue layer; the
window behind the map is white in light appearance and the app's launch screen is the system's blank one (`UILaunchScreen`).
A wholly white sample at that moment means the map had not drawn its first frame there yet (or the launch screen still
covered the window; the two look the same in a screenshot and the recording was not decoded). Either way the ring check
("more than 20 near-white pixels around the dot") passes on a white screen: it can pass vacuously, and did here.

**Fixed (9624ede, test only).** The ring and the bare map are read from the same screenshot, and the dot counts as drawn
only when the bare map has no near-white and the ring has more than 20, for up to 10 s; a miss keeps a screenshot and prints
both counts and the probe. No planted control: a white first frame cannot be produced on purpose without a Mac run; the
new condition is false on the failing run's numbers (bare 7056).
