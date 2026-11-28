# Port map: `ui/availability` and `ui/log` (read-only), 2026-11-28

Slice `ui-availability-log` of the whole-repository port map dispatched in `BRIEF.md` (this directory, commit
`7074712`), under RECORD -216. The owner, verbatim: "Go ahead and begin port preparations for the entire Forager repo".
Reading that as read-only work is the planner's reading, stated in the brief.

**Source.** `/home/user/forager-export-f29db48`, the export of slayer8366/Forager `pre-main` at `f29db48`, read only.
Paths below are relative to `app/src/main/java/com/zynergylabs/forager/app/` unless they say otherwise. Nothing in
Forager was changed, built or run.

**How the table was made.** A script (`scan.py`, kept in this session's scratchpad, not committed) read every `.kt`
file under the two directories: its line count (`wc -l` semantics), its import lines, and a scan of its body with
comments removed for `@Composable`, `LocalContext.current`, `R.` resource uses, fully qualified `android.` and `java.`
names, and JVM-only calls that need no import (`String.format` and `"...".format`, `System.currentTimeMillis`,
`Math.`, `toSortedMap`, `@Volatile`, `Dispatchers.IO`). A second script (`gen.py`) assigned a class from those facts
and from a short list of overrides I made after reading files (the camera set, the four `IF` files, and notes). The
table rows were then written out by script, one per file.

**Evidence column.** `read` means I read the file's code (comments stripped) in full; `read (Android uses)`,
`read (java.time uses)`, `read (constructor, framework uses)` and `read (blocking uses)` mean I read the lines that carry the named use, not
the whole file; `read (header, callers)` means I read the file's opening documentation and grepped for the callers of
its entry symbols. `(imports only)` is the brief's mark: the class comes from the import lines plus the mechanical
body scan above, and I did not open the file. All 131 `(imports only)` rows are `UI`; the scan's `@Composable` count
or Compose imports put them there, and what it cannot see is an Android type reached through another app package
(see part 4).

**Class rules as applied.** `S0`: imports only Kotlin and kotlinx, and the body scan found nothing JVM-only. `S1`:
the blocking families are replaceable by name (`java.time`, `java.util.Locale`, `java.io`, `android.util.Log`, JVM
calls), or the file is a ViewModel on `androidx.lifecycle.ViewModel`, which has a multiplatform artifact under the
same package name (that artifact's iOS support is from memory, unverified here). `UI`: any `@Composable`, or Compose
types in a file with no composable; "CMP only" means every non-Kotlin import is a Compose foundation, ui, runtime,
animation, Material3 or material-icons package, or lifecycle-runtime-compose; "not in CMP" names what is not. A
`java.time` import in a UI file is listed there although it is a JVM rather than an Android piece. `NO`: the in-app
camera, by the owner's ruling "the camera out of the first release" (RECORD -153). No file was put in `IOS`: none in
this slice only wraps an Android API; the Android pieces sit inside composables or behind the four `IF` seams.

## 1. Every file

| Path | Lines | Class | Blocking imports (from the file's import lines) | Note | Evidence |
|---|---:|---|---|---|---|
| `ui/availability/AddActionTile.kt` | 193 | UI | none | CMP only | (imports only) |
| `ui/availability/ApproximatePositionHud.kt` | 115 | S0 | none |  | read |
| `ui/availability/AvailabilityCompactMapUi.kt` | 782 | UI | `androidx.activity.compose.BackHandler`, `java.time.LocalDate` | not in CMP: androidx.activity (BackHandler), java.time | (imports only) |
| `ui/availability/AvailabilityCompactScaffold.kt` | 1440 | UI | `androidx.activity.compose.BackHandler`, `java.time.LocalDate` | not in CMP: androidx.activity (BackHandler), java.time, android.net.Uri (full name in body); imports InAppCameraTarget, InAppCameraSlot, InAppCameraHost, CameraXInAppCamera (camera) | (imports only) |
| `ui/availability/AvailabilityLiveLocation.kt` | 180 | S0 | none |  | read |
| `ui/availability/AvailabilityLocateMe.kt` | 54 | S0 | none |  | read |
| `ui/availability/AvailabilityMapControlsUi.kt` | 573 | UI | none | CMP only | (imports only) |
| `ui/availability/AvailabilityMapDisplay.kt` | 268 | S1 | `java.time.LocalDate` | java.time | read (java.time uses) |
| `ui/availability/AvailabilityMapIconCluster.kt` | 660 | UI | `androidx.activity.compose.BackHandler`, `java.time.LocalDate` | not in CMP: androidx.activity (BackHandler), java.time; imported but never named in the code: BackHandler, LocalDate (found after part 1; see disclosures) | (imports only) |
| `ui/availability/AvailabilityMapOverlaysUi.kt` | 375 | UI | `java.time.Instant`, `java.time.LocalDate`, `java.time.ZoneOffset` | not in CMP: java.time | (imports only) |
| `ui/availability/AvailabilityNavigationUi.kt` | 466 | UI | none | CMP only | (imports only) |
| `ui/availability/AvailabilityOfflineDetail.kt` | 85 | S0 | none |  | read |
| `ui/availability/AvailabilityOfflineMaps.kt` | 317 | S0 | none |  | read |
| `ui/availability/AvailabilityOfflineMapsUi.kt` | 433 | UI | none | CMP only | (imports only) |
| `ui/availability/AvailabilityOfflineRegionDeletes.kt` | 140 | S0 | none |  | read |
| `ui/availability/AvailabilityOfflineRoutes.kt` | 116 | S0 | none |  | read |
| `ui/availability/AvailabilityPlannedTrips.kt` | 73 | S1 | `java.time.LocalDate` | java.time | read (java.time uses) |
| `ui/availability/AvailabilityPureFunctions.kt` | 303 | IF | `android.content.ActivityNotFoundException`, `android.content.Intent`, `android.net.Uri`, `android.content.Context`, `android.util.Log`, `android.widget.Toast`, `androidx.core.net.toUri` | pure labels and geometry shared; `launchDirections`, `launchINaturalistObservation` (Intent, Toast, PackageManager) behind an external-links interface; android Intent/Uri, android.content.Context, android.util.Log, android.widget.Toast, androidx.core, String.format / "...".format (JVM), java.lang.Math (JVM), java.util.Locale (full name in body) | read (Android uses) |
| `ui/availability/AvailabilityResultsUi.kt` | 290 | UI | `androidx.compose.ui.platform.LocalConfiguration`, `java.time.Month`, `java.time.format.TextStyle` | not in CMP: LocalConfiguration, java.time | read (Android uses) |
| `ui/availability/AvailabilityScreen.kt` | 763 | UI | `android.content.Intent`, `android.content.res.Configuration`, `android.widget.Toast`, `androidx.compose.ui.platform.LocalConfiguration`, `androidx.compose.ui.platform.LocalContext` | not in CMP: android Intent/Uri, android window/view/Activity, android.widget.Toast, LocalConfiguration, LocalContext; defaults construct photo.CameraCaptureFiles and sensor.AndroidCompassProvider/AndroidDeclinationProvider; uses the camera bundle files; imported but never named in the code: Intent (found after part 1; see disclosures) | read (Android uses) |
| `ui/availability/AvailabilityScreenBackHandlers.kt` | 167 | UI | `android.app.Activity`, `android.content.Context`, `android.widget.Toast`, `androidx.activity.compose.BackHandler` | not in CMP: android window/view/Activity, android.content.Context, android.widget.Toast, androidx.activity (BackHandler) | read (Android uses) |
| `ui/availability/AvailabilityScreenBackupAndImport.kt` | 35 | IF | none | callback bundle shared once its `android.net.Uri` parameter is a project-owned file handle; android.net.Uri (full name in body) | read |
| `ui/availability/AvailabilityScreenCamera.kt` | 38 | NO | none | camera, out of the first release (RECORD -153) | read |
| `ui/availability/AvailabilityScreenDeclarations.kt` | 47 | S0 | none |  | read |
| `ui/availability/AvailabilityScreenDrawerHost.kt` | 158 | UI | none | CMP only | (imports only) |
| `ui/availability/AvailabilityScreenEntryReportData.kt` | 45 | S0 | none |  | read |
| `ui/availability/AvailabilityScreenFindsLog.kt` | 65 | S1 | `java.time.LocalDate` | java.time | read (blocking uses) |
| `ui/availability/AvailabilityScreenFrameCall.kt` | 270 | UI | none | CMP only; uses AvailabilityScreenCamera (camera bundle) | (imports only) |
| `ui/availability/AvailabilityScreenInAppCamera.kt` | 63 | NO | none | camera, out of the first release (RECORD -153) | read (header, callers) |
| `ui/availability/AvailabilityScreenJournalEntries.kt` | 63 | S1 | `java.time.LocalDate` | java.time | read (blocking uses) |
| `ui/availability/AvailabilityScreenJournalReturn.kt` | 111 | UI | `android.util.Log` | no @Composable; Compose types only. not in CMP: android.util.Log | read (Android uses) |
| `ui/availability/AvailabilityScreenMapControls.kt` | 65 | S0 | none |  | read |
| `ui/availability/AvailabilityScreenMapInputs.kt` | 152 | S0 | none |  | read |
| `ui/availability/AvailabilityScreenNavigation.kt` | 71 | S0 | none |  | read |
| `ui/availability/AvailabilityScreenNotices.kt` | 109 | UI | `androidx.compose.ui.platform.LocalContext` | not in CMP: LocalContext | read (Android uses) |
| `ui/availability/AvailabilityScreenOfflineMaps.kt` | 27 | S0 | none |  | read |
| `ui/availability/AvailabilityScreenRecording.kt` | 73 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/AvailabilityScreenRecords.kt` | 68 | S0 | none |  | read |
| `ui/availability/AvailabilityScreenSearchInputs.kt` | 58 | S1 | `java.time.LocalDate` | java.time | read (blocking uses) |
| `ui/availability/AvailabilityScreenSettings.kt` | 44 | S0 | none |  | read |
| `ui/availability/AvailabilityScreenState.kt` | 58 | S0 | none |  | read |
| `ui/availability/AvailabilityScreenWaypointNavigation.kt` | 85 | S0 | none |  | read |
| `ui/availability/AvailabilitySearchRuns.kt` | 287 | S0 | none |  | read |
| `ui/availability/AvailabilitySearchStates.kt` | 100 | S0 | none |  | read |
| `ui/availability/AvailabilitySearchUi.kt` | 351 | UI | none | CMP only | (imports only) |
| `ui/availability/AvailabilitySeasonalUi.kt` | 366 | UI | none | CMP only | (imports only) |
| `ui/availability/AvailabilitySettingsPages.kt` | 216 | UI | `androidx.activity.compose.BackHandler` | not in CMP: androidx.activity (BackHandler) | (imports only) |
| `ui/availability/AvailabilitySettingsPrefs.kt` | 363 | S0 | none |  | read |
| `ui/availability/AvailabilitySettingsRows.kt` | 124 | UI | none | CMP only | (imports only) |
| `ui/availability/AvailabilitySettingsUi.kt` | 304 | UI | `androidx.activity.compose.BackHandler` | not in CMP: androidx.activity (BackHandler) | (imports only) |
| `ui/availability/AvailabilitySpeciesLookup.kt` | 107 | S0 | none |  | read |
| `ui/availability/AvailabilitySundownSettings.kt` | 31 | S0 | none |  | read |
| `ui/availability/AvailabilityTripWindowsUi.kt` | 132 | UI | none | CMP only | (imports only) |
| `ui/availability/AvailabilityTripsWaypointsUi.kt` | 343 | UI | `androidx.compose.ui.platform.LocalContext`, `java.time.LocalDate` | not in CMP: LocalContext, java.time, String.format / "...".format (JVM) | read (Android uses) |
| `ui/availability/AvailabilityUiState.kt` | 477 | S1 | `java.time.LocalDate` | java.time | read (java.time uses) |
| `ui/availability/AvailabilityViewModel.kt` | 795 | S1 | `androidx.lifecycle.ViewModel`, `androidx.lifecycle.viewModelScope`, `java.time.LocalDate` | androidx.lifecycle ViewModel, java.time | read (constructor, framework uses) |
| `ui/availability/AvailabilityViewModelDefaults.kt` | 72 | S0 | none |  | read |
| `ui/availability/AvailabilityViewModelNewSearch.kt` | 21 | S0 | none |  | read |
| `ui/availability/AvailabilityViewModelOfflineMaps.kt` | 174 | S1 | `androidx.lifecycle.viewModelScope` | androidx.lifecycle ViewModel | read (blocking uses) |
| `ui/availability/AvailabilityViewModelSearchRetry.kt` | 52 | S0 | none |  | read |
| `ui/availability/AvailabilityViewModelSettings.kt` | 57 | S0 | none |  | read |
| `ui/availability/AvailabilityViewModelWaypointNavigation.kt` | 60 | S0 | none |  | read |
| `ui/availability/AvailabilityWaypointLine.kt` | 68 | S0 | none |  | read |
| `ui/availability/AvailabilityWaypointNavigationStore.kt` | 60 | S0 | none |  | read |
| `ui/availability/AvailabilityWaypointRoute.kt` | 321 | S1 | `java.io.File` | java.io | read |
| `ui/availability/BackgroundRunPrompt.kt` | 43 | IF | `android.content.ActivityNotFoundException`, `android.content.Intent`, `android.net.Uri`, `android.provider.Settings`, `android.content.Context`, `android.util.Log` | `TappableNoticeVisuals` shared; `launchAppDetailsSettings` (Settings intent) behind an app-settings interface; android Intent/Uri, android.content.Context, android.util.Log | read |
| `ui/availability/CompactMapArrivedAt.kt` | 23 | S0 | none |  | read |
| `ui/availability/CompactMapBottomChrome.kt` | 322 | UI | none | CMP only | (imports only) |
| `ui/availability/CompactMapBubble.kt` | 120 | UI | `androidx.compose.ui.platform.LocalContext` | not in CMP: LocalContext | read (Android uses) |
| `ui/availability/CompactMapChips.kt` | 129 | UI | none | CMP only | (imports only) |
| `ui/availability/CompactMapCrowdedList.kt` | 137 | UI | `android.util.Log`, `androidx.activity.compose.BackHandler` | not in CMP: android.util.Log, androidx.activity (BackHandler) | read (Android uses) |
| `ui/availability/CompactMapDisplayRegion.kt` | 23 | S0 | none |  | read |
| `ui/availability/CompactMapFilteredSightings.kt` | 20 | S0 | none |  | read |
| `ui/availability/CompactMapIconCluster.kt` | 143 | UI | none | CMP only | (imports only) |
| `ui/availability/CompactMapLandscapeNavigationCard.kt` | 293 | UI | `android.util.Log` | not in CMP: android.util.Log | read (Android uses) |
| `ui/availability/CompactMapLayoutState.kt` | 110 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/CompactMapLocateFocus.kt` | 20 | S0 | none |  | read |
| `ui/availability/CompactMapMapSlot.kt` | 158 | UI | none | CMP only | (imports only) |
| `ui/availability/CompactMapPickers.kt` | 173 | UI | none | CMP only | (imports only) |
| `ui/availability/CompactMapPortraitNavigationCard.kt` | 143 | UI | none | CMP only | (imports only) |
| `ui/availability/CompactMapRoutePlotting.kt` | 459 | UI | `android.util.Log`, `androidx.activity.compose.BackHandler`, `androidx.compose.ui.platform.LocalContext`, `java.time.LocalDate` | not in CMP: android.util.Log, androidx.activity (BackHandler), LocalContext, java.time | read (Android uses) |
| `ui/availability/CompactMapRouteStops.kt` | 96 | S0 | none |  | read |
| `ui/availability/CompactMapTabInputs.kt` | 140 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/CompactMapTaxonFilterLabel.kt` | 19 | S0 | none |  | read |
| `ui/availability/CompactMapTopStrip.kt` | 204 | UI | none | CMP only | (imports only) |
| `ui/availability/CompactScaffoldLandscapePill.kt` | 68 | UI | none | CMP only | (imports only) |
| `ui/availability/CompactScaffoldMapInputs.kt` | 73 | S0 | none |  | read |
| `ui/availability/CompactScaffoldSnackbar.kt` | 51 | UI | none | CMP only | (imports only) |
| `ui/availability/CompassElevationStrip.kt` | 150 | UI | none | CMP only | (imports only) |
| `ui/availability/CompassStripEveningLines.kt` | 139 | UI | none | CMP only | (imports only) |
| `ui/availability/CompassStripMeasurement.kt` | 202 | UI | none | CMP only | (imports only) |
| `ui/availability/CompassStripWindows.kt` | 98 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/DrawnMapRecords.kt` | 30 | S0 | none |  | read |
| `ui/availability/JournalSearchPillRoom.kt` | 66 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/LandscapeChromeWidth.kt` | 109 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/LandscapeLCluster.kt` | 83 | UI | none | CMP only | (imports only) |
| `ui/availability/LocateMeStatus.kt` | 45 | S0 | none |  | read |
| `ui/availability/MapChromeSnackbar.kt` | 223 | UI | none | CMP only | (imports only) |
| `ui/availability/MapControlToasts.kt` | 34 | UI | `android.widget.Toast`, `androidx.compose.ui.platform.LocalContext` | not in CMP: android.widget.Toast, LocalContext | read (Android uses) |
| `ui/availability/MapIconClusterPositionState.kt` | 124 | UI | none | CMP only | (imports only) |
| `ui/availability/MapIconClusterState.kt` | 227 | UI | none | CMP only | (imports only) |
| `ui/availability/MapLayersToolsSection.kt` | 305 | UI | none | CMP only | (imports only) |
| `ui/availability/MapQuickSettings.kt` | 385 | UI | `android.text.format.DateFormat`, `androidx.compose.ui.platform.LocalContext`, `java.time.Instant`, `java.time.ZoneId` | not in CMP: android.text.format.DateFormat, LocalContext, java.time | read (Android uses) |
| `ui/availability/MapSettingsSection.kt` | 51 | UI | none | CMP only | (imports only) |
| `ui/availability/MapsSearchFailure.kt` | 298 | UI | `androidx.lifecycle.Lifecycle`, `androidx.lifecycle.compose.LocalLifecycleOwner`, `androidx.lifecycle.compose.currentStateAsState` | CMP only (lifecycle-runtime-compose (KMP artifact)); imported but never named in the code: Lifecycle, LocalLifecycleOwner, currentStateAsState (found after part 1; see disclosures) | read (Android uses) |
| `ui/availability/NavigationArrival.kt` | 107 | S0 | none |  | read |
| `ui/availability/NavigationCardEndBesideRailCorner.kt` | 97 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/NavigationCardEvening.kt` | 86 | S0 | none |  | read |
| `ui/availability/NavigationCardLift.kt` | 74 | S0 | none |  | read |
| `ui/availability/NavigationCardLines.kt` | 205 | UI | none | CMP only | (imports only) |
| `ui/availability/NavigationCardNextTurnPlace.kt` | 123 | S0 | none |  | read |
| `ui/availability/NavigationCardParts.kt` | 190 | UI | none | CMP only | (imports only) |
| `ui/availability/NavigationCardRightPart.kt` | 131 | UI | none | CMP only | (imports only) |
| `ui/availability/NavigationCardStatusPlace.kt` | 67 | S0 | none |  | read |
| `ui/availability/NavigationCardTopLine.kt` | 178 | UI | none | not in CMP: android.util.Log (full name in body) | (imports only) |
| `ui/availability/NavigationCardTopLineFit.kt` | 195 | S0 | none |  | read |
| `ui/availability/NavigationDotAboveCard.kt` | 85 | UI | `android.util.Log` | not in CMP: android.util.Log | read (Android uses) |
| `ui/availability/NavigationHud.kt` | 266 | UI | none | CMP only | (imports only) |
| `ui/availability/NavigationHudFit.kt` | 169 | S0 | none |  | read |
| `ui/availability/NavigationHudReadout.kt` | 169 | S0 | none |  | read |
| `ui/availability/NavigationHudText.kt` | 118 | S0 | none |  | read |
| `ui/availability/NavigationInfo.kt` | 425 | UI | `android.content.res.Configuration`, `androidx.compose.ui.platform.LocalConfiguration` | not in CMP: android window/view/Activity, LocalConfiguration, android.util.Log (full name in body) | read (Android uses) |
| `ui/availability/NavigationReadout.kt` | 272 | S0 | none |  | read |
| `ui/availability/NavigationReopen.kt` | 52 | S1 | `android.util.Log` | android.util.Log | read (blocking uses) |
| `ui/availability/NavigationTargetReader.kt` | 28 | S0 | none |  | read |
| `ui/availability/NextTurnCardStateOf.kt` | 34 | S0 | none |  | read |
| `ui/availability/NextTurnSpace.kt` | 119 | UI | none | CMP only | (imports only) |
| `ui/availability/NextTurnSpaceShown.kt` | 68 | S1 | none | android.util.Log (full name in body) | read (blocking uses) |
| `ui/availability/OfflineDetailNote.kt` | 34 | UI | none | CMP only | (imports only) |
| `ui/availability/OfflineMapStatus.kt` | 30 | S0 | none |  | read |
| `ui/availability/OfflineMapsSideBySide.kt` | 193 | UI | none | CMP only | (imports only) |
| `ui/availability/OfflineRegionDeleteButton.kt` | 67 | UI | none | CMP only | (imports only) |
| `ui/availability/OfflineRegionRouteLine.kt` | 74 | UI | none | CMP only | (imports only) |
| `ui/availability/OfflineRegionsList.kt` | 293 | UI | none | not in CMP: String.format / "...".format (JVM) | (imports only) |
| `ui/availability/PlannedRouteRow.kt` | 73 | UI | none | CMP only | (imports only) |
| `ui/availability/PositionLabel.kt` | 70 | UI | none | CMP only | (imports only) |
| `ui/availability/ReCenterOnLocate.kt` | 39 | S0 | none |  | read |
| `ui/availability/ReturnControlText.kt` | 52 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/ReturnToRoutePill.kt` | 151 | UI | none | CMP only | (imports only) |
| `ui/availability/RoundedMapCard.kt` | 291 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/RoundedMapCardFit.kt` | 121 | S0 | none |  | read |
| `ui/availability/RouteCardAttributionCover.kt` | 40 | UI | none | CMP only | (imports only) |
| `ui/availability/RouteCardPlacement.kt` | 311 | UI | none | CMP only | (imports only) |
| `ui/availability/RouteCardRailSide.kt` | 65 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/RouteCardReCenterRoom.kt` | 84 | UI | none | CMP only | (imports only) |
| `ui/availability/RouteCardRestingTop.kt` | 67 | UI | none | CMP only | (imports only) |
| `ui/availability/RouteCardTuck.kt` | 133 | UI | none | CMP only | (imports only) |
| `ui/availability/RoutePlottingTrips.kt` | 56 | UI | none | CMP only | (imports only) |
| `ui/availability/ScaffoldHeaderSearch.kt` | 139 | UI | none | CMP only | (imports only) |
| `ui/availability/ScaffoldMapTabCall.kt` | 437 | UI | `java.time.LocalDate` | not in CMP: java.time, String.format / "...".format (JVM) | (imports only) |
| `ui/availability/ScaffoldMeasurements.kt` | 64 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/ScaffoldSearchDropdown.kt` | 284 | UI | none | CMP only | (imports only) |
| `ui/availability/ScaffoldSearchDropdownState.kt` | 29 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/availability/ScaffoldSnackbarHost.kt` | 121 | UI | none | CMP only | (imports only) |
| `ui/availability/ScreenMapBundles.kt` | 61 | S0 | none |  | read |
| `ui/availability/ScreenMapForecastFeed.kt` | 62 | UI | none | CMP only | (imports only) |
| `ui/availability/ScreenMapFullscreen.kt` | 58 | UI | none | CMP only | (imports only) |
| `ui/availability/ScreenMapIconClusterPlacement.kt` | 40 | UI | none | CMP only | (imports only) |
| `ui/availability/ScreenMapLocals.kt` | 50 | UI | none | CMP only | (imports only) |
| `ui/availability/ScreenNavigationViewRequests.kt` | 63 | UI | none | CMP only | (imports only) |
| `ui/availability/ScreenPendingJournalRequests.kt` | 56 | UI | none | CMP only | (imports only) |
| `ui/availability/ScreenTabSelections.kt` | 124 | UI | none | CMP only | (imports only) |
| `ui/availability/ScreenToolsDrawer.kt` | 180 | UI | none | CMP only | (imports only) |
| `ui/availability/ScreenToolsOfflineMapsReturn.kt` | 80 | UI | none | CMP only | (imports only) |
| `ui/availability/SearchAutoRetry.kt` | 142 | S0 | none |  | read |
| `ui/availability/SearchBarFailure.kt` | 105 | UI | none | CMP only | (imports only) |
| `ui/availability/SearchControls.kt` | 132 | UI | none | CMP only | (imports only) |
| `ui/availability/SearchDropdown.kt` | 341 | UI | none | CMP only | (imports only) |
| `ui/availability/SearchDropdownSections.kt` | 184 | UI | `androidx.compose.ui.platform.LocalConfiguration`, `java.time.Month`, `java.time.format.TextStyle` | not in CMP: LocalConfiguration, java.time, String.format / "...".format (JVM) | read (Android uses) |
| `ui/availability/SearchNotice.kt` | 103 | UI | none | CMP only | (imports only) |
| `ui/availability/SearchRetryOnSignal.kt` | 68 | UI | `androidx.lifecycle.Lifecycle`, `androidx.lifecycle.compose.LocalLifecycleOwner`, `androidx.lifecycle.compose.currentStateAsState` | CMP only (lifecycle-runtime-compose (KMP artifact)) | read (Android uses) |
| `ui/availability/SearchRetryWiring.kt` | 56 | UI | none | CMP only | (imports only) |
| `ui/availability/SearchSummaryText.kt` | 67 | UI | `java.time.Month`, `java.time.format.TextStyle`, `java.util.Locale` | not in CMP: java.time, java.util.Locale | (imports only) |
| `ui/availability/SeasonalBarChart.kt` | 230 | UI | none | CMP only | (imports only) |
| `ui/availability/SeasonalChartModels.kt` | 159 | S1 | `java.util.Locale` | java.util.Locale, String.format / "...".format (JVM) | read (blocking uses) |
| `ui/availability/SignalReturns.kt` | 46 | S0 | none |  | read |
| `ui/availability/SpeciesSearchField.kt` | 236 | UI | `androidx.activity.compose.BackHandler` | not in CMP: androidx.activity (BackHandler) | (imports only) |
| `ui/availability/SundownLineText.kt` | 132 | UI | `android.content.Context`, `android.text.format.DateFormat`, `androidx.compose.ui.platform.LocalContext`, `java.text.SimpleDateFormat`, `java.util.Date`, `java.util.Locale` | not in CMP: android.content.Context, android.text.format.DateFormat, LocalContext, java.text, java.util.Date, java.util.Locale | read (Android uses) |
| `ui/availability/ToolsDrawerEdge.kt` | 82 | UI | none | CMP only | (imports only) |
| `ui/availability/TrailheadControls.kt` | 238 | UI | none | CMP only | (imports only) |
| `ui/availability/TripDownloadMaps.kt` | 108 | S0 | none |  | read |
| `ui/availability/TripDownloadMapsUi.kt` | 126 | UI | none | CMP only | (imports only) |
| `ui/availability/WaypointNavigateControls.kt` | 30 | S0 | none |  | read |
| `ui/log/CameraAbsence.kt` | 123 | NO | `android.os.SystemClock`, `androidx.lifecycle.Lifecycle`, `androidx.lifecycle.LifecycleEventObserver`, `androidx.lifecycle.compose.LocalLifecycleOwner` | camera, out of the first release (RECORD -153); android.os, androidx.lifecycle runtime/compose | read (header, callers) |
| `ui/log/CameraArrangement.kt` | 204 | S0 | none | not camera-only: holds `ScreenEdge`, imported by 21 ui/availability files and by ui/adaptive/PortEdge.kt; the `CameraArrangement` enum, `portEdge`, `punchHoleEdge` are the camera's | read |
| `ui/log/CameraBands.kt` | 185 | NO | none | camera, out of the first release (RECORD -153) | read (header, callers) |
| `ui/log/CameraFormatViewModel.kt` | 47 | NO | `androidx.lifecycle.ViewModel`, `androidx.lifecycle.viewModelScope` | camera, out of the first release (RECORD -153); androidx.lifecycle ViewModel | read (constructor, framework uses) |
| `ui/log/CameraGridModeViewModel.kt` | 57 | NO | `androidx.lifecycle.ViewModel`, `androidx.lifecycle.viewModelScope` | camera, out of the first release (RECORD -153); androidx.lifecycle ViewModel | read (constructor, framework uses) |
| `ui/log/CameraOverlay.kt` | 141 | NO | none | camera, out of the first release (RECORD -153) | read (header, callers) |
| `ui/log/CameraSettingsChip.kt` | 46 | NO | none | camera, out of the first release (RECORD -153) | read (header, callers) |
| `ui/log/CameraSettingsPanel.kt` | 167 | NO | `androidx.activity.compose.BackHandler` | camera, out of the first release (RECORD -153); androidx.activity (BackHandler) | read (header, callers) |
| `ui/log/CameraShutter.kt` | 158 | NO | none | camera, out of the first release (RECORD -153) | read (header, callers) |
| `ui/log/CameraWindowChrome.kt` | 188 | NO | `android.view.View`, `android.view.Window`, `android.view.WindowManager`, `android.util.Log`, `androidx.core.view.WindowCompat`, `androidx.core.view.WindowInsetsCompat`, `androidx.core.view.WindowInsetsControllerCompat`, `androidx.compose.ui.platform.LocalView` | camera, out of the first release (RECORD -153); android window/view/Activity, android.util.Log, androidx.core, LocalView | read (header, callers) |
| `ui/log/CartographyDecisionMappers.kt` | 68 | S0 | none |  | read |
| `ui/log/CartographyEntriesPages.kt` | 73 | UI | none | CMP only | (imports only) |
| `ui/log/CartographyEntryCard.kt` | 401 | UI | `java.time.LocalDate`, `java.time.YearMonth`, `java.time.format.DateTimeFormatter`, `java.time.format.TextStyle`, `java.util.Locale` | not in CMP: java.time, java.util.Locale | (imports only) |
| `ui/log/CartographyEntryEditScreen.kt` | 530 | UI | `androidx.activity.compose.BackHandler`, `java.time.Instant`, `java.time.ZoneId` | not in CMP: androidx.activity (BackHandler), java.time | (imports only) |
| `ui/log/CartographyEntryEdits.kt` | 182 | S1 | `android.util.Log` | android.util.Log | read (blocking uses) |
| `ui/log/CartographyEntryExits.kt` | 248 | S1 | `android.util.Log` | android.util.Log | read (blocking uses) |
| `ui/log/CartographyEntryListScreen.kt` | 285 | UI | `java.time.YearMonth` | not in CMP: java.time | (imports only) |
| `ui/log/CartographyEntryOpening.kt` | 163 | S1 | `android.util.Log`, `java.time.LocalDate` | android.util.Log, java.time | read (blocking uses) |
| `ui/log/CartographyEntryReportLayout.kt` | 126 | UI | none | CMP only | (imports only) |
| `ui/log/CartographyEntryReportParts.kt` | 58 | S0 | none |  | read |
| `ui/log/CartographyEntryReportScreen.kt` | 782 | UI | `android.Manifest`, `android.widget.Toast`, `androidx.activity.compose.BackHandler`, `androidx.activity.compose.rememberLauncherForActivityResult`, `androidx.activity.result.contract.ActivityResultContracts`, `androidx.compose.ui.platform.LocalContext`, `java.util.UUID` | not in CMP: android permissions, android.widget.Toast, androidx.activity (BackHandler), androidx.activity (result launchers), LocalContext, java.util.UUID | (imports only) |
| `ui/log/CartographyPendingDeletes.kt` | 134 | S1 | `android.util.Log` | android.util.Log | read (blocking uses) |
| `ui/log/CartographyScreen.kt` | 742 | UI | `androidx.activity.compose.BackHandler`, `java.time.LocalDate` | not in CMP: androidx.activity (BackHandler), java.time | (imports only) |
| `ui/log/CartographyShownOnMap.kt` | 76 | S1 | `android.util.Log` | android.util.Log | read (blocking uses) |
| `ui/log/CartographyUiState.kt` | 79 | S0 | none |  | read |
| `ui/log/CartographyViewModel.kt` | 284 | S1 | `android.util.Log`, `androidx.lifecycle.ViewModel`, `androidx.lifecycle.viewModelScope`, `java.time.LocalDate` | android.util.Log, androidx.lifecycle ViewModel, java.time, System.currentTimeMillis (JVM) | read (constructor, framework uses) |
| `ui/log/DecodedPhoto.kt` | 178 | UI | `android.graphics.Bitmap`, `android.graphics.BitmapFactory`, `android.util.Log`, `androidx.compose.ui.platform.LocalContext`, `java.io.File` | not in CMP: android.graphics, android.util.Log, LocalContext, java.io | (imports only) |
| `ui/log/EntriesAlbum.kt` | 406 | UI | `java.time.Instant`, `java.time.ZoneId`, `java.time.LocalDate`, `java.time.format.DateTimeFormatter` | not in CMP: java.time | (imports only) |
| `ui/log/EntriesAlbumModel.kt` | 37 | S1 | `java.time.Instant`, `java.time.LocalDate`, `java.time.ZoneId` | java.time, toSortedMap (JVM) | read (blocking uses) |
| `ui/log/EntriesDrafts.kt` | 128 | UI | none | CMP only | (imports only) |
| `ui/log/EntriesToolbar.kt` | 53 | UI | none | CMP only | (imports only) |
| `ui/log/EntryContentsPanel.kt` | 309 | UI | none | CMP only | (imports only) |
| `ui/log/EntryReportSummary.kt` | 206 | UI | `android.text.format.DateFormat`, `androidx.compose.ui.platform.LocalContext`, `java.util.Date`, `java.util.Locale` | not in CMP: android.text.format.DateFormat, LocalContext, java.util.Date, java.util.Locale; imported but never named in the code: DateFormat, LocalContext, Date, Locale (found after part 1; see disclosures) | (imports only) |
| `ui/log/FindLocationPickerRegion.kt` | 24 | S0 | none |  | read |
| `ui/log/FindTitles.kt` | 36 | S1 | `java.time.Instant`, `java.time.ZoneId` | java.time | read (blocking uses) |
| `ui/log/FindsGalleryScreen.kt` | 398 | UI | `java.time.LocalDate` | not in CMP: java.time | (imports only) |
| `ui/log/FlashChip.kt` | 75 | NO | none | camera, out of the first release (RECORD -153) | read (header, callers) |
| `ui/log/FormatChip.kt` | 179 | NO | `androidx.activity.compose.BackHandler` | camera, out of the first release (RECORD -153); androidx.activity (BackHandler) | read (header, callers) |
| `ui/log/GridChip.kt` | 58 | NO | none | camera, out of the first release (RECORD -153) | read (header, callers) |
| `ui/log/GridOverlay.kt` | 74 | NO | none | camera, out of the first release (RECORD -153) | read (header, callers) |
| `ui/log/InAppCameraDialog.kt` | 466 | NO | `android.content.res.Configuration`, `androidx.activity.compose.BackHandler`, `androidx.lifecycle.compose.LocalLifecycleOwner`, `androidx.compose.ui.platform.LocalConfiguration`, `androidx.compose.ui.platform.LocalContext` | camera, out of the first release (RECORD -153); android window/view/Activity, androidx.activity (BackHandler), androidx.lifecycle runtime/compose, LocalConfiguration, LocalContext | read (header, callers) |
| `ui/log/InAppCameraHost.kt` | 133 | NO | `androidx.compose.ui.platform.LocalContext` | camera, out of the first release (RECORD -153); LocalContext | read (header, callers) |
| `ui/log/InAppCameraParts.kt` | 77 | NO | none | camera, out of the first release (RECORD -153) | read |
| `ui/log/InAppCameraViewModel.kt` | 82 | NO | `androidx.lifecycle.ViewModel` | camera, out of the first release (RECORD -153); androidx.lifecycle ViewModel | read (constructor, framework uses) |
| `ui/log/JournalDestinations.kt` | 55 | S0 | none |  | read |
| `ui/log/JournalFindsPages.kt` | 75 | S0 | none |  | read |
| `ui/log/JournalNewItemButton.kt` | 31 | UI | none | CMP only | (imports only) |
| `ui/log/JournalScreenState.kt` | 119 | UI | none | CMP only | (imports only) |
| `ui/log/JournalShortWindow.kt` | 243 | UI | none | CMP only | (imports only) |
| `ui/log/JournalSwitch.kt` | 56 | UI | none | CMP only | (imports only) |
| `ui/log/JournalTab.kt` | 919 | UI | `android.widget.Toast`, `androidx.activity.compose.BackHandler`, `androidx.compose.ui.platform.LocalContext`, `java.time.LocalDate` | not in CMP: android.widget.Toast, androidx.activity (BackHandler), LocalContext, java.time, android.net.Uri (full name in body) | (imports only) |
| `ui/log/LevelLine.kt` | 100 | NO | none | camera, out of the first release (RECORD -153) | read (header, callers) |
| `ui/log/LocationChip.kt` | 63 | NO | none | camera, out of the first release (RECORD -153) | read (header, callers) |
| `ui/log/LogEntryDetailScreen.kt` | 390 | UI | `androidx.compose.ui.res.stringResource` | not in CMP: resources by R. (R.string x1), String.format / "...".format (JVM) | (imports only) |
| `ui/log/LogEntryReportScreen.kt` | 406 | UI | `androidx.compose.ui.res.stringResource` | not in CMP: resources by R. (R.string x1), String.format / "...".format (JVM) | (imports only) |
| `ui/log/LogFieldEditors.kt` | 29 | UI | none | CMP only | (imports only) |
| `ui/log/MushroomLogCaptureLocation.kt` | 178 | S1 | `android.util.Log` | android.util.Log | read (blocking uses) |
| `ui/log/MushroomLogEditRules.kt` | 36 | S0 | none |  | read |
| `ui/log/MushroomLogEntryPhotos.kt` | 126 | S1 | `android.util.Log` | android.util.Log; imports photo.CameraCapturePhotoSource (camera package) | read (blocking uses) |
| `ui/log/MushroomLogGallery.kt` | 217 | S1 | `android.util.Log` | android.util.Log; imports photo.CameraCapturePhotoSource (camera package) | read (blocking uses) |
| `ui/log/MushroomLogPendingDeletes.kt` | 287 | S1 | `android.util.Log` | android.util.Log | read (blocking uses) |
| `ui/log/MushroomLogUiState.kt` | 112 | S0 | none |  | read |
| `ui/log/MushroomLogViewModel.kt` | 773 | S1 | `android.util.Log`, `androidx.lifecycle.ViewModel`, `androidx.lifecycle.viewModelScope`, `java.time.LocalDate` | android.util.Log, androidx.lifecycle ViewModel, java.time, System.currentTimeMillis (JVM); imports photo.CameraCapturePhotoSource (camera package) | read (constructor, framework uses) |
| `ui/log/NaturalOrientationHold.kt` | 168 | NO | `android.view.Surface`, `androidx.compose.ui.platform.LocalConfiguration`, `androidx.compose.ui.platform.LocalContext` | camera, out of the first release (RECORD -153); android window/view/Activity, LocalConfiguration, LocalContext | read (header, callers) |
| `ui/log/PendingDeleteSnackbar.kt` | 240 | UI | none | CMP only | (imports only) |
| `ui/log/PhotoAcquisitionLaunchers.kt` | 158 | IF | `android.Manifest`, `android.content.pm.PackageManager`, `android.os.Build`, `androidx.activity.compose.rememberLauncherForActivityResult`, `androidx.activity.result.PickVisualMediaRequest`, `androidx.activity.result.contract.ActivityResultContracts`, `androidx.core.content.ContextCompat`, `androidx.compose.ui.platform.LocalContext` | the launcher pair is the seam; camera permission half is camera (out), gallery picker half needs an iOS photo picker behind the interface; android permissions, android.os, androidx.activity (result launchers), androidx.core, LocalContext | read (Android uses) |
| `ui/log/PhotoDecodeDispatcher.kt` | 45 | S1 | none | @Volatile (kotlin.jvm), Dispatchers.IO (needs kotlinx.coroutines.IO import off JVM) | read |
| `ui/log/PhotoViewerDialog.kt` | 549 | UI | `android.content.Intent`, `android.net.Uri`, `android.content.Context`, `android.graphics.Bitmap`, `android.graphics.BitmapFactory`, `android.os.Build`, `android.util.Log`, `android.widget.Toast`, `androidx.activity.compose.rememberLauncherForActivityResult`, `androidx.activity.result.contract.ActivityResultContract`, `androidx.compose.ui.platform.LocalConfiguration`, `androidx.compose.ui.platform.LocalContext`, `java.io.File` | not in CMP: android Intent/Uri, android.content.Context, android.graphics, android.os, android.util.Log, android.widget.Toast, androidx.activity (result launchers), LocalConfiguration, LocalContext, java.io, String.format / "...".format (JVM), android.app.Activity (full name in body) | (imports only) |
| `ui/log/PullPhotoPickerScreen.kt` | 122 | UI | none | CMP only | (imports only) |
| `ui/log/RecordDetailsContent.kt` | 212 | UI | `androidx.compose.ui.platform.LocalContext` | not in CMP: LocalContext | (imports only) |
| `ui/log/RecordDetailsFormat.kt` | 136 | UI | none | no @Composable; Compose types only. CMP only | (imports only) |
| `ui/log/RecordDetailsNavigateRow.kt` | 54 | UI | `androidx.compose.ui.platform.LocalContext` | not in CMP: LocalContext | (imports only) |
| `ui/log/RecordDetailsParts.kt` | 130 | UI | none | CMP only | (imports only) |
| `ui/log/RecordDetailsSheet.kt` | 222 | UI | none | CMP only | (imports only) |
| `ui/log/RecordDetailsTarget.kt` | 106 | UI | none | CMP only | (imports only) |
| `ui/log/RecordDetailsTripContent.kt` | 39 | UI | none | CMP only | (imports only) |
| `ui/log/RecordTypeStyle.kt` | 52 | UI | none | CMP only | (imports only) |
| `ui/log/RecordsFilterChips.kt` | 204 | UI | none | CMP only | (imports only) |
| `ui/log/RecordsLogbook.kt` | 75 | S0 | none |  | read |
| `ui/log/RecordsLogbookList.kt` | 350 | UI | none | CMP only | (imports only) |
| `ui/log/RecordsTab.kt` | 481 | UI | `android.net.Uri`, `androidx.activity.compose.BackHandler` | not in CMP: android Intent/Uri, androidx.activity (BackHandler) | (imports only) |
| `ui/log/ReturnPromptState.kt` | 83 | UI | `androidx.lifecycle.Lifecycle`, `androidx.lifecycle.LifecycleEventObserver`, `androidx.lifecycle.compose.LocalLifecycleOwner`, `androidx.compose.ui.platform.LocalContext` | not in CMP: LocalContext; lifecycle-runtime-compose (KMP artifact); uses `Context.findActivity` from WindowOrientation.kt (camera file) | (imports only) |
| `ui/log/RotateWithDevice.kt` | 152 | NO | `android.view.Surface`, `androidx.compose.ui.platform.LocalConfiguration`, `androidx.compose.ui.platform.LocalView` | camera, out of the first release (RECORD -153); android window/view/Activity, LocalConfiguration, LocalView | read (header, callers) |
| `ui/log/SidewaysEntryCard.kt` | 250 | UI | none | CMP only | (imports only) |
| `ui/log/SwipeToDelete.kt` | 17 | S0 | none |  | read |
| `ui/log/TileOptionsMenu.kt` | 120 | UI | none | CMP only | (imports only) |
| `ui/log/TimerChip.kt` | 58 | NO | none | camera, out of the first release (RECORD -153) | read (header, callers) |
| `ui/log/TrackThumbnail.kt` | 260 | UI | none | not in CMP: java.lang.Math (JVM) | (imports only) |
| `ui/log/TwoStageSwipe.kt` | 369 | UI | none | CMP only | (imports only) |
| `ui/log/WindowOrientation.kt` | 160 | NO | `android.app.Activity`, `android.content.pm.ActivityInfo`, `android.content.Context`, `android.content.ContextWrapper`, `android.util.Log`, `androidx.compose.ui.platform.LocalContext` | camera, out of the first release (RECORD -153); android window/view/Activity, android.content.Context, android.util.Log, LocalContext | read (header, callers) |

## 2. Totals

| Class | Files | Lines |
|---|---:|---:|
| S0 | 69 | 6118 |
| S1 | 26 | 5359 |
| IF | 4 | 539 |
| IOS | 0 | 0 |
| UI | 149 | 32269 |
| NO | 25 | 3058 |
| **All** | **273** | **47343** |

Of the 149 UI files, 104 use only what Compose Multiplatform has (counting lifecycle-runtime-compose and material icons as available) and 45 name at least one piece that is not in it.

| Directory | S0 | S1 | IF | IOS | UI | NO | Files | Lines |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `ui/availability` | 58 (5315) | 12 (2573) | 3 (381) | 0 (0) | 108 (21480) | 2 (101) | 183 | 29850 |
| `ui/log` | 11 (803) | 14 (2786) | 1 (158) | 0 (0) | 41 (10789) | 23 (2957) | 90 | 17493 |

Cells are files (lines).

Evidence column tally: (imports only) 131, read 75, read (Android uses) 20, read (blocking uses) 18, read (constructor, framework uses) 6, read (header, callers) 20, read (java.time uses) 3.

**Row count check.** `find ui/availability ui/log -name '*.kt' -type f | wc -l` in the export's app package prints
273 (183 and 90). `grep -c '^| \`ui/' ui-availability-log.md` on this file prints 273. The line total, 47,343, is
`cat` of the same 273 files piped to `wc -l`. The two directories have no subdirectories (`find -mindepth 1 -type d`
prints nothing for either).

**What the totals mean for the work.** About two thirds of the slice's lines (32,269 of 47,343) are `UI`. Of the
non-UI lines, `S0` (6,118) is plain Kotlin today; `S1` (5,359) needs mainly `java.time`, `android.util.Log` and the
ViewModel artifact. `NO` is almost all of `ui/log`'s camera (2,957 of `ui/log`'s 17,493 lines). These are counts of
what the files import and call, not estimates of effort; nothing was built to measure effort.

## 3. Blockers ranked

Every family that is not Kotlin common, kotlinx, or a Compose Multiplatform package, ranked by the number of files
outside the camera that use it, then by all files. "Uses" is a count of matches of the family's own call or type
names (for example `Log.w(`, `LocalContext.current`, `BackHandler {`, `Toast.makeText`, `LocalDate`) in the file's
code with comments removed, by the `uses_in` function of `make_md.py` (scratchpad). Where no such pattern was
written, the three files are the longest that use the family, and the cell gives their lines instead. The top three
are drawn from files outside the camera where there are any.

| Rank | Family | Files (all) | Files outside the camera | Three files that use it most (uses) |
|---:|---|---:|---:|---|
| 1 | java.time | 30 | 30 | `CartographyEntryCard.kt` (15), `EntriesAlbum.kt` (12), `AvailabilityMapOverlaysUi.kt` (8) |
| 2 | android.util.Log | 26 | 24 | `MushroomLogViewModel.kt` (11), `MushroomLogPendingDeletes.kt` (10), `CartographyEntryExits.kt` (6) |
| 3 | LocalContext | 21 | 17 | `AvailabilityScreen.kt` (3), `PhotoViewerDialog.kt` (3), `JournalTab.kt` (1) |
| 4 | androidx.activity (BackHandler) | 17 | 14 | `AvailabilityScreenBackHandlers.kt` (7), `JournalTab.kt` (4), `CartographyScreen.kt` (4) |
| 5 | String.format / "...".format (JVM) | 9 | 9 | `AvailabilityTripsWaypointsUi.kt` (4), `ScaffoldMapTabCall.kt` (2), `LogEntryReportScreen.kt` (2) |
| 6 | android.widget.Toast | 7 | 7 | `AvailabilityPureFunctions.kt` (4), `MapControlToasts.kt` (3), `JournalTab.kt` (2) |
| 7 | java.util.Locale | 6 | 6 | `CartographyEntryCard.kt` (4), `AvailabilityPureFunctions.kt` (2), `SeasonalChartModels.kt` (2) |
| 8 | LocalConfiguration | 8 | 5 | `SearchDropdownSections.kt` (2), `AvailabilityScreen.kt` (1), `PhotoViewerDialog.kt` (1) |
| 9 | android.content.Context | 6 | 5 | `AvailabilityPureFunctions.kt` (5), `PhotoViewerDialog.kt` (2), `AvailabilityScreenBackHandlers.kt` (2) |
| 10 | android Intent/Uri | 5 | 5 | `AvailabilityPureFunctions.kt` (15), `PhotoViewerDialog.kt` (10), `BackgroundRunPrompt.kt` (7) |
| 11 | androidx.lifecycle ViewModel | 7 | 4 | `MushroomLogViewModel.kt` (18), `AvailabilityViewModel.kt` (17), `CartographyViewModel.kt` (9) |
| 12 | android window/view/Activity | 8 | 3 | `AvailabilityScreenBackHandlers.kt` (2), `AvailabilityScreen.kt` (1), `NavigationInfo.kt` (1) |
| 13 | androidx.lifecycle runtime/compose | 5 | 3 | `MapsSearchFailure.kt` (298 lines), `ReturnPromptState.kt` (83 lines), `SearchRetryOnSignal.kt` (68 lines) |
| 14 | android.net.Uri | 3 | 3 | `AvailabilityCompactScaffold.kt` (1440 lines), `JournalTab.kt` (919 lines), `AvailabilityScreenBackupAndImport.kt` (35 lines) |
| 15 | android.text.format.DateFormat | 3 | 3 | `MapQuickSettings.kt` (385 lines), `EntryReportSummary.kt` (206 lines), `SundownLineText.kt` (132 lines) |
| 16 | androidx.activity (result launchers) | 3 | 3 | `CartographyEntryReportScreen.kt` (782 lines), `PhotoViewerDialog.kt` (549 lines), `PhotoAcquisitionLaunchers.kt` (158 lines) |
| 17 | java.io | 3 | 3 | `PhotoViewerDialog.kt` (549 lines), `AvailabilityWaypointRoute.kt` (321 lines), `DecodedPhoto.kt` (178 lines) |
| 18 | android.os | 3 | 2 | `PhotoViewerDialog.kt` (549 lines), `PhotoAcquisitionLaunchers.kt` (158 lines) |
| 19 | androidx.core | 3 | 2 | `AvailabilityPureFunctions.kt` (303 lines), `PhotoAcquisitionLaunchers.kt` (158 lines) |
| 20 | System.currentTimeMillis (JVM) | 2 | 2 | `MushroomLogViewModel.kt` (773 lines), `CartographyViewModel.kt` (284 lines) |
| 21 | android permissions | 2 | 2 | `CartographyEntryReportScreen.kt` (782 lines), `PhotoAcquisitionLaunchers.kt` (158 lines) |
| 22 | android.graphics | 2 | 2 | `PhotoViewerDialog.kt` (549 lines), `DecodedPhoto.kt` (178 lines) |
| 23 | java.lang.Math (JVM) | 2 | 2 | `AvailabilityPureFunctions.kt` (303 lines), `TrackThumbnail.kt` (260 lines) |
| 24 | java.util.Date | 2 | 2 | `EntryReportSummary.kt` (206 lines), `SundownLineText.kt` (132 lines) |
| 25 | resources by R. | 2 | 2 | `LogEntryReportScreen.kt` (406 lines), `LogEntryDetailScreen.kt` (390 lines) |
| 26 | @Volatile (kotlin.jvm) | 1 | 1 | `PhotoDecodeDispatcher.kt` (45 lines) |
| 27 | Dispatchers.IO (needs kotlinx.coroutines.IO import off JVM) | 1 | 1 | `PhotoDecodeDispatcher.kt` (45 lines) |
| 28 | android.app.Activity | 1 | 1 | `PhotoViewerDialog.kt` (549 lines) |
| 29 | java.text | 1 | 1 | `SundownLineText.kt` (132 lines) |
| 30 | java.util.UUID | 1 | 1 | `CartographyEntryReportScreen.kt` (782 lines) |
| 31 | toSortedMap (JVM) | 1 | 1 | `EntriesAlbumModel.kt` (37 lines) |
| 32 | LocalView | 2 | 0 | `CameraWindowChrome.kt` (188 lines), `RotateWithDevice.kt` (152 lines) |

**Reading the top three.**

- **`java.time`, 30 files, none in the camera.** It runs through the view state (`AvailabilityUiState.kt:37` sets
  `selectedMonth` from `LocalDate.now()`), the ViewModels' injected `today` and the find and entry dates
  (`CartographyEntryOpening.kt:42`, `EntriesAlbumModel.kt:30`, `FindTitles.kt:22`), and the date labels of the
  journal cards. It is mostly `LocalDate`, `Instant`, `ZoneId` and `Month`, which kotlinx-datetime names alike; the
  display formatting (`TextStyle.FULL` month names with a locale in `SearchDropdownSections.kt:114`) has no
  kotlinx-datetime equivalent and is a separate piece. The domain types the slice reads (`MushroomLogEntry.foundOn`,
  used as a date in `FindTitles.kt:29`) are outside the slice; their own `java.time` is the domain slice's count.
- **`android.util.Log`, 26 files (24 outside the camera).** The two directories differ here. `ui/availability`
  already logs through the domain's `ErrorLog` interface: `AvailabilityViewModel`'s constructor takes
  `errorLog: ErrorLog` (`AvailabilityViewModel.kt`, the parameter after `offlineMapRepository`), and its helper
  classes take it too (`AvailabilityOfflineMaps`, `AvailabilitySearchRuns`, read in full). `ui/log`'s logic classes
  call `android.util.Log` directly (`CartographyViewModel.kt:162`, `MushroomLogViewModel.kt:355`,
  `CartographyPendingDeletes.kt:50` and the rest of the table's `S1` rows in `ui/log`), and
  `MushroomLogGallery.kt:54` builds an `ErrorLog` out of `Log.w` on the spot. The replacement exists in the
  codebase already; the work is threading it into `ui/log`.
- **`LocalContext`, 21 files (17 outside the camera).** It stands for six different needs, read from the lines that
  use it (this bullet was corrected after part 3's first commit, which named four):
  showing a `Toast` (`MapControlToasts.kt:17`, `JournalTab.kt:329`, `CartographyEntryReportScreen.kt:341`);
  launching an intent, through `launchDirections` (`RecordDetailsNavigateRow.kt:49`, `AvailabilityTripsWaypointsUi.kt:184`,
  `CompactMapRoutePlotting.kt:331`), `launchINaturalistObservation` (`CompactMapBubble.kt:104`) and
  `launchAppDetailsSettings` (`AvailabilityScreenNotices.kt:90`); sharing a track as GPX (`RecordDetailsContent.kt:137`,
  `shareTrackGpx`, defined outside the slice); reading the 24-hour setting through `android.text.format.DateFormat`
  (`MapQuickSettings.kt:372`, `SundownLineText.kt:39`); finding the Activity (`ReturnPromptState.kt:46`); and
  constructing Android providers as parameter defaults (`AvailabilityScreen.kt:120` and `:137`, and the camera's
  files). Photo decoding (`DecodedPhoto.kt:86`, `PhotoViewerDialog.kt:237`) is a seventh, inside the photo files.
  `EntryReportSummary.kt` imports `LocalContext` and never uses it. Each need wants its own shared seam;
  `LocalContext` is the symptom, not the dependency.

`androidx.activity`'s `BackHandler` (rank 4, 17 files) is the largest Compose-adjacent piece. Compose Multiplatform
has a back-handling API of its own in recent versions; which version, and whether it behaves the same, is unverified
here. `R.` resources (rank 25) are two uses of one string; see the resource note at the end of part 4.

## 4. What depends on what

**Other app packages the slice imports from**, from import lines (`com.zynergylabs.forager.app.<package>`; `ui.*`
split one level down). A file counts once per package; the bracket is the number of import lines. Imports of a
directory's own package are left out.

| Package imported | Files in ui/availability (import lines) | Files in ui/log (import lines) |
|---|---:|---:|
| `domain` | 123 (607) | 57 (329) |
| `ui.theme` | 56 (84) | 31 (35) |
| `ui.map` | 75 (420) | 6 (41) |
| `ui.motion` | 34 (86) | 27 (58) |
| `ui.log` | 48 (85) | 0 (0) |
| `ui.format` | 7 (7) | 12 (16) |
| `photo` | 2 (2) | 11 (32) |
| `ui.route` | 8 (20) | 0 (0) |
| `ui.adaptive` | 5 (11) | 3 (5) |
| `ui.track` | 2 (2) | 4 (11) |
| `ui.availability` | 0 (0) | 6 (14) |
| `ui.backup` | 5 (6) | 0 (0) |
| `ui.credits` | 3 (6) | 0 (0) |
| `sensor` | 1 (2) | 1 (1) |
| `R` | 0 (0) | 2 (2) |
| `importgpx` | 2 (2) | 0 (0) |
| `map` | 1 (2) | 0 (0) |
| `BuildConfig` | 1 (1) | 0 (0) |

**The two directories depend on each other, so neither is a leaf.** 48 files in `ui/availability` import from
`ui.log`; the most imported symbol is `ScreenEdge` (21 files), which lives in `ui/log/CameraArrangement.kt`, then
`JournalTab` (7), `PendingJournalDestination` (6) and `MushroomLogUiState` (5). Six files in `ui/log` import from
`ui.availability` (`JournalTab`, `RecordsTab`, `RecordsLogbookList`, `RecordDetailsContent`,
`RecordDetailsNavigateRow`, `RecordDetailsTripContent`): `AvailabilityUiState`, the label helpers
`decimalDegreesLabel`, `relativeTimeLabel`, `offlineRegionSizeLabel`, `offlineRegionZoomNote`, `launchDirections`,
and the composables `WaypointsSection`, `WaypointRow`, `OfflineRegionRow`, `OfflineRegionRowWithDelete`,
`OfflineMapsPanel`. The dependency runs both ways at the screen level (the Maps screen hosts the Journal tab; the
Journal's Records tab hosts the offline-maps panel and the waypoint rows), so the two directories move together or
the shared pieces move out first.

**What else they lean on.** `domain` is imported by 180 of the 273 files; its most imported sub-package is
`domain.model` (412 import lines), then `CurrentTimeProvider` (28), `OfflineRegionSummary` (21), `ErrorLog` (17).
`ui.map` is imported by 75 files in `ui/availability` (420 import lines), mostly map chrome styling
(`mapChromeContainerColor` 22, `mapChromeFill` 15) and the map's control types (`MapMode` 21, `MapRecordSources` 15,
`MapSlot` 14, `MapLayersControls` 14, `MapRenderMode` 13). Whether those `ui.map` types carry MapLibre or other
Android types is outside this slice and **unverified here**; it decides how many of the 104 "CMP only" UI rows are
really portable, because the import scan cannot see an Android type reached through another app package. `photo`
(13 files, mostly the camera and `PhotoViewerDialog`), `sensor` (`AvailabilityScreen.kt`'s
`AndroidCompassProvider`/`AndroidDeclinationProvider` defaults, and the camera host) and `importgpx` are the
non-UI app packages with Android in their names or roles; their own classes are other slices' rows.

**Leaves.** Same-package uses need no import in Kotlin, so a file with no app imports can still depend on its
neighbours. `deps.py` (scratchpad) therefore also counts, for each file, the non-private top-level names declared in
another file of the same directory that appear as identifiers in its code (name matching, so it can over-count, never
under-count). Files that import nothing from the app **and** use no same-directory file:

| File | Class |
|---|---|
| `ui/availability/BackgroundRunPrompt.kt` | IF |
| `ui/availability/JournalSearchPillRoom.kt` | UI |
| `ui/availability/OfflineMapStatus.kt` | S0 |
| `ui/availability/ScaffoldMeasurements.kt` | UI |
| `ui/availability/ScaffoldSearchDropdownState.kt` | UI |
| `ui/availability/ScreenNavigationViewRequests.kt` | UI |
| `ui/availability/SearchAutoRetry.kt` | S0 |
| `ui/availability/SignalReturns.kt` | S0 |
| `ui/log/CameraAbsence.kt` | NO |
| `ui/log/CameraArrangement.kt` | S0 |
| `ui/log/CameraOverlay.kt` | NO |
| `ui/log/CartographyEntryReportLayout.kt` | UI |
| `ui/log/JournalDestinations.kt` | S0 |
| `ui/log/JournalSwitch.kt` | UI |
| `ui/log/LogFieldEditors.kt` | UI |
| `ui/log/PhotoDecodeDispatcher.kt` | S1 |
| `ui/log/RecordTypeStyle.kt` | UI |
| `ui/log/RotateWithDevice.kt` | NO |
| `ui/log/WindowOrientation.kt` | NO |

19 leaves, 15 of them outside the camera. Files whose only app dependency is `domain` (no same-directory use), which can move as soon as the domain types they name do:

`AvailabilityScreenEntryReportData.kt` (S0), `AvailabilityScreenSearchInputs.kt` (S1), `LocateMeStatus.kt` (S0), `MapIconClusterPositionState.kt` (UI), `NavigationTargetReader.kt` (S0), `OfflineRegionRouteLine.kt` (UI), `ReturnControlText.kt` (UI), `SundownLineText.kt` (UI), `CameraFormatViewModel.kt` (NO), `CameraGridModeViewModel.kt` (NO), `CartographyDecisionMappers.kt` (S0), `CartographyEntriesPages.kt` (UI), `CartographyEntryReportParts.kt` (S0), `CartographyUiState.kt` (S0), `EntriesAlbumModel.kt` (S1), `FindLocationPickerRegion.kt` (S0), `JournalFindsPages.kt` (S0), `MushroomLogEditRules.kt` (S0), `MushroomLogUiState.kt` (S0), `PendingDeleteSnackbar.kt` (UI).

The slice's natural first movers are therefore not directories but a set: the leaves above, the domain-only files,
and the `S0` logic classes once `domain` is shared. The `S0` helper classes of `AvailabilityViewModel`
(`AvailabilityOfflineMaps`, `AvailabilitySearchRuns`, `AvailabilitySettingsPrefs` and their siblings, read in full)
take `updateState`, `scope` and their repositories as constructor parameters rather than the ViewModel itself, so
they move without it.

**Resources by `R.` (needs a shared resource mechanism).** Counted over the slice's code with comments removed, for
`R.string`, `R.drawable`, `R.plurals`, `R.raw`, `R.color`, `R.dimen`, `R.mipmap`, `R.font`, `R.array`, `R.xml`,
`R.integer`, `R.bool`, `R.style`, plus `stringResource`, `painterResource`, `pluralStringResource` and
`getString(`:

| File | `R.` uses | What |
|---|---:|---|
| `ui/log/LogEntryDetailScreen.kt` | 1 | `stringResource(R.string.log_entry_no_location)`, line 195 |
| `ui/log/LogEntryReportScreen.kt` | 1 | the same string, line 189 |

Every other file: 0. No drawable is used by `R.`; icons are Material icons (`androidx.compose.material.icons`, 52
files), which Compose Multiplatform also ships, version unverified. Every other user-facing string in the slice is a
Kotlin literal or `const val` (for example `NavigationHudText.kt` and `AvailabilityScreenDeclarations.kt`, read in
full). One more build-generated value: `AvailabilitySettingsUi.kt:86` shows `BuildConfig.VERSION_CODE` and
`BuildConfig.VERSION_NAME`.

## 5. Tests

Generated by `tests.py` (scratchpad) over `app/src/test`, `app/src/testDebug` and `app/src/androidTest`. A test file
is counted when it sits in the `ui/availability` or `ui/log` test package, or imports a class from either package.
"Robolectric" means the file names `RobolectricTestRunner`, `AndroidJUnit4`, `@Config(` or `org.robolectric`, or
imports `androidx.compose.ui.test` (this repo runs its Compose tests under Robolectric); "Android class" means it
imports an `android.*` class without those; "plain JVM" is the rest. Test counts are `@Test` annotations.

| Where | Files | Robolectric | Android class | Plain JVM |
|---|---:|---:|---:|---:|
| in ui/availability and ui/log test packages | 471 | 387 (2806 tests) | 5 (23 tests) | 79 (487 tests) |
| elsewhere, importing a slice class | 28 | 19 (84 tests) | 0 (0 tests) | 9 (93 tests) |
| **All** | **499** | **406 (2,890 tests)** | **5 (23 tests)** | **88 (580 tests)** |

By source set: 498 in `app/src/test`, 1 in `app/src/testDebug` (`ui/availability`), none in `app/src/androidTest`.

**So 411 of the 499 files (2,913 of the 3,493 tests) need Android or Robolectric as written, and 88 files (580
tests) are plain JVM tests that could move with the code.** Three caveats on the 88, read from their imports: 80 of
them import `org.junit` (JUnit 4 has no common target, so a move means `kotlin.test` or keeping them on the JVM side
of a shared module), and the other 8 are support files with no `@Test` (fakes and fixtures such as
`WaypointNavigationFakes.kt`; this sentence was corrected after part 5's first commit, which said all 88); 22 import `java.time`, 7 `java.io`, 4 `java.util`, 1 `java.text`, and 4
`androidx.lifecycle`; 62 import none of those. Twelve test files by name belong to the camera (`NO`): 7 Robolectric,
3 JVM, 2 Android-class, 101 tests.

**Why the Robolectric count is so high, from the files:** 336 of the in-package test files create a Compose rule
(`createComposeRule` or `createAndroidComposeRule`), and 210 drive real touches with `performTouchInput`, the
project's rule for coordinate touches (Forager `CLAUDE.md`, Testing). These are UI tests; Compose Multiplatform has
its own UI test API, so whether they can be rewritten as shared tests is open (the plan's planner question on "which
of Android's 353 interface tests are rewritten as shared tests"). Nine use a real Room database (`ForagerDatabase`),
for example `CartographyViewModelTest.kt:65`. Seven assert on `android.util.Log` output through Robolectric's
`ShadowLog`, among them `MushroomLogViewModelTest.kt:60` and `NextTurnSpaceShownTest.kt`; moving `ui/log` from
`android.util.Log` to `ErrorLog` (part 3) changes what those tests read.

**The five "Android class" files** are all in `ui/log`: `CameraArrangementTest.kt`, `NaturalOrientationHoldTest.kt`
and `RotateWithDeviceTest.kt` import `android.view` (rotation constants), and `PhotoDecodeTestEnvironment.kt` and
`PhotoExportTestFixtures.kt` are photo-test support importing `android.os`, `android.content`, `android.net`,
`android.database` and `android.provider`.

## Slice extras: screens and ViewModels

Asked for by the dispatching session for this slice, beyond the brief's parts.

### Screens

Top-level composables that are a screen, tab, panel, sheet or dialog, found by name
(`grep -nE '^(internal )?fun [A-Z]\w*(Screen|Tab|Dialog|Sheet|Scaffold|Gallery|Album|Drawer|Panel|...)\('`) and
described from each one's own KDoc, which I read. Smaller composables are not listed.

| Screen | File:line | What it shows |
|---|---|---|
| `AvailabilityScreen` | `ui/availability/AvailabilityScreen.kt:95` | The app's main screen: map or ranked list as content, with search and planning in a drawer; hosts the compact scaffold |
| `CompactMainScaffold` | `ui/availability/AvailabilityCompactScaffold.kt:170` | The compact layout's scaffold, with the bottom `NavigationBar` (`:674`); which tabs it holds was not read |
| `CompactMapTab` | `ui/availability/AvailabilityCompactMapUi.kt:95` | The Maps tab, full bleed, with the compass/elevation strip and the icon stack over the map |
| `ListTab` | `ui/availability/AvailabilityResultsUi.kt:82` | The ranked list of species likely to be fruiting |
| `SeasonalTab` | `ui/availability/AvailabilitySeasonalUi.kt:72` | Weather panel (current conditions and today's forecast) above the rain-to-fruiting charts |
| `TripWindowsCard` | `ui/availability/AvailabilityTripWindowsUi.kt:45` | Upcoming days that sit inside the stated post-rain lag range |
| `CompactToolsDrawerContent` | `ui/availability/AvailabilitySettingsUi.kt:212` | The "Tools" drawer: search, trips, offline maps, and the Settings entry |
| `CompactSettingsTab` | `ui/availability/AvailabilitySettingsPages.kt:60` | Settings, hosted inside the Tools drawer |
| `OfflineMapsPanel` | `ui/availability/AvailabilityOfflineMapsUi.kt:129` | Offline maps: a map with a centre-pin picker, radius, status, download and delete |
| `NavigationHud` | `ui/availability/NavigationHud.kt:160` | The navigation readout: north and target compasses, distance, exit, elevation and coordinates |
| `MapQuickSettingsButton` | `ui/availability/MapQuickSettings.kt:182` | The strip's three-dot button and its menu; the menu's contents (back-by time, sundown, off-track reminder, battery saver) are read from `ScreenMapBundles.kt`'s `mapQuickSettingsFor` |
| `TripDatePickerDialog`, `WaypointNameDialog` | `ui/availability/AvailabilityMapOverlaysUi.kt:126`, `:208` | Dialogs for a planned trip's date and a dropped waypoint's name |
| `JournalTab` | `ui/log/JournalTab.kt:128` | The Journal destination, two tabs: Records (the logbook) and Cartography (curated entries) |
| `RecordsTab` | `ui/log/RecordsTab.kt:84` | Records: waypoints, tracks, finds, offline maps, unfiltered |
| `RecordsLogbookList` | `ui/log/RecordsLogbookList.kt:81` | The Records list, sectioned by record type |
| `RecordDetailsSheet` | `ui/log/RecordDetailsSheet.kt:64` | Bottom sheet with one record's details and actions |
| `FindsGalleryScreen` | `ui/log/FindsGalleryScreen.kt:79` | Records' Finds, as a responsive gallery |
| `LogEntryReportScreen` | `ui/log/LogEntryReportScreen.kt:88` | A find's read-only report |
| `LogEntryDetailScreen` | `ui/log/LogEntryDetailScreen.kt:110` | A find's edit form (header, location, identification, photos) |
| `PullPhotoPickerScreen` | `ui/log/PullPhotoPickerScreen.kt:61` | Grid of album photos to attach to a find by reference |
| `PhotoViewerDialog` | `ui/log/PhotoViewerDialog.kt:123` | Full-screen photo viewer with zoom, pan, save and share |
| `CartographyScreen` | `ui/log/CartographyScreen.kt:86` | Cartography: entries, drafts and album, one responsive layout |
| `CartographyEntryListScreen` | `ui/log/CartographyEntryListScreen.kt:66` | The entries/drafts grid |
| `CartographyEntryEditScreen` | `ui/log/CartographyEntryEditScreen.kt:120` | Curating and writing one entry from a day's records |
| `CartographyEntryReportScreen` | `ui/log/CartographyEntryReportScreen.kt:257` | A committed entry's report, with its map |
| `DraftsListScreen` | `ui/log/EntriesDrafts.kt:75` | Full-screen list of draft entries |
| `EntriesAlbum` | `ui/log/EntriesAlbum.kt:82` | Every gallery photo, grouped by day |
| `InAppCameraDialog` | `ui/log/InAppCameraDialog.kt:133` | The in-app camera (`NO`: out of the first release) |

### ViewModels

Six classes extend `androidx.lifecycle.ViewModel` (`: ViewModel()` in each file). None takes or touches `Context`,
`Application`, `SavedStateHandle` or a lifecycle owner: a grep of all six files and of the `AvailabilityViewModel*`
extension files for `Context|SavedStateHandle|Application|Lifecycle` finds only comments (`InAppCameraViewModel.kt:27`
explains why it does not use `SavedStateHandle`). The framework surface is `ViewModel`, `viewModelScope` and an
`onCleared` override. `MainActivity` builds them (`MainActivity.kt:132`, `:140`, `:152` through factory functions,
`:180` and `:193` directly; read from those lines only).

| ViewModel | File | Shows | Framework types | Depends on (constructor) |
|---|---|---|---|---|
| `AvailabilityViewModel` | `ui/availability/AvailabilityViewModel.kt:75` (795 lines; extension functions in the `AvailabilityViewModel*.kt` files and `TripDownloadMaps.kt`) | The Maps tab, search and results, offline maps, trips, settings, waypoint navigation | `ViewModel`, `viewModelScope`, `onCleared` (`:783`); `java.time.LocalDate` for `today` | Use cases: `GetAvailability`, `GetRecentSearches`, `GetSightings`, `SearchTaxa`, `GetConditions`, `GetTripWindows`, `GetPlannedTrips`, `SavePlannedTrip`, `DeletePlannedTrip`, `GetSeasonalPattern`, `GetTodaysForecast`. Repositories: `OfflineMapRepository`, `MapPreferencesRepository`, `UnitSystemPreferenceRepository`, `AppThemePreferenceRepository`, `MapLayerPreferencesRepository`, `WaypointNavigationRepository`, `BasemapPreferenceRepository`, `MapIconClusterPlacementRepository`, `CrowdedIconsPreferenceRepository`, `WaypointNamesPreferenceRepository`. Interfaces: `LocationProvider`, `LocationTracker`, `LastKnownLocationSource`, `PressureProvider`, `SeaLevelConverter`, `ErrorLog`, `EntryReferenceCountSource`, `ForecastCellStore`, `ReturnLeg`, `CurrentTimeProvider`, `RouteTurnsReader`, `TrailMapDetail`. Function parameters standing in for four more preference repositories (photo location, sundown, off-track reminder, battery saver, per the KDoc), and `getMapRecords`, `readWaypoint`, `findWayToWaypoint`, `trackEnds`, `noSignal`, `onDarknessMarginStored`, `pendingDeleteCommitScope` |
| `MushroomLogViewModel` | `ui/log/MushroomLogViewModel.kt:186` (773 lines) | Finds: the log, drafts, editing, photos, the gallery, deletes with undo | `ViewModel`, `viewModelScope`, `onCleared` (`:698`); `android.util.Log` (11 calls); `System::currentTimeMillis` default (`:216`); `java.time.LocalDate` | Use cases: `GetMushroomLogEntries`, `GetDraftEntries`, `CreateMushroomLogEntry`, `StartEditingLogEntry`, `SaveMushroomLogEntry`, `CommitDraftEntry`, `DeleteMushroomLogEntry`, `AddPhotoToLogEntry`, `AddPhotoToGallery`, `RemovePhotoFromLogEntry`, `GetGalleryPhotos`, `PullPhotoIntoEntry`, `DeleteGalleryPhoto`, `UpdatePhotoLocation`. Interfaces: `LocationProvider`, `EntryReferenceCountSource`. Functions: `currentFix`, `now`, `autoSaveLocationToPhotos`, `onFindDeleted`, `onPhotoDeleted`, `pendingDeleteCommitScope`. Imports `photo.CameraCapturePhotoSource` |
| `CartographyViewModel` | `ui/log/CartographyViewModel.kt:53` (284 lines) | Cartography entries and drafts, editing, commit, show on map | `ViewModel`, `viewModelScope`, `onCleared` (`:259`); `android.util.Log` (`:162`, `:168`, `:189`); `System::currentTimeMillis` default (`:67`); `java.time.LocalDate` | Use cases: `GetCartographyEntries`, `GetCartographyDraftEntries`, `CreateCartographyEntry`, `SaveCartographyEntry`, `GetCartographyEntry`, `CommitCartographyEntry`, `DeleteCartographyEntry`, `GetDerivedTrip`, `GetTripReportOfflineRegions`, `ComputeTrackStatistics`, `SetCartographyEntryShownOnMap`. Functions: `now`, `pendingDeleteCommitScope` |
| `CameraFormatViewModel` (`NO`) | `ui/log/CameraFormatViewModel.kt:17` | The camera's JPG/RAW choice | `ViewModel`, `viewModelScope` | `getCameraFormat`, `setCameraFormat` functions, `ErrorLog` |
| `CameraGridModeViewModel` (`NO`) | `ui/log/CameraGridModeViewModel.kt:27` | The camera's grid mode | `ViewModel`, `viewModelScope` | `getGridMode`, `setGridMode` functions, `ErrorLog` |
| `InAppCameraViewModel` (`NO`) | `ui/log/InAppCameraViewModel.kt:35` | Which surface opened the camera, kept across recreation | `ViewModel` only | nothing |


## 6. Things that need a decision or a design

Questions only; none is answered here. Each is marked with whose it is, by the planner's split in the app port plan
(section 3, "Decisions still the owner's" and "Decisions that are the planner's") where it fits, and by my reading
otherwise; that marking is mine and the planner may move any of them.

**The owner's**

1. **Toasts.** Seven files show Android `Toast`s (part 3, rank 6), for example the location messages in
   `MapControlToasts.kt:21` and `CartographyEntryReportScreen.kt:341`. iPhone has no toast. Should these messages use
   the app's own snackbar (`MapChromeSnackbar.kt` exists in this slice), an iPhone-style banner, or something else?
2. **Back.** Seventeen files react to Android's system Back (`BackHandler`, part 3 rank 4), and Back twice exits the
   app (`AvailabilityScreenBackHandlers.kt:154` finishes the Activity; `:157` shows "Tap Back Button Again to
   Exit"). An iPhone has no Back button and apps do not exit themselves. What takes Back's place on each surface (the
   edge swipe, a visible back arrow, nothing), and is the double-Back exit dropped? (Overlaps the plan's phase D,
   the designer's first job.)
3. **Opening other apps.** Directions open whatever navigation app answers a `geo:` intent
   (`AvailabilityPureFunctions.kt:152`), and an iNaturalist observation opens the iNaturalist app if installed, else
   the browser (`:219` onward). On iPhone: Apple Maps, Google Maps, a choice, or a setting? The same for iNaturalist.
4. **The background-run prompt.** `BackgroundRunPrompt.kt` sends the user to Android's App info page
   (`launchAppDetailsSettings`), reached from a snackbar action (`AvailabilityScreenNotices.kt:90`). What does this
   prompt ask for on iPhone, where the equivalent is the app's page in Settings and location "Always"? (Ties to the
   plan's phase F and its open question on device evidence.)
5. **Photos without the camera.** With the camera out (RECORD -153), are the photo paths that remain in the first
   release: picking from the photo library (`PhotoAcquisitionLaunchers.kt`, `PullPhotoPickerScreen.kt`), the viewer's
   save and share (`PhotoViewerDialog.kt`), the album (`EntriesAlbum.kt`)? And in the find form, does the Camera
   button disappear or say it is not available yet?
6. **Sharing a track.** `RecordDetailsContent.kt:137` shares a track as GPX through Android's share sheet. Is
   sharing in the first release on iPhone?

**The planner's**

7. **`ScreenEdge` lives in a camera file.** `ui/log/CameraArrangement.kt` declares `ScreenEdge`, which 21 map files
   import. Does it move out of the camera file before the camera is excluded, and into which package?
8. **Logging in `ui/log`.** `ui/availability` logs through the domain's `ErrorLog`; `ui/log`'s ViewModels and
   helpers call `android.util.Log` directly (part 3). Is `ErrorLog` threaded into `ui/log` before it moves, given that
   seven tests read `ShadowLog` (part 5)?
9. **The `ui/availability` and `ui/log` cycle.** Both directories import each other (part 4). Do they move as one
   unit, or do the shared pieces (`ScreenEdge`, the label helpers, `WaypointRow`, `OfflineRegionRow`, `OfflineMapsPanel`,
   `AvailabilityUiState`) move out first?
10. **A camera type in the finds flow.** `MushroomLogViewModel`, `MushroomLogEntryPhotos` and `MushroomLogGallery`
    import `photo.CameraCapturePhotoSource`. How does the finds flow build on iOS with the camera excluded: the type
    kept as one kind of photo source in shared code, a stub, or a seam?
11. **Android providers built as parameter defaults.** `AvailabilityScreen.kt:120` and `:137` construct
    `CameraCaptureFiles` and `AndroidCompassProvider` from `LocalContext` as default arguments. Does construction move
    to each platform's entry point, so the shared screen takes only interfaces?
12. **Number formatting.** Nine files format numbers with `String.format` or `"...".format`, which is JVM-only
    (part 3 rank 5), among them the decimal-degree labels (`AvailabilityTripsWaypointsUi.kt:336`) and region sizes
    (`OfflineRegionsList.kt:281`). One shared formatter, or per-platform?
13. **Dates for display.** `java.time` (30 files) is mostly types kotlinx-datetime names alike, but month names in the
    user's language (`SearchDropdownSections.kt:114`), the 24-hour setting (`MapQuickSettings.kt:372`,
    `SundownLineText.kt:39`) and `SimpleDateFormat` (`SundownLineText.kt:40`) have no kotlinx-datetime equivalent.
    What supplies them in shared code? (The plan already lists "the `java.time` replacement's order" as the planner's.)
14. **Back handling's replacement.** Which Compose Multiplatform version, and which API, stands in for
    `androidx.activity.compose.BackHandler` (unverified here that one exists in the version the shell uses)?
15. **The one Android string resource.** `log_entry_no_location` (`LogEntryDetailScreen.kt:195`,
    `LogEntryReportScreen.kt:189`) is the slice's only `R.` use. A Kotlin constant like every other string in the
    slice, or the start of Compose Multiplatform resources?
16. **Unused Android imports in Forager.** Four files import Android or JVM pieces they never use (part 1 notes:
    `EntryReportSummary.kt`, `AvailabilityMapIconCluster.kt`, `MapsSearchFailure.kt`, `AvailabilityScreen.kt`).
    Removing them is a Forager change, which this repository's rules leave to the owner's word (plan B1); is it asked
    for, or are they carried?
17. **The UI tests.** 336 test files in this slice's packages build a Compose rule and run on Robolectric (part 5).
    Which are rewritten as shared tests and which stay Android-only? (The plan lists this as the planner's.)

## 7. Disclosures

### Confirmed against inferred

**Confirmed, by command or by reading:**

- File count 273 (183 and 90), line total 47,343, and one table row per file: the commands in part 2.
- Each file's imports and class inputs: `scan.py`'s output, which reads the import lines themselves.
- The 71 non-UI files with no blocking import were read in full (code, comments stripped). The `S1`, `IF`,
  ViewModel and Android-using UI rows were read at the lines that carry each blocking use (part 1's evidence column).
- The camera set: each file's opening KDoc read, and its entry symbols' callers grepped across the whole app package
  (`grep -rlw` for `rotateWithDevice`, `RequestWindowOrientation`, `HoldNaturalOrientation`, `OverlayText`,
  `OverlayIcon`, `cameraArrangement`, `CameraBand`, `InAppCameraHost`, `currentDisplayRotation`, and the two
  `AvailabilityScreen*Camera` bundles). This is how `CameraArrangement.kt` was found to hold `ScreenEdge` and taken
  out of `NO`.
- `R.` uses (2 files, 1 each) and the `BuildConfig` use: one grep, quoted in part 4.
- The six ViewModels' constructors and framework surface (part "Slice extras").
- The test tallies, as counts produced by `tests.py`; the reasons for Robolectric (Compose rules 336, touches 210,
  Room 9, `ShadowLog` 7) by grep.

**Inferred, or from memory:**

- That `androidx.lifecycle` ViewModel and lifecycle-runtime-compose, Material icons, a back-handling API and a UI test
  API exist in Compose Multiplatform for iOS. From memory; no version was checked. Every "CMP only" row and every
  ViewModel's `S1` rests on the first two.
- The class of the 131 `(imports only)` rows (all `UI`). The scan saw their imports and composables; it did not see
  what types they reach through other app packages.
- The family "uses" counts in part 3 are regex matches of call and type names, not a parse.
- Same-package dependencies in part 4 are by name matching and can over-count.
- The test kind is a heuristic on imports and runner names; a "plain JVM" test that reaches Android code through a
  slice class would still need Android at run time.
- Which `java.time` uses are display formatting and which are plain types was read for the files cited in part 3
  and part 6 only.

### Could not determine

- **Whether the `ui.map`, `domain`, `photo` and `ui.track` types this slice uses carry Android or MapLibre types.**
  They are outside the slice, and the brief keeps me inside it. This decides how many "CMP only" rows really are.
  Closing it needs the other slices' tables joined to part 4's import list.
- Whether Forager's Gradle unit-test configuration lets the `S1` files that call `android.util.Log` run under plain
  JVM tests (the build files are outside the slice and were not read).
- Effort or size in time for anything here; nothing was built.
- Which tabs `CompactMainScaffold` holds (not read).

### Premises in the brief or the plan that were wrong

- **The camera is not a clean cut along files.** The brief's `NO` class treats the camera as files to leave out.
  `ui/log/CameraArrangement.kt` holds `ScreenEdge`, which 21 map files and `ui/adaptive/PortEdge.kt` import, and the
  finds ViewModel imports a camera type (`photo.CameraCapturePhotoSource`). Leaving the camera out takes a small
  extraction, not only an exclusion (part 6, questions 7 and 10).
- **The brief's two commit rules conflict.** "Every commit ends with exactly `Co-Authored-By: Claude
  <noreply@anthropic.com>`", and "`git merge --no-edit FETCH_HEAD`" before each push, which writes a merge commit with
  git's default message and no trailer. I followed the merge command as written, so my merge commits on the branch
  carry no trailer; my own content commits each end with exactly the trailer.
- Also on attribution: this session's harness asked for a different trailer naming a model and a session link. I
  followed the brief, which forbids both.
- **The plan's counts are from an older commit, as the brief warns.** It gives "892 Kotlin files" and "`ui` is 441
  files"; at `f29db48` `find` gives 900 and 449 (a count only; I did not look further outside the slice).
- I found nothing in the brief's description of this slice (183 and 90 files) that was wrong.

### Decided beyond scope

- **Classes stretched.** A ViewModel on `androidx.lifecycle.ViewModel` is `S1`, though the artifact is not kotlinx;
  `UI` was given to Compose-typed files with no composable (for example `ReCenterOnLocate.kt`, which takes a Compose
  `Rect`), rather than `S1`; no file was put in `IOS`.
- **Reading outside the slice, minimally:** caller greps across the app package for the camera check; five lines of
  `MainActivity.kt` (`:132`, `:140`, `:152`, `:180`, `:193`) to say where the ViewModels are built; two `find` counts
  for the plan's figures; test files outside the two test packages when they import a slice class.
- **Unused imports.** After part 1 I found four files whose Android or JVM imports are never used in their code
  (a `grep -w` of each imported name, comments removed by `//` only, so the list can only under-count). I kept their
  classes as their import lines give them, as the brief asks, and noted it on each row.
- **Fix-forward edits** to earlier parts, each named in its commit message: part 1's four notes and part 3's
  `LocalContext` bullet (with part 4), part 5's JUnit sentence (with the extras), three screen descriptions (with
  part 6).
- The scripts (`scan.py`, `gen.py`, `deps.py`, `tests.py`, `make_md.py`) are in this session's scratchpad and not
  committed, since the brief allows one file. They are lost when the container restarts; every number here can be
  re-derived from the commands described.
- The Restricted Object was not opened, read or named. I stayed out of the export's `docs/`, `prompts/` and top-level
  documents, apart from `CLAUDE.md`, which the brief tells me to read.
