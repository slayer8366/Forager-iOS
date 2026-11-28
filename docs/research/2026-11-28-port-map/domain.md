# Port map: `domain` (read-only), 2026-11-28

Slice `domain` of the port map dispatched in `BRIEF.md` (this directory), under RECORD -216. Source: the export
`/home/user/forager-export-f29db48` (slayer8366/Forager `pre-main` at `f29db48`), directory
`app/src/main/java/com/zynergylabs/forager/app/domain/`, and its tests under `app/src/test`. Nothing in Forager was
changed, nothing was built.

## 1. Every Kotlin file in the slice

**How the table was made.** A script (`gen.py` then `md.py`, kept in the session scratchpad, not committed) walked every
`.kt` file under `domain/`, counted its lines, read its `import` lines, and ran a regex scan of its body (comments
removed) for JVM-only idioms that have no import line: `String.format` and `"%..".format`, `Math.*`,
`System.*`, `synchronized`, `.javaClass`, `Charsets`, `String.CASE_INSENSITIVE_ORDER`, inline `java.lang.` and
`java.io.`, `Dispatchers.IO`, `LinkedHashMap.removeEldestEntry`, and the `java.time` calls `plusDays`, `minusDays`,
`isAfter`, `isBefore`, `toEpochDay`, `atStartOfDay` on values whose type comes from another file. A file with none of
these is S0; with any, S1. Then 24 files were overridden by hand after reading them (the `note` column says why).

**The basis column.** `read`: the file was opened and its code read. `blocking lines read`: the lines that carry each
blocker were read (from `grep` output of every use), not the whole file. `(imports only)`: the class rests on the import
lines and the body scan above; the file was not opened. Every `(imports only)` row is S0.

**Families in the blocking column.** An import family (`java.time`, `java.io`, `java.util.UUID`, ...) or an idiom
from the body scan. `kotlin.*` and `kotlinx.*` (coroutines, serialization) count as common and are not listed;
`Dispatchers.IO` is listed separately because it is not in common code (see part 6). The number of uses per file is
in part 3's source data, not in this table.

| # | path (under `domain/`) | lines | class | blocking (from the file's imports and body) | note | basis |
|---|---|---|---|---|---|---|
| 1 | `AbandonedTrackSweepOnce.kt` | 59 | S0 | - | - | (imports only) |
| 2 | `AddPhotoToGalleryUseCase.kt` | 28 | S0 | - | - | (imports only) |
| 3 | `AddPhotoToLogEntryUseCase.kt` | 27 | S0 | - | - | (imports only) |
| 4 | `AlertAudibility.kt` | 52 | S0 | - | - | read |
| 5 | `AlertDelivery.kt` | 243 | S1 | java.lang.Math | - | blocking lines read |
| 6 | `AppThemePreferenceRepository.kt` | 33 | S0 | - | - | (imports only) |
| 7 | `AutoWaypointName.kt` | 32 | S1 | java.time, java.util.Locale | `DateTimeFormatter.ofPattern` with month names, `Locale.US`; needs a formatter that writes the same text | read |
| 8 | `BackBy.kt` | 92 | S1 | java.time | - | blocking lines read |
| 9 | `BackByWatch.kt` | 286 | S1 | synchronized | - | blocking lines read |
| 10 | `BackupSchedule.kt` | 178 | S1 | java.io, java.time | `BackupFiles`/`BackupTarget` use `InputStream`/`OutputStream`; `ZoneId.systemDefault()` defaults; `Instant` for the file name | read |
| 11 | `BarometricHeight.kt` | 189 | S0 | - | - | (imports only) |
| 12 | `BasemapPreferenceRepository.kt` | 23 | S0 | - | - | (imports only) |
| 13 | `BatterySaver.kt` | 54 | S0 | - | - | read |
| 14 | `CameraCapabilities.kt` | 402 | NO | - | the camera; the owner's ruling "Out of the first release (Recommended)", RECORD -153; plain Kotlin otherwise (S0 by imports); callers are `photo/CameraX*` | read |
| 15 | `CameraFormat.kt` | 107 | NO | java.lang.Math | the camera; the owner's ruling "Out of the first release (Recommended)", RECORD -153; S1 by imports (java.lang.Math) | read |
| 16 | `CameraGridModeRepository.kt` | 33 | NO | - | the camera; the owner's ruling "Out of the first release (Recommended)", RECORD -153; S0 by imports; callers are `ui/log` camera files | read |
| 17 | `CartographyEntryRepository.kt` | 45 | S0 | - | - | (imports only) |
| 18 | `CivilTwilight.kt` | 124 | S0 | - | - | (imports only) |
| 19 | `ClimbAllowance.kt` | 114 | S0 | - | - | (imports only) |
| 20 | `CommitCartographyEntryUseCase.kt` | 19 | S0 | - | - | (imports only) |
| 21 | `CommitDraftEntryUseCase.kt` | 21 | S0 | - | - | (imports only) |
| 22 | `CompassProvider.kt` | 76 | S0 | - | - | read |
| 23 | `CompassTrustJudge.kt` | 82 | S0 | - | - | (imports only) |
| 24 | `ComputeFruitingLagDistributionUseCase.kt` | 131 | S1 | java.time | no java.time import, but calls `isAfter` and `toEpochDay` on `LocalDate` values from the model; changes when the model's type does | read |
| 25 | `ComputeReturnToStartUseCase.kt` | 25 | S0 | - | - | (imports only) |
| 26 | `ComputeSundownCountdownUseCase.kt` | 97 | S0 | - | - | (imports only) |
| 27 | `ComputeTrackStatisticsUseCase.kt` | 116 | S0 | - | - | (imports only) |
| 28 | `ComputeTripWindowsUseCase.kt` | 213 | S1 | java.time | - | blocking lines read |
| 29 | `ComputeTrueHeadingUseCase.kt` | 83 | S0 | - | - | (imports only) |
| 30 | `CreateCartographyEntryUseCase.kt` | 25 | S1 | java.time, java.util.UUID | - | blocking lines read |
| 31 | `CreateMushroomLogEntryUseCase.kt` | 55 | S1 | java.time, java.util.UUID | - | blocking lines read |
| 32 | `CreateWaypointUseCase.kt` | 44 | S1 | java.util.UUID | - | blocking lines read |
| 33 | `CrowdedIconsPreferenceRepository.kt` | 34 | S0 | - | - | (imports only) |
| 34 | `CurrentTimeProvider.kt` | 29 | S1 | System.currentTimeMillis | the interface shares; `SystemCurrentTimeProvider` reads `System.currentTimeMillis()` - replace with the stdlib or kotlinx-datetime clock | read |
| 35 | `DecideSundownAlertUseCase.kt` | 90 | S0 | - | - | (imports only) |
| 36 | `DeclinationProvider.kt` | 36 | S0 | - | - | (imports only) |
| 37 | `DeleteCartographyEntryUseCase.kt` | 8 | S0 | - | - | (imports only) |
| 38 | `DeleteGalleryPhotoUseCase.kt` | 37 | S0 | - | - | (imports only) |
| 39 | `DeleteMushroomLogEntryUseCase.kt` | 23 | S0 | - | - | (imports only) |
| 40 | `DeletePlannedTripUseCase.kt` | 8 | S0 | - | - | (imports only) |
| 41 | `DeleteTrackUseCase.kt` | 54 | S0 | - | - | (imports only) |
| 42 | `DeleteWaypointUseCase.kt` | 8 | S0 | - | - | (imports only) |
| 43 | `DownloadPause.kt` | 83 | S0 | - | - | (imports only) |
| 44 | `EndAbandonedTracksUseCase.kt` | 134 | S0 | - | - | (imports only) |
| 45 | `EndTrackUseCase.kt` | 10 | S0 | - | - | (imports only) |
| 46 | `EntryContents.kt` | 238 | S1 | java.time | - | blocking lines read |
| 47 | `EntryMapFrame.kt` | 75 | S0 | - | - | (imports only) |
| 48 | `EntryReferenceCountSource.kt` | 94 | S0 | - | - | (imports only) |
| 49 | `EntryReport.kt` | 204 | S0 | - | - | (imports only) |
| 50 | `ErrorLog.kt` | 27 | S0 | - | - | read |
| 51 | `EstimateOfflineTileCount.kt` | 69 | S0 | - | - | (imports only) |
| 52 | `FindLinkedPhotos.kt` | 34 | S0 | - | - | (imports only) |
| 53 | `FixProvider.kt` | 39 | S0 | - | - | read |
| 54 | `ForagingWeatherGuidance.kt` | 67 | S0 | - | - | (imports only) |
| 55 | `ForecastCells.kt` | 244 | S1 | java.lang.Math, java.time | - | blocking lines read |
| 56 | `FruitingPatternAssumptions.kt` | 95 | S0 | - | - | (imports only) |
| 57 | `GeoDistance.kt` | 193 | S1 | java.lang.Math | - | blocking lines read |
| 58 | `GetAvailabilityUseCase.kt` | 76 | S0 | - | - | (imports only) |
| 59 | `GetCartographyDraftEntriesUseCase.kt` | 12 | S0 | - | - | (imports only) |
| 60 | `GetCartographyEntriesUseCase.kt` | 33 | S0 | - | - | (imports only) |
| 61 | `GetCartographyEntryMapDataUseCase.kt` | 198 | S0 | - | - | (imports only) |
| 62 | `GetCartographyEntryOfflineRegionUseCase.kt` | 44 | S0 | - | - | (imports only) |
| 63 | `GetCartographyEntryUseCase.kt` | 10 | S0 | - | - | (imports only) |
| 64 | `GetConditionsUseCase.kt` | 17 | S0 | - | - | (imports only) |
| 65 | `GetDerivedTripUseCase.kt` | 59 | S1 | java.time | - | blocking lines read |
| 66 | `GetDraftEntriesUseCase.kt` | 29 | S0 | - | - | (imports only) |
| 67 | `GetGalleryPhotosUseCase.kt` | 15 | S0 | - | - | (imports only) |
| 68 | `GetJournalEntryHighlightsUseCase.kt` | 102 | S1 | java.time | - | blocking lines read |
| 69 | `GetMapRecordsUseCase.kt` | 120 | S0 | - | - | (imports only) |
| 70 | `GetMushroomLogEntriesUseCase.kt` | 26 | S0 | - | - | (imports only) |
| 71 | `GetPlannedTripsUseCase.kt` | 32 | S1 | String.CASE_INSENSITIVE_ORDER, java.time | - | blocking lines read |
| 72 | `GetRecentSearchesUseCase.kt` | 15 | S0 | - | - | (imports only) |
| 73 | `GetSeasonalPatternUseCase.kt` | 60 | S1 | java.time | no java.time import, but calls `minusDays` on a `LocalDate` from the model; changes when the model's type does | read |
| 74 | `GetSightingsUseCase.kt` | 22 | S0 | - | - | (imports only) |
| 75 | `GetTodaysForecastUseCase.kt` | 26 | S0 | - | - | (imports only) |
| 76 | `GetTrackOriginWaypointUseCase.kt` | 26 | S0 | - | - | (imports only) |
| 77 | `GetTracksUseCase.kt` | 10 | S0 | - | - | (imports only) |
| 78 | `GetTripReportOfflineRegionsUseCase.kt` | 37 | S0 | - | - | (imports only) |
| 79 | `GetTripWindowsUseCase.kt` | 24 | S0 | - | - | (imports only) |
| 80 | `GetWaypointsUseCase.kt` | 10 | S0 | - | - | (imports only) |
| 81 | `GpxCodec.kt` | 301 | IF | JDK XML, java.time, java.util.UUID | encode is string-built and shares; decode uses the JDK DOM parser (`decode`, DocumentBuilderFactory) - an XML reader behind an owned interface, or a multiplatform XML library | read |
| 82 | `GpxImportReader.kt` | 205 | IF | Charsets, JDK XML, java.io, java.time | JDK DOM parser with its entity and doctype guards (`read`, `declaresDoctype`); the guards must be reproduced by whatever parser iOS uses; `parseGpxTime` is S1 (java.time) | read |
| 83 | `GpxSeaLevel.kt` | 28 | S0 | - | - | (imports only) |
| 84 | `GroundHeight.kt` | 47 | S0 | - | - | (imports only) |
| 85 | `HeadingSmoother.kt` | 56 | S1 | java.lang.Math | - | blocking lines read |
| 86 | `HistoricalWeatherProvider.kt` | 34 | S1 | java.time | - | blocking lines read |
| 87 | `ImportGpxUseCase.kt` | 172 | S1 | java.lang.Math, java.util.UUID | - | blocking lines read |
| 88 | `JournalBackup.kt` | 57 | S1 | java.io | the backup interface takes `InputStream`/`OutputStream`; needs a stream type both platforms have | read |
| 89 | `KeptLiveHeight.kt` | 110 | S0 | - | - | (imports only) |
| 90 | `KeptTrackPathRepository.kt` | 23 | S0 | - | - | (imports only) |
| 91 | `LastKnownLocationSource.kt` | 19 | S0 | - | - | (imports only) |
| 92 | `LevelProvider.kt` | 24 | NO | - | the camera; the owner's ruling "Out of the first release (Recommended)", RECORD -153; S0 by imports; inferred camera-only from its callers (`sensor/AndroidLevelProvider.kt`, `ui/log/InAppCamera*`, `ui/log/LevelLine.kt`) | read |
| 93 | `LiveFixGate.kt` | 85 | S0 | - | - | (imports only) |
| 94 | `LiveHeight.kt` | 232 | S0 | - | - | (imports only) |
| 95 | `LocalDayRange.kt` | 68 | S1 | java.time | - | blocking lines read |
| 96 | `LocationProvider.kt` | 22 | S0 | - | - | read |
| 97 | `LocationSampler.kt` | 49 | S0 | - | - | (imports only) |
| 98 | `LocationTracker.kt` | 96 | S0 | - | - | read |
| 99 | `MapIconClusterPlacementRepository.kt` | 45 | S0 | - | - | (imports only) |
| 100 | `MapLayerPreferencesRepository.kt` | 42 | S0 | - | - | (imports only) |
| 101 | `MapPreferencesRepository.kt` | 62 | S0 | - | - | (imports only) |
| 102 | `MgrsConverter.kt` | 62 | IF | String.format, mil.nga MGRS | wraps the Java library mil.nga mgrs (`convert`); the latitude guard and formatting share, the conversion goes behind an interface or is ported | read |
| 103 | `MovingPace.kt` | 299 | S0 | - | - | (imports only) |
| 104 | `MushroomLogRepository.kt` | 106 | S0 | - | - | (imports only) |
| 105 | `MushroomRepository.kt` | 45 | S0 | - | - | (imports only) |
| 106 | `NavigationReadout.kt` | 117 | S0 | - | - | (imports only) |
| 107 | `NavigationWords.kt` | 106 | S0 | - | - | (imports only) |
| 108 | `NetworkProviderFix.kt` | 133 | S0 | - | - | read |
| 109 | `NetworkSignal.kt` | 62 | S0 | - | - | read |
| 110 | `NormalizeSearchName.kt` | 32 | IF | java.text | `java.text.Normalizer` NFD decomposition; the regex steps share; the decomposition goes behind an interface (iOS has its own Unicode normalisation) | read |
| 111 | `OffTrackJudge.kt` | 139 | S0 | - | - | (imports only) |
| 112 | `OffTrackReminder.kt` | 114 | S0 | - | - | (imports only) |
| 113 | `OfflineMapRepository.kt` | 294 | S0 | - | - | (imports only) |
| 114 | `OfflineRegionDayIndex.kt` | 54 | S0 | - | - | (imports only) |
| 115 | `OfflineRegionStaleness.kt` | 27 | S1 | java.util.concurrent | `TimeUnit.DAYS.toMillis` only | read |
| 116 | `OfflineTileBudget.kt` | 23 | S0 | - | - | (imports only) |
| 117 | `OfflineTileMembership.kt` | 43 | S0 | - | - | (imports only) |
| 118 | `PathHome.kt` | 188 | S0 | - | - | (imports only) |
| 119 | `PendingDelete.kt` | 88 | S0 | - | - | read |
| 120 | `PhotoLocationPreferenceRepository.kt` | 40 | S0 | - | - | (imports only) |
| 121 | `PhotoStore.kt` | 23 | S0 | - | - | read |
| 122 | `PlannedTripRepository.kt` | 21 | S0 | - | - | (imports only) |
| 123 | `PredictAvailabilityUseCase.kt` | 36 | S0 | - | - | (imports only) |
| 124 | `PressureProvider.kt` | 43 | S0 | - | - | (imports only) |
| 125 | `PullPhotoIntoEntryUseCase.kt` | 26 | S0 | - | - | (imports only) |
| 126 | `RawFrameMapping.kt` | 214 | NO | - | the camera; the owner's ruling "Out of the first release (Recommended)", RECORD -153; S0 by imports; caller is `photo/CameraXCaptureSession.kt` | read |
| 127 | `RecordTrackPointsUseCase.kt` | 17 | S0 | - | - | (imports only) |
| 128 | `RecordingHalts.kt` | 33 | S0 | - | - | (imports only) |
| 129 | `RecordingKeptTail.kt` | 76 | S0 | - | - | (imports only) |
| 130 | `RemovePhotoFromLogEntryUseCase.kt` | 28 | S0 | - | - | (imports only) |
| 131 | `ReturnWalkingTime.kt` | 152 | S0 | - | - | (imports only) |
| 132 | `ReturnWatch.kt` | 398 | S1 | synchronized | - | blocking lines read |
| 133 | `RouteHome.kt` | 191 | S0 | - | - | (imports only) |
| 134 | `RouteLine.kt` | 68 | S0 | - | - | (imports only) |
| 135 | `RouteLookahead.kt` | 44 | S0 | - | - | (imports only) |
| 136 | `SaveCartographyEntryUseCase.kt` | 35 | S0 | - | - | (imports only) |
| 137 | `SaveMushroomLogEntryUseCase.kt` | 15 | S0 | - | - | (imports only) |
| 138 | `SavePlannedTripUseCase.kt` | 38 | S1 | java.time, java.util.UUID | - | blocking lines read |
| 139 | `ScheduledBackupNotice.kt` | 59 | S0 | - | - | (imports only) |
| 140 | `SeaLevelHeight.kt` | 48 | S0 | - | - | (imports only) |
| 141 | `SeaLevelLabels.kt` | 63 | S0 | - | - | (imports only) |
| 142 | `SearchCacheRepository.kt` | 69 | S0 | - | - | (imports only) |
| 143 | `SearchTaxaUseCase.kt` | 22 | S0 | - | - | (imports only) |
| 144 | `SetCartographyEntryShownOnMapUseCase.kt` | 13 | S0 | - | - | (imports only) |
| 145 | `SettingsResetNotice.kt` | 46 | S0 | - | - | (imports only) |
| 146 | `ShortRecording.kt` | 33 | S0 | - | - | (imports only) |
| 147 | `ShownPosition.kt` | 83 | S0 | - | - | (imports only) |
| 148 | `SlippyMapTile.kt` | 45 | S1 | java.lang.Math | - | blocking lines read |
| 149 | `SoilMoistureScale.kt` | 34 | S0 | - | - | (imports only) |
| 150 | `StartEditingLogEntryUseCase.kt` | 32 | S1 | java.util.UUID | - | blocking lines read |
| 151 | `StartTrackUseCase.kt` | 30 | S1 | java.util.UUID | - | blocking lines read |
| 152 | `SunCrossing.kt` | 176 | S0 | - | - | (imports only) |
| 153 | `SundownLine.kt` | 168 | S0 | - | - | (imports only) |
| 154 | `SundownPreferencesRepository.kt` | 62 | S0 | - | - | (imports only) |
| 155 | `SundownWatch.kt` | 482 | S1 | synchronized | - | blocking lines read |
| 156 | `TaxonSearchRepository.kt` | 17 | S0 | - | - | (imports only) |
| 157 | `TileRetryPolicy.kt` | 115 | S1 | java.util.concurrent | `AtomicInteger` in `TileHoldGate` (atomicfu or a lock) | read |
| 158 | `TrackEnds.kt` | 34 | S0 | - | - | (imports only) |
| 159 | `TrackHeights.kt` | 80 | S0 | - | - | (imports only) |
| 160 | `TrackMovingSpeed.kt` | 18 | S0 | - | - | (imports only) |
| 161 | `TrackPathCodec.kt` | 44 | S1 | java.nio | `ByteBuffer` big-endian doubles; the byte layout is what Room stores, so a replacement must write the same bytes | read |
| 162 | `TrackRepository.kt` | 81 | S0 | - | - | (imports only) |
| 163 | `TrackSelfJoin.kt` | 200 | S1 | java.util.PriorityQueue | - | blocking lines read |
| 164 | `TripDownloadArea.kt` | 79 | S0 | - | - | (imports only) |
| 165 | `TripNavigation.kt` | 54 | S0 | - | - | (imports only) |
| 166 | `TripPlanningWeatherProvider.kt` | 28 | S0 | - | - | (imports only) |
| 167 | `UnitSystemPreferenceRepository.kt` | 19 | S0 | - | - | (imports only) |
| 168 | `UpdatePhotoLocationUseCase.kt` | 17 | S0 | - | - | (imports only) |
| 169 | `WakeUpAlarms.kt` | 25 | S0 | - | - | read |
| 170 | `WayHomeOnCourse.kt` | 124 | S0 | - | - | (imports only) |
| 171 | `WaypointNamesPreferenceRepository.kt` | 15 | S0 | - | - | (imports only) |
| 172 | `WaypointNavigation.kt` | 102 | S0 | - | - | (imports only) |
| 173 | `WaypointRepository.kt` | 43 | S0 | - | - | (imports only) |
| 174 | `WeatherProvider.kt` | 14 | S0 | - | - | (imports only) |
| 175 | `dropoff/AccessWayMouths.kt` | 123 | S1 | java.lang.Math, java.util.PriorityQueue | - | blocking lines read |
| 176 | `dropoff/LegGates.kt` | 85 | S0 | - | - | (imports only) |
| 177 | `dropoff/LegGeometry.kt` | 83 | S0 | - | - | (imports only) |
| 178 | `dropoff/StreetDropOff.kt` | 119 | S0 | - | - | (imports only) |
| 179 | `mapdata/BarrierMark.kt` | 30 | S0 | - | - | (imports only) |
| 180 | `mapdata/DetailTileCover.kt` | 39 | S0 | - | - | (imports only) |
| 181 | `mapdata/DropOffMap.kt` | 62 | S0 | - | - | (imports only) |
| 182 | `mapdata/DropOffTileCover.kt` | 34 | S0 | - | - | (imports only) |
| 183 | `mapdata/LayeredOfflineBasemap.kt` | 43 | S0 | - | - | (imports only) |
| 184 | `mapdata/MapFeatures.kt` | 116 | S1 | java.lang.Math | - | blocking lines read |
| 185 | `mapdata/MvtDecoder.kt` | 230 | S1 | java.lang.Float/Double bits | - | blocking lines read |
| 186 | `mapdata/NearbyMapData.kt` | 150 | S0 | - | - | (imports only) |
| 187 | `mapdata/StoredTiles.kt` | 74 | IF | java.io, java.util.zip | zlib inflate and gunzip (`inflate`, `gunzip`); `basemapSource` shares as it is (kotlinx.serialization) | read |
| 188 | `mapdata/TileDetail.kt` | 65 | S0 | - | - | (imports only) |
| 189 | `mapdata/TrailMapDetail.kt` | 42 | S0 | - | - | (imports only) |
| 190 | `mapdata/TrailMapDetailLimits.kt` | 44 | S0 | - | - | (imports only) |
| 191 | `model/AppThemeMode.kt` | 17 | S0 | - | - | (imports only) |
| 192 | `model/ApproximateDistance.kt` | 59 | S1 | String.format | - | blocking lines read |
| 193 | `model/AvailabilityForecast.kt` | 22 | S0 | - | - | (imports only) |
| 194 | `model/CapSection.kt` | 66 | S0 | - | - | (imports only) |
| 195 | `model/CartographyEntry.kt` | 155 | S1 | java.time | - | blocking lines read |
| 196 | `model/ConditionsSummary.kt` | 28 | S1 | java.time | - | blocking lines read |
| 197 | `model/ContextFleshSection.kt` | 34 | S0 | - | - | (imports only) |
| 198 | `model/DerivedTrip.kt` | 25 | S1 | java.time | - | blocking lines read |
| 199 | `model/DistanceUnit.kt` | 157 | S1 | String.format, java.util.Locale | - | blocking lines read |
| 200 | `model/Feature.kt` | 22 | S0 | - | - | (imports only) |
| 201 | `model/FruitingLagDistribution.kt` | 88 | S0 | - | - | (imports only) |
| 202 | `model/GalleryPhoto.kt` | 20 | S0 | - | - | (imports only) |
| 203 | `model/GeoBoundingBox.kt` | 19 | S0 | - | - | (imports only) |
| 204 | `model/GpxDocument.kt` | 32 | S0 | - | - | (imports only) |
| 205 | `model/HostSubstrateSection.kt` | 51 | S0 | - | - | (imports only) |
| 206 | `model/HymenophoreSection.kt` | 54 | S0 | - | - | (imports only) |
| 207 | `model/LatLng.kt` | 13 | S0 | - | - | (imports only) |
| 208 | `model/LogPhoto.kt` | 46 | S0 | - | - | (imports only) |
| 209 | `model/LogSyncState.kt` | 21 | S1 | java.time | - | blocking lines read |
| 210 | `model/MgrsCoordinate.kt` | 24 | S0 | - | - | (imports only) |
| 211 | `model/MushroomLogEntry.kt` | 113 | S1 | java.time | - | blocking lines read |
| 212 | `model/Observed.kt` | 24 | S0 | - | - | (imports only) |
| 213 | `model/PhotoSource.kt` | 46 | S0 | - | - | (imports only) |
| 214 | `model/PlannedTrip.kt` | 36 | S1 | java.time | - | blocking lines read |
| 215 | `model/RecordGeometry.kt` | 25 | S0 | - | - | (imports only) |
| 216 | `model/Region.kt` | 21 | S0 | - | - | (imports only) |
| 217 | `model/ReturnToStartInfo.kt` | 60 | S0 | - | - | (imports only) |
| 218 | `model/Sighting.kt` | 29 | S1 | java.time | - | blocking lines read |
| 219 | `model/SightingsPage.kt` | 22 | S0 | - | - | (imports only) |
| 220 | `model/SpeciesObservationCount.kt` | 12 | S0 | - | - | (imports only) |
| 221 | `model/SpeedFormat.kt` | 19 | S1 | String.format, java.util.Locale | - | blocking lines read |
| 222 | `model/SporePrintSection.kt` | 52 | S1 | java.time | - | blocking lines read |
| 223 | `model/StipeSection.kt` | 53 | S0 | - | - | (imports only) |
| 224 | `model/SundownCountdown.kt` | 78 | S0 | - | - | (imports only) |
| 225 | `model/TaxonFilter.kt` | 72 | S0 | - | - | (imports only) |
| 226 | `model/TaxonSearchResult.kt` | 16 | S0 | - | - | (imports only) |
| 227 | `model/TimeSpanFormat.kt` | 23 | S0 | - | - | (imports only) |
| 228 | `model/Track.kt` | 57 | S0 | - | - | (imports only) |
| 229 | `model/TrackPoint.kt` | 39 | S0 | - | - | (imports only) |
| 230 | `model/TrackPointRecord.kt` | 33 | S0 | - | - | (imports only) |
| 231 | `model/TrackRecordingMode.kt` | 30 | S0 | - | - | (imports only) |
| 232 | `model/TrackStatistics.kt` | 40 | S0 | - | - | (imports only) |
| 233 | `model/TripWindow.kt` | 112 | S1 | java.time | - | blocking lines read |
| 234 | `model/UnitSystem.kt` | 118 | S1 | String.format, java.util.Locale | - | blocking lines read |
| 235 | `model/VeilSection.kt` | 31 | S0 | - | - | (imports only) |
| 236 | `model/Waypoint.kt` | 33 | S0 | - | - | (imports only) |
| 237 | `model/WaypointDesignation.kt` | 23 | S0 | - | - | (imports only) |
| 238 | `model/WeatherSeries.kt` | 94 | S1 | java.time | - | blocking lines read |
| 239 | `nextturn/HeldRouteTurns.kt` | 33 | S1 | java.io | - | blocking lines read |
| 240 | `nextturn/NextTurn.kt` | 82 | S0 | - | - | (imports only) |
| 241 | `nextturn/NextTurnAhead.kt` | 107 | S0 | - | - | (imports only) |
| 242 | `nextturn/NextTurnArrow.kt` | 45 | S0 | - | - | (imports only) |
| 243 | `nextturn/NextTurnWayOf.kt` | 20 | S0 | - | - | (imports only) |
| 244 | `nextturn/NextTurnWords.kt` | 83 | S0 | - | - | (imports only) |
| 245 | `nextturn/PathsPassed.kt` | 18 | S0 | - | - | (imports only) |
| 246 | `nextturn/RouteTurns.kt` | 186 | S1 | java.io, javaClass | - | blocking lines read |
| 247 | `nextturn/RouteTurnsLog.kt` | 64 | S1 | java.io, javaClass | - | blocking lines read |
| 248 | `nextturn/RouteTurnsLogLine.kt` | 82 | S1 | java.lang.Math | - | blocking lines read |
| 249 | `nextturn/RouteTurnsReader.kt` | 59 | S1 | java.io, javaClass | - | blocking lines read |
| 250 | `nextturn/RouteWaysAlong.kt` | 63 | S1 | java.io | - | blocking lines read |
| 251 | `nextturn/TurnRule.kt` | 132 | S0 | - | - | (imports only) |
| 252 | `nextturn/WayBranches.kt` | 107 | S0 | - | - | (imports only) |
| 253 | `raw/DngContract.kt` | 70 | NO | java.io.File (inline) | the camera; the owner's ruling "Out of the first release (Recommended)", RECORD -153; S1 by imports (`java.io.File` inline in `DngWriter.write`) | read |
| 254 | `referencetrails/ReferenceTrailRecord.kt` | 176 | S0 | - | - | (imports only) |
| 255 | `relief/ReliefGroundHeightSource.kt` | 227 | S1 | Dispatchers.IO, LinkedHashMap.removeEldestEntry, java.lang.Math | `Dispatchers.IO` default parameter; an LRU built by overriding `LinkedHashMap.removeEldestEntry` (JVM only); `Math.toRadians`, `Math.floorMod` | read |
| 256 | `route/PlotRouteUseCase.kt` | 149 | S1 | javaClass | - | blocking lines read |
| 257 | `route/PlottedRoute.kt` | 138 | S0 | - | - | (imports only) |
| 258 | `route/RouteCardBackOrder.kt` | 43 | S0 | - | - | (imports only) |
| 259 | `route/RouteElevation.kt` | 10 | S0 | - | - | (imports only) |
| 260 | `route/RouteFrame.kt` | 26 | S0 | - | - | (imports only) |
| 261 | `route/RouteLegElevation.kt` | 38 | S0 | - | - | (imports only) |
| 262 | `route/RoutePlotDraft.kt` | 46 | S0 | - | - | (imports only) |
| 263 | `route/RouteStopNavigateTarget.kt` | 40 | S0 | - | - | (imports only) |
| 264 | `route/RouteStopOf.kt` | 17 | S0 | - | - | (imports only) |
| 265 | `route/SavePlottedRouteUseCase.kt` | 27 | S1 | java.time, java.util.UUID | - | blocking lines read |
| 266 | `routedata/FindRouteDataForPointUseCase.kt` | 58 | S1 | java.io | - | blocking lines read |
| 267 | `routedata/FindRouteDataForPoints.kt` | 71 | S1 | java.io | - | blocking lines read |
| 268 | `routedata/RegionRouteData.kt` | 193 | S1 | java.io, java.lang.Math | - | read |
| 269 | `routing/RouteWays.kt` | 24 | S1 | java.io | `java.io.File` as the route-data folder handle in the interface | read |
| 270 | `routing/TrailEngine.kt` | 23 | S0 | - | - | (imports only) |
| 271 | `routing/TrailRouter.kt` | 92 | S1 | java.io | `java.io.File` as the route-data folder handle in the interface; domain only passes it on | read |
| 272 | `routing/TrailSnapper.kt` | 48 | S1 | java.io | `java.io.File` as the route-data folder handle in the interface | read |
| 273 | `wayhome/FindWayHomeUseCase.kt` | 240 | S1 | java.io, javaClass | - | blocking lines read |
| 274 | `wayhome/TrailJoins.kt` | 99 | S1 | java.io | - | blocking lines read |
| 275 | `wayhome/WayHome.kt` | 186 | S1 | java.io | - | blocking lines read |
| 276 | `wayhome/WayHomeAhead.kt` | 87 | S0 | - | - | (imports only) |
| 277 | `wayhome/WayHomeHeights.kt` | 185 | S0 | - | - | (imports only) |
| 278 | `wayhome/WayHomeKeptPoints.kt` | 75 | S0 | - | - | (imports only) |
| 279 | `wayhome/WayHomeOffTrail.kt` | 108 | S0 | - | - | (imports only) |
| 280 | `wayhome/WayHomeProgress.kt` | 258 | S0 | - | - | (imports only) |
| 281 | `wayhome/WayHomeWatch.kt` | 319 | S1 | synchronized | - | blocking lines read |
| 282 | `wayto/FindWayToWaypointUseCase.kt` | 195 | S1 | java.io, javaClass | - | blocking lines read |
| 283 | `wayto/WayToEnds.kt` | 300 | S1 | java.io | - | blocking lines read |
| 284 | `wayto/WayToEndsRecord.kt` | 93 | S1 | String.format, java.util.Locale | - | blocking lines read |
| 285 | `wayto/WayToRetry.kt` | 85 | S0 | - | - | (imports only) |
| 286 | `wayto/WayToStray.kt` | 49 | S0 | - | - | (imports only) |
| 287 | `wayto/WayToTripNotes.kt` | 19 | S0 | - | - | (imports only) |
| 288 | `wayto/WayToWaypoint.kt` | 95 | S1 | java.io | - | blocking lines read |

## 2. Totals

**The count check.** `find app/src/main/java/com/zynergylabs/forager/app/domain -name '*.kt' | wc -l` in the export
printed **288**. The table in part 1 has **288** rows (`grep -c '^| [0-9]'` on part 1 alone printed 288). They match.
The brief's figure of 288 matches too. Lines: 22,418 in all (`find ... | xargs cat | wc -l`).

By class:

| class | files | lines |
|---|---|---|
| S0 | 204 | 12450 |
| S1 | 73 | 8444 |
| IF | 5 | 674 |
| IOS | 0 | 0 |
| UI | 0 | 0 |
| NO | 6 | 850 |
| all | 288 | 22418 |

`UI` does not occur: no file in the slice imports `android.*`, `androidx.*` or Compose (`grep -rlE '^import
(android|androidx)\.'` over the slice printed nothing). `IOS` does not occur either: the slice wraps no Android API
itself; every platform part (compass, location, pressure, alarms, alert audibility, backup files, the photo store) is
already an interface declared in `domain/` with its Android implementation in another package (for example
`AlertAudibility.kt:23` names `alert.AndroidAlertAudibility`; `OffTrackReminder.kt:52` names
`alert.AndroidBackgroundRunCheck`). Those interface files are S0 here; their Android implementations are other slices'
`IOS` rows.

By directory (`(root)` is the `domain` package itself):

| directory | files | lines | S0 | S1 | IF | IOS | UI | NO |
|---|---|---|---|---|---|---|---|---|
| `(root)` | 174 | 13825 | 132 | 33 | 4 | 0 | 0 | 5 |
| `dropoff` | 4 | 410 | 3 | 1 | 0 | 0 | 0 | 0 |
| `mapdata` | 12 | 929 | 9 | 2 | 1 | 0 | 0 | 0 |
| `model` | 48 | 2264 | 34 | 14 | 0 | 0 | 0 | 0 |
| `nextturn` | 14 | 1081 | 8 | 6 | 0 | 0 | 0 | 0 |
| `raw` | 1 | 70 | 0 | 0 | 0 | 0 | 0 | 1 |
| `referencetrails` | 1 | 176 | 1 | 0 | 0 | 0 | 0 | 0 |
| `relief` | 1 | 227 | 0 | 1 | 0 | 0 | 0 | 0 |
| `route` | 10 | 534 | 8 | 2 | 0 | 0 | 0 | 0 |
| `routedata` | 3 | 322 | 0 | 3 | 0 | 0 | 0 | 0 |
| `routing` | 4 | 187 | 1 | 3 | 0 | 0 | 0 | 0 |
| `wayhome` | 9 | 1557 | 5 | 4 | 0 | 0 | 0 | 0 |
| `wayto` | 7 | 836 | 3 | 4 | 0 | 0 | 0 | 0 |

## 3. Blockers ranked

Each family, the number of files in the slice that use it, and the three files that use it most. "Uses" counts the
imported simple name (or the idiom's regex) in the file's body with comments removed; ties are in the script's order.
`java.time` includes the two files that use it with no import (part 1, notes). Families from imports and idioms
from the body scan are ranked together, because both stop a file from compiling in common code.

| rank | family | files | the three files that use it most (uses) |
|---|---|---|---|
| 1 | java.time | 29 | `ForecastCells.kt` (14), `model/TripWindow.kt` (10), `ComputeTripWindowsUseCase.kt` (6) |
| 2 | java.io | 21 | `wayto/WayToEnds.kt` (5), `BackupSchedule.kt` (3), `mapdata/StoredTiles.kt` (3) |
| 3 | java.lang.Math | 12 | `GeoDistance.kt` (19), `routedata/RegionRouteData.kt` (4), `ForecastCells.kt` (2) |
| 4 | java.util.UUID | 9 | `GpxCodec.kt` (2), `StartTrackUseCase.kt` (1), `CreateWaypointUseCase.kt` (1) |
| 5 | String.format | 6 | `model/UnitSystem.kt` (4), `model/DistanceUnit.kt` (4), `MgrsConverter.kt` (2) |
| 6 | javaClass | 6 | `route/PlotRouteUseCase.kt` (2), `wayto/FindWayToWaypointUseCase.kt` (2), `nextturn/RouteTurnsLog.kt` (2) |
| 7 | java.util.Locale | 5 | `model/UnitSystem.kt` (4), `AutoWaypointName.kt` (2), `model/SpeedFormat.kt` (2) |
| 8 | synchronized | 4 | `SundownWatch.kt` (12), `BackByWatch.kt` (10), `wayhome/WayHomeWatch.kt` (9) |
| 9 | JDK XML | 2 | `GpxCodec.kt` (13), `GpxImportReader.kt` (11) |
| 10 | java.util.PriorityQueue | 2 | `TrackSelfJoin.kt` (1), `dropoff/AccessWayMouths.kt` (1) |
| 11 | java.util.concurrent | 2 | `OfflineRegionStaleness.kt` (1), `TileRetryPolicy.kt` (1) |
| 12 | Charsets | 1 | `GpxImportReader.kt` (1) |
| 13 | Dispatchers.IO | 1 | `relief/ReliefGroundHeightSource.kt` (1) |
| 14 | LinkedHashMap.removeEldestEntry | 1 | `relief/ReliefGroundHeightSource.kt` (1) |
| 15 | String.CASE_INSENSITIVE_ORDER | 1 | `GetPlannedTripsUseCase.kt` (1) |
| 16 | System.currentTimeMillis | 1 | `CurrentTimeProvider.kt` (1) |
| 17 | java.io.File (inline) | 1 | `raw/DngContract.kt` (1) |
| 18 | java.lang.Float/Double bits | 1 | `mapdata/MvtDecoder.kt` (2) |
| 19 | java.nio | 1 | `TrackPathCodec.kt` (2) |
| 20 | java.text | 1 | `NormalizeSearchName.kt` (2) |
| 21 | java.util.zip | 1 | `mapdata/StoredTiles.kt` (3) |
| 22 | mil.nga MGRS | 1 | `MgrsConverter.kt` (3) |

**What each needs, as far as it was read** (inferred from the code, not built or tried):

- `java.time` (29): `LocalDate` arithmetic and comparison, `Instant` from and to epoch millis, `ZoneId.systemDefault()`
  as default parameters (`LocalDayRange.kt:57`, `GetDerivedTripUseCase.kt:38`, `BackupSchedule.kt:87`, `:113`),
  `ZonedDateTime.of` on a chosen clock time (`BackBy.kt:35`), ISO week start by `TemporalAdjusters.previousOrSame`
  (`ForecastCells.kt:244`), ISO parse with fallbacks (`GpxImportReader.kt:132`-`:136`), and one `DateTimeFormatter`
  with English month names (`AutoWaypointName.kt`). The model types carry `java.time` fields (10 files in `model/`: 9 `LocalDate`, 1 `Instant`), so
  they and their readers change together.
- `java.io` (21): 17 files use `java.io.File` only as an opaque handle for the route-data folder, passed through to
  `TrailRouter`, `TrailSnapper` and `RouteWays` (`routing/`); a search for `File` methods (`exists`, `listFiles`,
  `readBytes`, `path`, `name`, ...) in those 17 files found none called on a `File`. The other 4 are the backup
  streams (`JournalBackup.kt`, `BackupSchedule.kt`), zlib (`mapdata/StoredTiles.kt`) and the GPX byte stream
  (`GpxImportReader.kt`).
- `java.lang.Math` (12): `toRadians`, `toDegrees`, `floorDiv`, `floorMod`, `hypot`, `round`, `floor`, `PI`. Each has
  a common `kotlin.math` or stdlib form except `toRadians`/`toDegrees`, which are one-line functions.
- `java.util.UUID` (9): `UUID.randomUUID().toString()` only.
- `String.format` (6) and `java.util.Locale` (5): `%.1f`, `%05d` and similar with `Locale.US` or `Locale.ROOT`, in the
  unit formatters (`model/UnitSystem.kt`, `model/DistanceUnit.kt`, `model/SpeedFormat.kt`,
  `model/ApproximateDistance.kt`), `MgrsConverter.kt` and `wayto/WayToEndsRecord.kt`. `Locale` is used for nothing
  else in the slice. Common Kotlin has no `String.format`.
- `synchronized` (4): the four watches that hold recording state for the safety alerts (`SundownWatch.kt`,
  `BackByWatch.kt`, `wayhome/WayHomeWatch.kt`, `ReturnWatch.kt`), each around a private `lock`.
- `javaClass` (6): `.javaClass.simpleName` in log text; `::class.simpleName` is common.
- The rest are one file each and are named in part 1's notes.

**Logging is not a blocker in this slice.** No file in `domain/` imports `android.util.Log`. Logging goes through
`fun interface ErrorLog` (`ErrorLog.kt:25`-`:27`), which the project owns and which is plain Kotlin; 18 files in the
slice name it (`grep -rlw ErrorLog` printed 18). The plan's "the logging interface (98 files)" (plan section 3, B2) is
an app-wide count; for the domain the interface already exists.

## 4. What depends on what

**Other top-level packages: none.** No file in `domain/` imports anything under `com.zynergylabs.forager.app` outside
`domain` (`grep -rh '^import com.zynergylabs'` over the slice, every line is `...app.domain...`). A search for fully
qualified names of other packages in code found them only in comments (`AlertAudibility.kt:23`,
`OffTrackReminder.kt:52`) and one `BuildConfig` mention, also in a comment (`routedata/RegionRouteData.kt:70`). No
`R.` references. So the slice can move without anything from the rest of the app; the rest of the app depends on it,
which is other slices' finding to count.

**Inside the slice**, by directory, counting files that import each other directory (same-package references need no
import in Kotlin, so a `(root)` file using another `(root)` file, or a `model/` file using another `model/` file, is
not visible here):

| directory | imports from (files importing it) |
|---|---|
| `(root)` | `domain.mapdata` (1), `domain.model` (108), `domain.raw` (1), `domain.routedata` (2), `domain.wayhome` (1) |
| `dropoff` | `domain` (3), `domain.mapdata` (2), `domain.model` (4), `domain.routing` (2) |
| `mapdata` | `domain` (1), `domain.model` (5) |
| `model` | `domain` (1), `domain.route` (1) |
| `nextturn` | `domain` (5), `domain.model` (4), `domain.routing` (5), `domain.wayhome` (6) |
| `raw` | nothing |
| `referencetrails` | nothing |
| `relief` | `domain` (1), `domain.model` (1) |
| `route` | `domain` (4), `domain.model` (6), `domain.routedata` (1), `domain.routing` (1) |
| `routedata` | `domain` (3), `domain.model` (3) |
| `routing` | `domain.model` (3) |
| `wayhome` | `domain` (8), `domain.model` (9), `domain.nextturn` (1), `domain.routedata` (2), `domain.routing` (3) |
| `wayto` | `domain` (4), `domain.dropoff` (2), `domain.mapdata` (1), `domain.model` (3), `domain.routedata` (2), `domain.routing` (2), `domain.wayhome` (4) |

**Leaf directories** (import nothing else from the app): `raw/` and `referencetrails/` (no app import at all;
`grep '^import'` on both printed nothing from the app). `raw/` is the camera and is not ported (part 1). Next out:
`routing/` imports only `domain.model` (3 files, for `LatLng`).

**`model/` is not a leaf.** `model/PlannedTrip.kt:3` imports `domain.route.PlottedRoute`, and
`model/ReturnToStartInfo.kt:3` imports `domain.ShownHeight` (declared in `LiveHeight.kt`). `route/PlottedRoute.kt`
imports only `model.LatLng`, and `LiveHeight.kt` imports nothing from the app, so these are type-level cycles
(`model` and `route`, `model` and `(root)`), not cycles of logic. As the code stands, `model/` cannot move alone; the
smallest first move that compiles is `model/` with `route/PlottedRoute.kt` and `LiveHeight.kt` (inferred from the
import lines; not compiled), or one of those two references cut first.

**What could move first, by class and by these edges** (inferred): the 204 S0 files have no blocker of their own, but
an S0 file that names an S1 type (a `model/` class with a `LocalDate` field, a `routing/` interface taking `File`)
waits for that type. So the order inside the slice is set by `model/`'s `java.time` fields and `routing/`'s `File`
parameters more than by the count of files: those two replacements unblock most of the rest. This was not measured
file by file; it would take a compile of the S0 set in a common source set to show which S0 files actually depend on an
S1 type.

## 5. Tests

**Which tests were counted.** Test files whose package is under `domain` (`app/src/test/java/com/zynergylabs/forager/
app/domain/`): **191 files**, holding **1,341** `@Test` methods (script count of `@Test` in each file). `testDebug` and
`androidTest` have none in this package (`find ... -path '*forager/app/domain/*'` printed 0 for both). Tests in other
packages also exercise domain code (for example `routing/WayHomeRoutingTest.kt` drives the way home over the BRouter
engine, and `data/backup/JournalBackupTest.kt` tests the Android implementation of `JournalBackup`); those are counted
by the slices that own those packages, not here, and how many there are was not determined.

| kind | files | `@Test` methods | can move with the code? |
|---|---|---|---|
| Robolectric (`@RunWith(RobolectricTestRunner)` and `androidx.room`, `androidx.test`, `android.app`, and the app's `data` package) | 6 | 56 | no, as they are |
| plain JVM, but importing another app package | 7 | 45 | not until that import is moved or replaced |
| plain JVM, with `java.*` imports | 43 | 324 | after the same replacements as the code they test |
| plain JVM, common imports only | 123 | 916 | yes, after JUnit 4 is replaced (below) |
| helpers with no `@Test` (fakes, fixtures) | 12 | 0 | 8 common imports only, 4 with `java.*` |

The six Robolectric files: `FindPhotosOffEntryMapTest.kt`, `GetCartographyEntryMapDataUseCaseTest.kt`,
`GetDerivedTripUseCaseTest.kt`, `ImportGpxUseCaseTest.kt`, `ImportedTrackOutOfJournalTest.kt`,
`TrackDeleteEntryRefsTest.kt`. Each builds the real Room database, so each is a domain-over-data test rather than a
domain test. The seven with another app package: `DownloadPauseTest.kt` (imports `map.downloadErrorKind`), five in
`mapdata/` (each imports the test fixture `routing.DropOffTestData`), and `route/RouteLegElevationTest.kt` (imports
`ui.route.routeElevationText` and `routeTotalElevationText`, which puts interface text under a domain test).

**What stops even the 123 from running as common tests today:** 179 of the 191 files import `org.junit` (JUnit 4),
which is JVM only; a common test uses `kotlin.test`. `kotlinx.coroutines.test` (57 import lines) is multiplatform. The
body scan used on the code also hits 36 test files (`String.format`, `Math.`, `System.`, `javaClass`, `Thread`,
`synchronized`), which are not counted in the `java.*` row above, so the 123 is an upper bound.

**Camera tests.** Three test files cover the `NO` camera files (`CameraCapabilityMappingTest.kt`,
`CameraFormatTest.kt`, `RawFrameMappingTest.kt`) and one helper (`CameraCapabilityFixtures.kt`); they stay with the
Android camera. All three are inside the 123 above (no `java.*`, Android or other-package import), so the 123 includes 3 files the first release does not need.

## 6. Things that need a decision or a design

Questions only; none is answered here. "Owner's" or "planner's" is this session's reading of whose call it is.

1. **(Owner's) How the safety alerts treat an iOS fix.** The watches act on a fix only when its provider is GPS
   (`FixProvider.mayAct`, `FixProvider.kt`; read by `SundownWatch.kt`, `BackByWatch.kt`, `ReturnWatch.kt`,
   `OffTrackJudge.kt`, `LiveFixGate.kt`, `wayhome/WayHomeOffTrail.kt`, `wayhome/WayHomeWatch.kt`), and a stored point
   is dropped from a track as a network fix when its timestamp has non-zero milliseconds
   (`isNetworkProviderTimestamp`, `NetworkProviderFix.kt`). Its own comment says the rule rests on tracks from one
   Android phone and that GPS second-alignment "is a property of a device's GNSS stack, not a guarantee". Core Location
   does not name a provider (unverified here, from general knowledge), and whether iPhone fixes are second-aligned is
   not known. Which provider does an iOS fix get, and does the timestamp rule apply on iOS at all? The code ports as it
   is (S0); what it decides on iOS is the question.
2. **(Owner's) Whether a backup made on Android restores on iOS, and the other way.** `JournalBackup` and
   `TrackPathCodec` (big-endian doubles, the bytes Room stores) fix formats both apps would have to read the same way
   if so.
3. **(Planner's) Whether the six camera files move into the shared module anyway.** The owner chose the camera "Out of
   the first release (Recommended)" (RECORD -153) and also "Share the domain now (Recommended)" (same record). Five of
   the six are plain Kotlin; moving them keeps one Android domain, leaving them keeps them out of iOS. Which?
4. **(Planner's) The replacement for `synchronized` in the four watches.** A lock from a multiplatform library keeps
   the functions as they are; a coroutine `Mutex` makes them `suspend` and changes every caller; confining each watch to
   one thread changes how the service calls it. Which, and with what test that the alerts behave the same?
5. **(Planner's) The replacement for `String.format`.** The unit and distance text (`model/UnitSystem.kt`,
   `model/DistanceUnit.kt`, `model/SpeedFormat.kt`, `model/ApproximateDistance.kt`, `MgrsConverter.kt`,
   `wayto/WayToEndsRecord.kt`) must give the same characters as today, including how a value exactly half-way rounds.
   `model/DistanceUnit.kt:88` and `:91` also parse the formatted text back to a `Double`, so rounding is part of a
   number, not only of a label. One shared formatter, or per-platform?
6. **(Planner's) Daylight saving in "back by".** `BackBy.kt:35` builds today's chosen clock time with
   `ZonedDateTime.of`, which resolves a gap or an overlap in its own way. Does the replacement resolve them the same,
   and which tests pin it?
7. **(Planner's) The handle for the route-data folder.** `routing/TrailRouter.kt`, `TrailSnapper.kt` and `RouteWays.kt`
   take a `java.io.File`, and 14 more files pass it on. A path type from a multiplatform I/O library, a `String`, or a
   type the project owns? This meets the plan's open "whether the data-folder check moves into shared code".
8. **(Planner's) The stream type for backup.** `JournalBackup.kt` and `BackupSchedule.kt` (`BackupFiles`,
   `BackupTarget`) expose `InputStream`/`OutputStream`. The plan leaves scheduled backup on iOS to the owner (plan
   section 3, owner's question 3); the interface's stream type is needed either way if the manual backup is shared.
9. **(Planner's) GPX reading on iOS.** `GpxCodec.decode` and `GpxImportReader.read` use the JDK DOM parser, and the
   import reader's defences against external entities and doctypes (`GpxImportReader.kt:46`-`:52`, `:141`-`:142`) are
   written against it. A multiplatform XML library, or an owned reader interface with an iOS parser, and how are the
   same defences shown on iOS?
10. **(Planner's) MGRS.** `MgrsConverter.kt` wraps the Java library `mil.nga:mgrs` (version 2.1.3 in the export's
    `gradle/libs.versions.toml:51`). Port it, find a multiplatform one, or put it behind an interface with an iOS
    implementation? The plan's table says "no multiplatform library found, not searched".
11. **(Planner's) `Dispatchers.IO` and the source-set layout.** `relief/ReliefGroundHeightSource.kt:48` defaults to
    `Dispatchers.IO`, which is not in common code; it is available to JVM and native targets. A shared source set for
    JVM and iOS only, or an injected dispatcher?
12. **(Planner's) Unicode in shared regexes.** `NormalizeSearchName.kt` (`\p{Mn}`) and
    `referencetrails/ReferenceTrailRecord.kt:151` (`\p{L}`, `\p{N}`) rely on Unicode classes. Whether Kotlin/Native's
    `Regex` matches them as the JVM does was not determined; which test shows it?
13. **(Planner's) Domain tests that reach outside the domain.** `route/RouteLegElevationTest.kt` tests functions in
    `ui.route`, five `mapdata/` tests use a fixture from the `routing` test package, and six tests build the real Room
    database. Where does each go when the domain moves?
14. **(Planner's) JUnit 4 in 179 test files.** Move them to `kotlin.test` as the code moves, or keep them as Android
    tests of the shared code until later?

## 7. Disclosures

### Confirmed against inferred

Confirmed, each by a command and its output in this session: the file count (288 by `find`, 288 rows); the line
total; every import listed in part 1 (read from the import lines by script); no `android.*` or `androidx.*` import in
the slice; no import from any other top-level app package; `ErrorLog` is an owned plain-Kotlin interface used by 18
files; the use counts in part 3; the test counts and kinds in part 5; the 24 overridden rows were opened and read.

Inferred, not built or compiled: that every S0 row compiles in a common source set (204 files, 192 of them marked
`(imports only)`); that the replacements named in part 3 exist in common Kotlin at the export's Kotlin version (2.3.10,
`gradle/libs.versions.toml:7`), including a common clock, a common UUID type and the `kotlin.math` forms, all from
general knowledge; that `LevelProvider.kt` is camera-only (from a `grep` of its callers, `sensor/AndroidLevelProvider.kt`
and `ui/log` camera files); the smallest first move in part 4.

### Could not determine

- Which S0 files depend on an S1 type and so cannot move before it. Needs a compile of the S0 set in a common source set.
- How many tests outside the `domain` test package exercise domain code. Needs a per-test trace; other slices own them.
- Whether Kotlin/Native's `Regex` supports `\p{Mn}`, `\p{L}`, `\p{N}` as the JVM does (question 12).
- Whether kotlinx-datetime resolves daylight-saving gaps and overlaps as `ZonedDateTime.of` does (question 6).
- Whether iPhone location fixes carry whole-second timestamps (question 1).
- Whether the common UUID and clock types are stable or need an opt-in at Kotlin 2.3.10.

### Premises in the brief or the plan that were wrong

- **The class S0 as defined by imports admits files that do not compile in common code.** The brief defines S0 as "no
  import outside Kotlin's common library and kotlinx". 19 files in the slice have no such import and still use
  JVM-only API with no import line: `java.lang.Math` (`GeoDistance.kt` and 6 others), `synchronized`
  (`SundownWatch.kt`, `BackByWatch.kt`, `ReturnWatch.kt`, `wayhome/WayHomeWatch.kt`), `String.format`
  (`model/ApproximateDistance.kt`), `System.currentTimeMillis` (`CurrentTimeProvider.kt`), `.javaClass`
  (`route/PlotRouteUseCase.kt`), inline `java.lang.`/`java.io.` (`mapdata/MvtDecoder.kt`, `raw/DngContract.kt`),
  `Dispatchers.IO` and `LinkedHashMap.removeEldestEntry` (`relief/ReliefGroundHeightSource.kt`), and `java.time`
  calls on model values (`ComputeFruitingLagDistributionUseCase.kt`, `GetSeasonalPatternUseCase.kt`). An import-only
  reading would have put all four safety watches in S0. This map classes them S1 (see "decided beyond scope").
- **The same gap is in the plan's table.** Plan section 3, the non-Kotlin dependencies, counts by import family; it has
  no row for `String.format`, `java.lang.Math` or `synchronized`, which together block 22 files here.
- **Logging does not block this slice.** The dispatch asks for attention to logging "since the plan says these block
  sharing the domain"; the plan's B2 lists "the logging interface (98 files)". In `domain/`, no file imports
  `android.util.Log`, and the interface already exists (`ErrorLog.kt:25`). The plan's 98 is an app-wide count.
- **The plan's other B2 counts are app-wide, not the domain's.** Plan B2: `java.util`, `java.io`, `java.nio` 125 files
  and `java.time` 75. In `domain/` at `f29db48`: 40 files import one of `java.util`, `java.io`, `java.nio`, and 27
  import `java.time` (29 use it). Not wrong for the app, but read as the domain's they would overstate the work about
  threefold. The plan's "`domain` is 288 files with no Android import" is confirmed at `f29db48`.
- **The brief quotes the camera ruling in the record's title words.** The brief gives the owner's ruling as "the
  camera out of the first release", RECORD -153. Those words are the record's title (`RECORD.md:5838`-`:5839`); the
  option the owner chose reads, verbatim, "Out of the first release (Recommended)" (`RECORD.md:5856`). Same meaning;
  noted because of the owner's-word rule.

### Decided beyond scope

- JVM-only API used without an import was counted as a blocker, and those files classed S1, not S0 (above).
- The project's own platform interfaces in `domain/` (compass, location, pressure, alarms, photo store, alert
  audibility, backup files) were classed S0, not IF: the file holds only the interface and plain logic; the platform
  part is already elsewhere.
- `LevelProvider.kt` was classed NO under the camera ruling from its callers, not from anything in the file.
- Parts 2 and 3 went in one commit, and parts 4 and 5 in one, against "commit and push after each numbered part".
- `gradle/libs.versions.toml` in the export was read for the Kotlin and MGRS versions; it is outside the slice's
  directories but not among those the brief closes.
- Nothing in the export's `docs/`, `prompts/` or top-level documents was opened, apart from `CLAUDE.md` as the brief
  directs.
