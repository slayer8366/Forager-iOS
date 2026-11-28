# Port map, slice `ui-map-rest`: all of `ui` except `ui/availability` and `ui/log`

Read-only research under the brief `docs/research/2026-11-28-port-map/BRIEF.md` (commit `7074712`, RECORD -216).
The owner, as the brief quotes: "Go ahead and begin port preparations for the entire Forager repo". That this is
read-only work is the planner's reading, recorded in the brief.

- **Source:** the export `/home/user/forager-export-f29db48` (slayer8366/Forager `pre-main` at `f29db48`), read only.
  Paths below are relative to `app/src/main/java/com/zynergylabs/forager/app/`.
- **Slice:** `ui/adaptive`, `ui/backup`, `ui/credits`, `ui/format`, `ui/map` (with `fanout`, `layers`, `street`),
  `ui/motion`, `ui/route`, `ui/theme`, `ui/track`. `ui` has no Kotlin file directly in it
  (`find ui -maxdepth 1 -name '*.kt' | wc -l` printed 0).
- **Everything here is read from that export, not run.** Nothing was built.

## 1. Every Kotlin file in the slice

**How the table was made.** A script (`gen.py`, kept in the session's scratchpad, not committed) walks the slice and
writes one row per `.kt` file. The columns Lines, Blocking imports, JVM-only calls and `R.` refs are generated from
the file: lines are `splitlines()`; blocking imports are the file's own `import` lines minus `kotlin.*`, `kotlinx.*`,
the app's own packages and the Compose packages Compose Multiplatform has, plus any fully qualified `android.`/`java.`
name in the body (marked "inline"); JVM-only calls are calls that need no import but do not exist off the JVM
(`String.format` on a format string, `System.currentTimeMillis`/`nanoTime`, `Math.`, `.javaClass`, `::class.java`,
`@Volatile`, `Runnable`), found by regex on the body with comments removed; `R.` refs count `R.<type>.<name>` in code.
The Class and "What it wraps" columns are the researcher's, written into the script by hand after reading each file
at the level described in section 7.

**Rules used for the class** (the brief's classes; how they were applied is the researcher's, see section 7, "decided
beyond scope"):
- A file that imports Compose is `UI`, even with no `@Composable` in it (colours, `Dp`, geometry, a `Saver`); those
  rows say "no @Composable". "CMP only" means every Compose import it has is in Compose Multiplatform's foundation,
  ui, runtime, animation, Material3 or material-icons, by package; that no symbol it uses is missing from the
  Compose Multiplatform version the iOS app will pin is **unverified**.
- `androidx.lifecycle.ViewModel` and `viewModelScope` are listed as blockers, but androidx publishes a multiplatform
  lifecycle-viewmodel artifact, so a file whose only other blocker is that is `S1`, not `IF` (that the pinned
  version has it is unverified).
- A file that holds pure rules and also calls MapLibre Android or Android graphics is `IF`; a file that is almost
  only MapLibre calls, or an adaptor implementing an interface the project already owns, is `IOS`.
- No file in this slice is `NO`. Nothing in it is the camera (`grep -rln -i 'camerax\|androidx.camera'` over the slice's nine directories counted 0 files).

| # | Path | Lines | Class | What it wraps / Android-only pieces | Blocking imports (from the file's import lines; inline = fully qualified in the body) | JVM-only calls with no import | R. refs |
|---|---|---|---|---|---|---|---|
| 1 | `ui/adaptive/PortEdge.kt` | 61 | UI | LocalConfiguration, android.view.Surface rotation constants; edge rules are pure | android.content (Configuration); android.view (Surface); compose-android (LocalConfiguration) | - | - |
| 2 | `ui/adaptive/ShortWindow.kt` | 57 | UI | LocalConfiguration orientation (LocalWindowInfo part is CMP) | android.content (Configuration); compose-android (LocalConfiguration) | - | - |
| 3 | `ui/adaptive/WindowWidthClass.kt` | 56 | UI | CMP only | none | - | - |
| 4 | `ui/backup/BackupSection.kt` | 241 | UI | LocalContext; activity-result pickers (CreateDocument, OpenDocumentTree, OpenDocument); POST_NOTIFICATIONS permission; Build; System.currentTimeMillis | android.Manifest (Manifest); android.content (PackageManager); android.os (Build); androidx.activity (ActivityResultContracts, rememberLauncherForActivityResult); compose-android (LocalContext); androidx.core (ContextCompat, toUri); android.content (inline) (Context) | System | - |
| 5 | `ui/backup/BackupViewModel.kt` | 436 | S1 | androidx.lifecycle.ViewModel (has a multiplatform artifact); Dispatchers.IO; file access is behind the project's BackupFiles | androidx.lifecycle (ViewModel) | - | - |
| 6 | `ui/backup/RestoreLoadingPage.kt` | 178 | UI | LocalContext; launcher icon by R.mipmap through ContextCompat/toBitmap/asImageBitmap | androidx.core (ContextCompat, toBitmap); compose-android (LocalContext, asImageBitmap (android Bitmap)); R (R) | - | 1 |
| 7 | `ui/credits/DataSourceCredits.kt` | 136 | S0 | credit text data | none | - | - |
| 8 | `ui/credits/OpenMeteoCredit.kt` | 85 | UI | LocalContext; Intent.ACTION_VIEW web link, Toast, Log (openWebLink is also called from outside) | android.content (ActivityNotFoundException, Context, Intent); android.util (Log); android.widget (Toast); compose-android (LocalContext); androidx.core (toUri) | - | - |
| 9 | `ui/credits/SoftwareCredits.kt` | 109 | IF | parsing is kotlinx.serialization; the read goes through android AssetManager | android.content (AssetManager) | - | - |
| 10 | `ui/credits/SourcesAndCreditsPages.kt` | 210 | UI | LocalContext for assets and web links; Log | android.util (Log); compose-android (LocalContext) | - | - |
| 11 | `ui/format/DisplayDates.kt` | 41 | IF | formatting on java.time + Locale; the 24-hour setting is android.text.format.DateFormat through LocalContext | android.text (DateFormat); compose-android (LocalContext); java.time (DateTimeFormatter, Instant, LocalDate, ZoneId); java.util (Locale) | - | - |
| 12 | `ui/format/SeaLevelConverterLocal.kt` | 12 | UI | CMP only (a CompositionLocal, no @Composable) | none | - | - |
| 13 | `ui/map/AppLinesUnderNames.kt` | 179 | IF | placement rules pure; readNamesAnchor reads MapLibre Style.layers; Log; System.nanoTime | android.util (Log); org.maplibre.android (Layer, Style, SymbolLayer) | System | - |
| 14 | `ui/map/AttributionClearance.kt` | 88 | UI | Compose geometry types only, no @Composable; CMP | none | - | - |
| 15 | `ui/map/Basemap.kt` | 190 | S0 | the project's own basemap type | none | - | - |
| 16 | `ui/map/BasemapStyles.kt` | 487 | S0 | style JSON built as strings; reads the app's map package constants | none | - | - |
| 17 | `ui/map/BubbleFloor.kt` | 57 | UI | Compose geometry types only, no @Composable; CMP | none | - | - |
| 18 | `ui/map/CentrePinLocationPicker.kt` | 526 | UI | CMP + material icons; String.format (JVM) | none | String.format | - |
| 19 | `ui/map/CrowdedListRows.kt` | 64 | S1 | java.time | java.time (Instant, LocalDate, ZoneId) | - | - |
| 20 | `ui/map/CrowdedStackBubble.kt` | 112 | UI | asImageBitmap of an android Bitmap | compose-android (asImageBitmap (android Bitmap)) | - | - |
| 21 | `ui/map/FanClarity.kt` | 66 | S0 | - | none | - | - |
| 22 | `ui/map/FanOutLayers.kt` | 438 | IF | fan frame and push plan pure; MapLibre sources/layers/expressions, android.graphics circle bitmap, Gson JsonArray, ::class.java, Log | android.graphics (PointF, RectF); android.util (Log); androidx.core (createBitmap); com.google (JsonArray); org.maplibre.android (CircleLayer, Expression, GeoJsonSource, LatLng, LineLayer, MapLibreMap, Property, PropertyFactory, PropertyValue, Style, SymbolLayer); org.maplibre.geojson (Feature, FeatureCollection, LineString, Point); android.graphics (inline) (Bitmap, Canvas, Paint) | java.lang.Math, ::class.java | - |
| 23 | `ui/map/FanOutRenderSignal.kt` | 240 | IF | expected/drawn checks pure; queryRenderedFeatures over MapLibreMap/MapView, RectF, Log | android.graphics (RectF); android.util (Log); org.maplibre.android (LatLng, MapLibreMap, MapView, Style) | - | - |
| 24 | `ui/map/FanRouteStopAccent.kt` | 40 | S1 | android.util.Log | android.util (Log) | - | - |
| 25 | `ui/map/ForecastCellLayer.kt` | 117 | IF | block math pure; MapLibre FeatureCollection/Polygon and Expression builders | org.maplibre.android (Expression); org.maplibre.geojson (Feature, FeatureCollection, Point, Polygon) | - | - |
| 26 | `ui/map/GroundHeightLocal.kt` | 14 | UI | CMP only (a CompositionLocal, no @Composable) | none | - | - |
| 27 | `ui/map/JournalEntriesChip.kt` | 176 | UI | CMP only | none | - | - |
| 28 | `ui/map/JournalEntriesOnMap.kt` | 69 | S1 | java.time | java.time (LocalDate) | - | - |
| 29 | `ui/map/LayerClones.kt` | 93 | S0 | kotlinx.serialization.json | none | - | - |
| 30 | `ui/map/LiveLocationCameraRestore.kt` | 27 | IOS | MapLibre LocationComponent.setCameraMode with transition listener | org.maplibre.android (LocationComponent, OnLocationCameraTransitionListener) | - | - |
| 31 | `ui/map/LiveLocationPuck.kt` | 205 | IOS | MapLibre LocationComponent activation and options, location permission, Context | android.Manifest (Manifest); android.annotation (SuppressLint); android.content (Context); org.maplibre.android (CameraMode, CameraUpdateFactory, CompassEngine, LocationComponentActivationOptions, LocationComponentOptions, MapLibreMap, RenderMode, Style) | - | - |
| 32 | `ui/map/LocateGlide.kt` | 32 | IF | isLocatePanOnly pure; glideToLocate is a MapLibre camera animation | org.maplibre.android (CameraPosition, CameraUpdateFactory, LatLng, MapLibreMap) | - | - |
| 33 | `ui/map/MapAttribution.kt` | 83 | UI | android.view.Gravity for MapLibre's attribution/logo placement | android.view (Gravity) | - | - |
| 34 | `ui/map/MapAttributionInsets.kt` | 108 | UI | applies margins/gravity to MapLibre attribution and logo; Gravity, Log | android.util (Log); android.view (Gravity) | - | - |
| 35 | `ui/map/MapBarIconButton.kt` | 183 | UI | CMP only | none | - | - |
| 36 | `ui/map/MapBubble.kt` | 206 | UI | CMP + material icons | none | - | - |
| 37 | `ui/map/MapBubbleLayer.kt` | 266 | UI | LocalContext, BackHandler (androidx.activity), Log | android.util (Log); androidx.activity (BackHandler); compose-android (LocalContext) | - | - |
| 38 | `ui/map/MapBubbleOutline.kt` | 105 | UI | Compose geometry/graphics only, no @Composable; Math.toDegrees (JVM) | none | java.lang.Math | - |
| 39 | `ui/map/MapBubbleTripActions.kt` | 51 | S1 | android.util.Log | android.util (Log) | - | - |
| 40 | `ui/map/MapBubbles.kt` | 550 | S1 | java.time; Math.toRadians (JVM); Compose Offset (CMP) | java.time (LocalDate) | java.lang.Math | - |
| 41 | `ui/map/MapCameraMemory.kt` | 87 | S1 | android.util.Log | android.util (Log) | - | - |
| 42 | `ui/map/MapCameraMemoryRecreation.kt` | 101 | UI | rememberSaveable (CMP) with java.io.Serializable and java.util.UUID | java.io (Serializable); java.util (UUID) | - | - |
| 43 | `ui/map/MapCameraMoves.kt` | 267 | IF | camera decisions pure; MapLibre CameraPosition/LatLngBounds/CameraMode ints, Log | android.util (Log); org.maplibre.android (CameraMode, CameraPosition, LatLng, LatLngBounds, MapLibreMap) | - | - |
| 44 | `ui/map/MapChrome.kt` | 197 | UI | LocalView -> DialogWindowProvider window, Build, Log | compose-android (DialogWindowProvider, LocalView); android.os (Build); android.util (Log) | - | - |
| 45 | `ui/map/MapChromeMenuEdge.kt` | 25 | UI | CMP only | none | - | - |
| 46 | `ui/map/MapChromeOutline.kt` | 224 | UI | CMP only | none | - | - |
| 47 | `ui/map/MapCreditStrip.kt` | 95 | UI | CMP only | none | - | - |
| 48 | `ui/map/MapDataRefresh.kt` | 151 | UI | MapLibre camera (CameraPosition, CameraMode, LatLng), Resources density, Log | android.content (Resources); android.util (Log); org.maplibre.android (CameraMode, CameraPosition, LatLng) | - | - |
| 49 | `ui/map/MapFan.kt` | 175 | UI | MapLibre Style through SightingsMapState; Resources density | android.content (Resources) | - | - |
| 50 | `ui/map/MapFeatureBubble.kt` | 282 | UI | CMP only | none | - | - |
| 51 | `ui/map/MapForecastCells.kt` | 96 | UI | MapLibre Style/GeoJsonSource, Log | android.util (Log); org.maplibre.android (GeoJsonSource, Style) | - | - |
| 52 | `ui/map/MapIconBar.kt` | 237 | UI | CMP + material icons | none | - | - |
| 53 | `ui/map/MapIconBarHandles.kt` | 273 | UI | CMP only | none | - | - |
| 54 | `ui/map/MapIconBarSizes.kt` | 54 | UI | Compose Dp only, no @Composable; CMP | none | - | - |
| 55 | `ui/map/MapKeepOut.kt` | 81 | UI | CMP only | none | - | - |
| 56 | `ui/map/MapLayersSheet.kt` | 232 | UI | CMP only | none | - | - |
| 57 | `ui/map/MapLifecycle.kt` | 52 | UI | androidx.lifecycle observer driving the MapLibre MapView lifecycle | androidx.lifecycle (Lifecycle, LifecycleEventObserver, LifecycleOwner) | - | - |
| 58 | `ui/map/MapListeners.kt` | 260 | UI | MapLibre MapView/MapLibreMap listeners, TileOperation, Gravity, Resources, Log | android.content (Resources); android.util (Log); android.view (Gravity); org.maplibre.android (CameraMode, MapView, TileOperation) | - | - |
| 59 | `ui/map/MapLocationDot.kt` | 114 | UI | MapLibre LocationComponent/Style, Context, Log | android.content (Context); android.util (Log); org.maplibre.android (CameraMode, MapLibreMap, Style) | - | - |
| 60 | `ui/map/MapMode.kt` | 85 | S0 | - | none | - | - |
| 61 | `ui/map/MapModeChips.kt` | 165 | UI | CMP only | none | - | - |
| 62 | `ui/map/MapNavigationView.kt` | 97 | UI | Context, Log; drives NavigationView over MapLibre | android.content (Context); android.util (Log) | - | - |
| 63 | `ui/map/MapOverlayContent.kt` | 156 | S0 | - | none | - | - |
| 64 | `ui/map/MapPosition.kt` | 178 | IF | MapPosition/PositionLook shared; a MapLibre LocationEngine adaptor (android.location.Location, Looper, PendingIntent) and puck images by R.drawable | android.app (PendingIntent); android.content (Context); android.graphics (Bitmap); android.location (Location); android.os (Looper); android.util (Log); androidx.core (ContextCompat); R (R); org.maplibre.android (BitmapUtils, LocationEngine, LocationEngineCallback, LocationEngineRequest, LocationEngineResult, Style) | - | 2 |
| 65 | `ui/map/MapRenderMode.kt` | 364 | S1 | java.time; Compose Rect/IntSize (CMP) | java.time (LocalDate) | - | - |
| 66 | `ui/map/MapReturnCover.kt` | 127 | UI | android.graphics.Bitmap in MapCover; Math.toRadians (JVM) | android.graphics (Bitmap) | java.lang.Math | - |
| 67 | `ui/map/MapReturnMemory.kt` | 152 | S1 | android.util.Log | android.util (Log) | - | - |
| 68 | `ui/map/MapRouteStopAccent.kt` | 66 | UI | MapLibre Style/GeoJsonSource, Log | android.util (Log); org.maplibre.android (GeoJsonSource, Style) | - | - |
| 69 | `ui/map/MapSlot.kt` | 157 | UI | CMP only; the map as a slot | none | - | - |
| 70 | `ui/map/MapStackCamera.kt` | 112 | IOS | MapLibreMap camera, implementing the project's StackCamera | android.util (Log); org.maplibre.android (CameraMode, CameraPosition, CameraUpdateFactory, LatLng, MapLibreMap) | - | - |
| 71 | `ui/map/MapStartGate.kt` | 79 | UI | LocalContext, stringResource by R.string, initializeMapLibre (app map package) | android.content (Context); compose-android (LocalContext, stringResource (Android resources)); R (R) | - | 2 |
| 72 | `ui/map/MapStyleReads.kt` | 89 | IF | PendingLocate pure; reads MapLibre Style.isFullyLoaded, Log | android.util (Log); org.maplibre.android (Style) | - | - |
| 73 | `ui/map/MapStyleReload.kt` | 219 | UI | MapLibre Style.Builder style swap, Context, Resources, Log | android.content (Context, Resources); android.util (Log); org.maplibre.android (Style) | - | - |
| 74 | `ui/map/MapTeardown.kt` | 27 | S0 | an interface the project owns over MapView teardown | none | - | - |
| 75 | `ui/map/MapTypePanel.kt` | 131 | UI | BackHandler (androidx.activity) | androidx.activity (BackHandler) | - | - |
| 76 | `ui/map/MapTypes.kt` | 52 | S0 | - | none | - | - |
| 77 | `ui/map/MapViewport.kt` | 32 | UI | CMP only | none | - | - |
| 78 | `ui/map/MarkerGlyphs.kt` | 329 | IF | glyph geometry shared; drawn with android.graphics Bitmap/Canvas/Paint/Path, createBitmap | android.graphics (Bitmap, Canvas, Paint, Path, RectF); androidx.core (createBitmap) | - | - |
| 79 | `ui/map/NavigationSideInsets.kt` | 22 | S0 | - | none | - | - |
| 80 | `ui/map/NavigationView.kt` | 661 | IF | facing judge and zoom rules pure; MapLibre camera and LocationComponent, a CompassEngine adaptor, SensorManager constants, SystemClock, String.format, Log | android.hardware (SensorManager); android.util (Log); org.maplibre.android (CameraMode, CameraPosition, CameraUpdateFactory, CompassEngine, CompassListener, LocationComponent, MapLibreMap, OnCameraTrackingChangedListener, OnLocationCameraTransitionListener); android.os (inline) (SystemClock) | String.format | - |
| 81 | `ui/map/NightColour.kt` | 305 | S0 | kotlinx.serialization.json | none | - | - |
| 82 | `ui/map/NightImageApply.kt` | 132 | IF | asset-dir and suffix rules pure; night sprites read from Context.assets with BitmapFactory into MapLibre Style; @Volatile | android.content (Context); android.graphics (Bitmap, BitmapFactory); android.util (DisplayMetrics, Log); java.io (IOException); org.maplibre.android (Expression, FillLayer, PropertyFactory, Style, SymbolLayer) | @Volatile (kotlin.jvm) | - |
| 83 | `ui/map/NightImageSwitch.kt` | 238 | S1 | javaClass (JVM); kotlinx.serialization.json | none | javaClass | - |
| 84 | `ui/map/NoSignalTrailMap.kt` | 182 | IF | fallback decisions pure; AndroidNetworkSignal(Context) from the app net package, Log | android.content (Context); android.util (Log) | - | - |
| 85 | `ui/map/NudgeElastic.kt` | 192 | IF | NudgeGive and spring maths pure; android.animation.ValueAnimator driver, MotionEvent, String.format, Log | android.animation (ValueAnimator); android.util (Log); android.view (LinearInterpolator, MotionEvent) | String.format | - |
| 86 | `ui/map/NudgeFlingGuard.kt` | 50 | IF | guard logic over the project's FlingSwitch; reads MotionEvent | android.view (MotionEvent) | - | - |
| 87 | `ui/map/OfflineNightRecolourApply.kt` | 135 | IOS | sets NightColour's values on MapLibre layers (Background/Fill/Line/Symbol), javaClass, Log | android.util (Log); org.maplibre.android (BackgroundLayer, Expression, FillLayer, Layer, LineLayer, PropertyFactory, PropertyValue, Style, SymbolLayer) | javaClass | - |
| 88 | `ui/map/OverlayFeatures.kt` | 225 | IF | tap ids and collections from domain data; MapLibre Feature/FeatureCollection/GeoJsonSource | org.maplibre.android (GeoJsonSource, Style, SymbolLayer); org.maplibre.geojson (Feature, FeatureCollection, LineString, Point, Polygon) | - | - |
| 89 | `ui/map/OverlayIds.kt` | 49 | S0 | - | none | - | - |
| 90 | `ui/map/OverlayLayerSetup.kt` | 213 | IF | layer-to-icon/spec tables pure; MapLibre source and layer construction, Log | android.util (Log); org.maplibre.android (CircleLayer, FillLayer, GeoJsonSource, Layer, Property, PropertyFactory, PropertyValue, Style, SymbolLayer) | - | - |
| 91 | `ui/map/OverlayLineSpecs.kt` | 241 | IF | LineLayerSpec and width stops pure; MapLibre Expression/LineLayer builders | org.maplibre.android (Expression, LineLayer, Property, PropertyFactory); org.maplibre.geojson (FeatureCollection) | - | - |
| 92 | `ui/map/OwnTrailFallback.kt` | 115 | S1 | android.util.Log | android.util (Log) | - | - |
| 93 | `ui/map/PatternRelayout.kt` | 242 | S1 | javaClass (JVM); a workaround for a MapLibre Native 13.5.0 fault | none | javaClass | - |
| 94 | `ui/map/PatternRelayoutApply.kt` | 124 | IOS | MapLibre MapView frame listeners and Style fill-pattern reads, SystemClock, Runnable, Log | android.os (SystemClock); android.util (Log); org.maplibre.android (FillLayer, MapView, PropertyFactory, PropertyValue, Style) | Runnable | - |
| 95 | `ui/map/PlacementTransitions.kt` | 30 | IOS | MapLibre Style.transition (TransitionOptions) | org.maplibre.android (Style, TransitionOptions) | - | - |
| 96 | `ui/map/PlainMapNudge.kt` | 213 | IF | PlainMapNudge over the project's PlainNudgeMap; LocationComponentOptions, MotionEvent, View, Context, String.format, Log | android.content (Context); android.graphics (PointF); android.util (Log); android.view (MotionEvent, View); org.maplibre.android (CameraMode, CameraPosition, LocationComponentOptions, MapLibreMap) | String.format | - |
| 97 | `ui/map/PlottedRouteLayers.kt` | 266 | IF | route parts pure; MapLibre sources/layers/expressions, Log | android.util (Log); org.maplibre.android (CircleLayer, Expression, GeoJsonSource, LineLayer, Property, PropertyFactory, Style, SymbolLayer); org.maplibre.geojson (Feature, FeatureCollection, LineString, Point) | - | - |
| 98 | `ui/map/RasterShaderModel.kt` | 143 | S1 | Math.toRadians (JVM); kotlinx.serialization.json | none | java.lang.Math | - |
| 99 | `ui/map/ReferenceTrailsVisibility.kt` | 121 | IF | the project's StyleLayerSwitches; MapLibreStyleLayerSwitches over Style, Log | android.util (Log); org.maplibre.android (Property, PropertyFactory, Style) | - | - |
| 100 | `ui/map/RouteHomeLayers.kt` | 361 | IF | feature collections and opacity rules pure; MapLibre layers, android.graphics arrow bitmap | android.graphics (Bitmap, Canvas, Paint, Path); androidx.core (createBitmap); org.maplibre.android (Expression, GeoJsonSource, LineLayer, Property, PropertyFactory, Style, SymbolLayer); org.maplibre.geojson (Feature, FeatureCollection, LineString, Point) | - | - |
| 101 | `ui/map/RouteStopAccentMotion.kt` | 123 | S0 | - | none | - | - |
| 102 | `ui/map/SightingDotStyle.kt` | 106 | IOS | MapLibre PropertyFactory/Expression paint only | org.maplibre.android (Expression, PropertyFactory, PropertyValue) | - | - |
| 103 | `ui/map/SightingsMap.kt` | 801 | UI | the map screen: MapLibre MapView/MapLibreMap/Style, LocalContext, LocalResources, LocalLifecycleOwner, Handler/Looper, RectF, asImageBitmap | android.graphics (RectF); android.os (Handler, Looper); android.util (Log); compose-android (LocalContext, LocalResources, asImageBitmap (android Bitmap)); androidx.lifecycle (LocalLifecycleOwner); org.maplibre.android (CameraMode, CameraUpdateFactory, MapLibreMap, MapView, Style) | - | - |
| 104 | `ui/map/SightingsMapLayout.kt` | 163 | UI | AndroidView hosting MapLibre MapView, MotionEvent touch listener, String.format, Log | android.util (Log); android.view (MotionEvent); compose-android (AndroidView); org.maplibre.android (CameraMode) | String.format | - |
| 105 | `ui/map/SightingsMapState.kt` | 283 | IF | state shared; holds MapView/MapLibreMap/Style references | org.maplibre.android (LatLng, MapLibreMap, MapView, Style) | - | - |
| 106 | `ui/map/StyleFileLayers.kt` | 49 | S0 | kotlinx.serialization.json | none | - | - |
| 107 | `ui/map/StyleLoadLog.kt` | 40 | S0 | - | none | - | - |
| 108 | `ui/map/TrailNightTables.kt` | 92 | S0 | - | none | - | - |
| 109 | `ui/map/TrailStyleApply.kt` | 92 | IOS | MapLibre Style.Builder with RasterSource/TileSet, Raster/Hillshade/Symbol layers, Log | android.util (Log); org.maplibre.android (Expression, HillshadeLayer, Property, PropertyFactory, RasterLayer, RasterSource, Style, SymbolLayer, TileSet) | - | - |
| 110 | `ui/map/TrueHeading.kt` | 208 | IF | TrueHeadingReading and CompassStops pure; SystemClock clock; repeatOnLifecycle (lifecycle has a multiplatform artifact) | android.os (SystemClock); androidx.lifecycle (Lifecycle, LocalLifecycleOwner, repeatOnLifecycle) | - | - |
| 111 | `ui/map/WaypointNameLayers.kt` | 240 | IF | label lists pure; MapLibre layers and a Canvas text bitmap in R.font through ResourcesCompat, Context, Log | android.content (Context); android.graphics (Bitmap, Canvas, Paint, Typeface); android.text (TextPaint, TextUtils); android.util (Log); androidx.core (ResourcesCompat, createBitmap); R (R); org.maplibre.android (Expression, GeoJsonSource, Property, PropertyFactory, PropertyValue, Style, SymbolLayer); org.maplibre.geojson (Feature, FeatureCollection, Point) | - | 1 |
| 112 | `ui/map/WaypointNavigationOrigin.kt` | 111 | UI | Compose Saver/Offset only, no @Composable; CMP | none | - | - |
| 113 | `ui/map/fanout/CameraMoveClassifier.kt` | 137 | S0 | - | none | - | - |
| 114 | `ui/map/fanout/CrowdedStackBack.kt` | 33 | UI | BackHandler (androidx.activity) | androidx.activity (BackHandler) | - | - |
| 115 | `ui/map/fanout/CrowdedStackZoom.kt` | 384 | UI | Compose runtime state only, no @Composable; CMP | none | - | - |
| 116 | `ui/map/fanout/FanOutHideGate.kt` | 103 | S0 | - | none | - | - |
| 117 | `ui/map/fanout/FanPlacement.kt` | 135 | S0 | - | none | - | - |
| 118 | `ui/map/fanout/FanReopen.kt` | 48 | S0 | - | none | - | - |
| 119 | `ui/map/fanout/MapTapHandler.kt` | 346 | S0 | behind the project's MapProbe and MapTapSinks | none | - | - |
| 120 | `ui/map/fanout/MarkerFanOut.kt` | 158 | S0 | - | none | - | - |
| 121 | `ui/map/fanout/MarkerFanOutState.kt` | 136 | UI | BackHandler (androidx.activity) | androidx.activity (BackHandler) | - | - |
| 122 | `ui/map/layers/ColourFields.kt` | 75 | S0 | - | none | - | - |
| 123 | `ui/map/layers/MapLayerPreferencesState.kt` | 88 | S0 | - | none | - | - |
| 124 | `ui/map/layers/MapLayerState.kt` | 84 | S0 | - | none | - | - |
| 125 | `ui/map/layers/MapLayers.kt` | 536 | S0 | - | none | - | - |
| 126 | `ui/map/layers/MapLegend.kt` | 81 | S1 | java.time | java.time (LocalDate) | - | - |
| 127 | `ui/map/layers/TapPrecedence.kt` | 119 | S0 | - | none | - | - |
| 128 | `ui/map/layers/TrackWidthByZoom.kt` | 31 | S0 | - | none | - | - |
| 129 | `ui/map/street/StreetMap.kt` | 47 | S0 | - | none | - | - |
| 130 | `ui/motion/BouncingIconButton.kt` | 45 | UI | CMP only | none | - | - |
| 131 | `ui/motion/IconSwap.kt` | 50 | UI | CMP only | none | - | - |
| 132 | `ui/motion/LeavingTakesNoTouches.kt` | 106 | UI | CMP only | none | - | - |
| 133 | `ui/motion/ListMotion.kt` | 221 | UI | CMP only | none | - | - |
| 134 | `ui/motion/MapPopUp.kt` | 148 | UI | CMP only | none | - | - |
| 135 | `ui/motion/MotionTokens.kt` | 151 | UI | CMP only | none | - | - |
| 136 | `ui/motion/PageSlide.kt` | 309 | UI | LocalOnBackPressedDispatcherOwner (androidx.activity), navigationevent dispatcher owner | androidx.activity (LocalOnBackPressedDispatcherOwner); androidx.navigationevent (LocalNavigationEventDispatcherOwner) | - | - |
| 137 | `ui/motion/PressFeedback.kt` | 149 | UI | CMP only | none | - | - |
| 138 | `ui/motion/ReduceMotion.kt` | 68 | IF | the reduce-motion flag shared; read from Settings.Global through ContentResolver/ContentObserver, LocalContext | android.content (ContentResolver); android.database (ContentObserver); android.os (Handler, Looper); android.provider (Settings); compose-android (LocalContext) | - | - |
| 139 | `ui/motion/StateCrossfade.kt` | 70 | UI | CMP only | none | - | - |
| 140 | `ui/motion/TabCrossfade.kt` | 245 | UI | an inert Back owner implementing OnBackPressedDispatcherOwner and NavigationEventDispatcherOwner; LocalLifecycleOwner | androidx.activity (LocalOnBackPressedDispatcherOwner, OnBackPressedDispatcher, OnBackPressedDispatcherOwner); androidx.lifecycle (Lifecycle, LifecycleOwner, LocalLifecycleOwner); androidx.navigationevent (LocalNavigationEventDispatcherOwner, NavigationEventDispatcher, NavigationEventDispatcherOwner) | - | - |
| 141 | `ui/motion/WordSwap.kt` | 70 | UI | CMP only | none | - | - |
| 142 | `ui/route/RouteCard.kt` | 430 | UI | CMP only | none | - | - |
| 143 | `ui/route/RouteCardEdges.kt` | 49 | UI | CMP only + material icons | none | - | - |
| 144 | `ui/route/RouteCardFace.kt` | 225 | UI | CMP only | none | - | - |
| 145 | `ui/route/RouteCardRailEdge.kt` | 90 | UI | Compose geometry/graphics only, no @Composable; CMP | none | - | - |
| 146 | `ui/route/RouteCardReveal.kt` | 75 | UI | Compose animation/layout only, no @Composable; CMP | none | - | - |
| 147 | `ui/route/RouteCardStops.kt` | 123 | UI | CMP only | none | - | - |
| 148 | `ui/route/RouteCardText.kt` | 63 | S0 | - | none | - | - |
| 149 | `ui/route/RouteCardWidth.kt` | 61 | UI | CMP only | none | - | - |
| 150 | `ui/route/RouteDialogs.kt` | 183 | UI | CMP Dialog and DatePicker; java.time | java.time (Instant, LocalDate, ZoneOffset) | - | - |
| 151 | `ui/route/RoutePlottingViewModel.kt` | 336 | S1 | androidx.lifecycle.ViewModel/viewModelScope (multiplatform artifact exists); java.time | androidx.lifecycle (ViewModel, viewModelScope); java.time (LocalDate) | - | - |
| 152 | `ui/theme/Color.kt` | 160 | UI | Compose Color only; CMP | none | - | - |
| 153 | `ui/theme/ColorSchemeFade.kt` | 115 | UI | CMP; android.util.Log | android.util (Log) | - | - |
| 154 | `ui/theme/MapChromeContentColor.kt` | 12 | UI | Compose Color only; CMP | none | - | - |
| 155 | `ui/theme/MapIconBarAccent.kt` | 39 | UI | Compose Color only; CMP | none | - | - |
| 156 | `ui/theme/MapPalette.kt` | 146 | S0 | colours as ARGB ints | none | - | - |
| 157 | `ui/theme/NavigationBarColor.kt` | 26 | UI | CMP only | none | - | - |
| 158 | `ui/theme/Shapes.kt` | 38 | UI | CMP only | none | - | - |
| 159 | `ui/theme/Spacing.kt` | 50 | UI | Compose Dp only; CMP | none | - | - |
| 160 | `ui/theme/Theme.kt` | 177 | UI | CMP; MaterialExpressiveTheme | none | - | - |
| 161 | `ui/theme/Typography.kt` | 74 | UI | Font(R.font...) resource fonts | compose-android (Font (resource font)); R (R) | - | 3 |
| 162 | `ui/track/ImportGpxButton.kt` | 44 | UI | OpenDocument activity-result picker returning android.net.Uri | android.net (Uri); androidx.activity (ActivityResultContracts, rememberLauncherForActivityResult) | - | - |
| 163 | `ui/track/TrackExportPanel.kt` | 319 | UI | LocalContext; share Intent with FileProvider over java.io.File; Toast, Log | android.content (Context, Intent); android.util (Log); android.widget (Toast); compose-android (LocalContext); androidx.core (FileProvider); java.io (File) | - | - |
| 164 | `ui/track/TrackRecordingAutoWaypoints.kt` | 147 | S1 | java.time | java.time (ZoneId) | - | - |
| 165 | `ui/track/TrackRecordingConstants.kt` | 23 | S0 | - | none | - | - |
| 166 | `ui/track/TrackRecordingLists.kt` | 132 | S0 | - | none | - | - |
| 167 | `ui/track/TrackRecordingLocationFixes.kt` | 140 | S0 | - | none | - | - |
| 168 | `ui/track/TrackRecordingPendingDeletes.kt` | 193 | S0 | - | none | - | - |
| 169 | `ui/track/TrackRecordingPoller.kt` | 122 | S0 | - | none | - | - |
| 170 | `ui/track/TrackRecordingReturnLeg.kt` | 16 | S0 | - | none | - | - |
| 171 | `ui/track/TrackRecordingRouteTicks.kt` | 134 | S0 | - | none | - | - |
| 172 | `ui/track/TrackRecordingRowReads.kt` | 76 | S0 | - | none | - | - |
| 173 | `ui/track/TrackRecordingTakeUp.kt` | 137 | S0 | - | none | - | - |
| 174 | `ui/track/TrackRecordingUiState.kt` | 243 | S0 | - | none | - | - |
| 175 | `ui/track/TrackRecordingViewModel.kt` | 860 | S1 | androidx.lifecycle.ViewModel/viewModelScope (multiplatform artifact exists); java.time | androidx.lifecycle (ViewModel, viewModelScope); java.time (ZoneId) | - | - |
| 176 | `ui/track/TrackRecordingWatchCopies.kt` | 113 | S1 | java.time | java.time (ZoneId) | - | - |

## 2. Totals

Generated by `totals.py` (scratchpad) from the same rows as section 1.

| Class | Files | Lines |
|---|---|---|
| S0 | 41 | 5304 |
| S1 | 18 | 4088 |
| IF | 27 | 5675 |
| IOS | 8 | 831 |
| UI | 82 | 12028 |
| NO | 0 | 0 |
| **All** | **176** | **27926** |

| Directory | Files | Lines | S0 | S1 | IF | IOS | UI | NO |
|---|---|---|---|---|---|---|---|---|
| `ui/adaptive` | 3 | 174 | 0 | 0 | 0 | 0 | 3 | 0 |
| `ui/backup` | 3 | 855 | 0 | 1 | 0 | 0 | 2 | 0 |
| `ui/credits` | 4 | 540 | 1 | 0 | 1 | 0 | 2 | 0 |
| `ui/format` | 2 | 53 | 0 | 0 | 1 | 0 | 1 | 0 |
| `ui/map` | 100 | 16960 | 15 | 12 | 24 | 8 | 41 | 0 |
| `ui/map/fanout` | 9 | 1480 | 6 | 0 | 0 | 0 | 3 | 0 |
| `ui/map/layers` | 7 | 1014 | 6 | 1 | 0 | 0 | 0 | 0 |
| `ui/map/street` | 1 | 47 | 1 | 0 | 0 | 0 | 0 | 0 |
| `ui/motion` | 12 | 1632 | 0 | 0 | 1 | 0 | 11 | 0 |
| `ui/route` | 10 | 1635 | 1 | 1 | 0 | 0 | 8 | 0 |
| `ui/theme` | 10 | 837 | 1 | 0 | 0 | 0 | 9 | 0 |
| `ui/track` | 15 | 2699 | 10 | 3 | 0 | 0 | 2 | 0 |


**Row count check.** `find . -path ./availability -prune -o -path ./log -prune -o -name '*.kt' -print | wc -l`, run inside `ui`,
printed **176**; `grep -c '^| [0-9]'` over the generated table printed **176**. `ui/map` with its three
subdirectories is 100 + 9 + 7 + 1 = **117**, the brief's figure.

What the totals do not say:
- **`UI` is 82 files, of which 45 have no blocking import and no JVM-only call** (CMP only, by package) and 37 name
  at least one Android-only piece. 16 of the 82 have no `@Composable` at all (Compose types only).
- **`S0` means the file itself is clean, not that it can move today.** 21 of the 41 `S0` files import another app
  package (14 import `domain`), so each moves only once what it imports does; `domain` belongs to another slice.
- **Ten files are over 400 lines,** the size `CLAUDE.md` asks new files to stay under:
  `ui/track/TrackRecordingViewModel.kt` 860 and `ui/map/SightingsMap.kt` 801 (both over the 800 at which `CLAUDE.md`
  says a file is split before a feature goes into it), then `NavigationView.kt` 661, `MapBubbles.kt` 550,
  `layers/MapLayers.kt` 536, `CentrePinLocationPicker.kt` 526, `BasemapStyles.kt` 487, `FanOutLayers.kt` 438,
  `backup/BackupViewModel.kt` 436, `route/RouteCard.kt` 430. A port that copies them copies their size.

## 3. Blockers ranked

Generated by `blockers.py` (scratchpad) from the rows of section 1. A family is the first two segments of the
import (`android.util`), `org.maplibre.android` / `org.maplibre.geojson`, `compose-android` (the Android-only
pieces inside Compose's own packages, listed below), `R`, or a JVM-only call with no import. Ranked by files; the
three files are those with the most non-blank code lines naming one of the family's imported names (for `R`, the
count of `R.` references). Inline fully qualified uses are folded into their family.

| Rank | Family | Files | The three files that use it most (code lines naming it) |
|---|---|---|---|
| 1 | android.util | 40 | `map/NavigationView.kt` 10; `map/FanOutLayers.kt` 9; `map/MapListeners.kt` 8 |
| 2 | org.maplibre.android | 35 | `map/RouteHomeLayers.kt` 57; `map/FanOutLayers.kt` 40; `map/NavigationView.kt` 28 |
| 3 | android.content | 20 | `track/TrackExportPanel.kt` 7; `credits/OpenMeteoCredit.kt` 3; `backup/BackupSection.kt` 2 |
| 4 | compose-android | 16 | `map/MapStartGate.kt` 3; `map/SightingsMap.kt` 3; `theme/Typography.kt` 3 |
| 5 | java.time | 11 | `format/DisplayDates.kt` 7; `route/RouteDialogs.kt` 6; `map/CrowdedListRows.kt` 3 |
| 6 | android.graphics | 10 | `map/MarkerGlyphs.kt` 27; `map/RouteHomeLayers.kt` 10; `map/FanOutLayers.kt` 9 |
| 7 | androidx.core | 9 | `backup/BackupSection.kt` 2; `map/MarkerGlyphs.kt` 2; `map/WaypointNameLayers.kt` 2 |
| 8 | android.os | 8 | `map/NavigationView.kt` 3; `map/PatternRelayoutApply.kt` 2; `map/TrueHeading.kt` 2 |
| 9 | android.view | 8 | `map/NudgeElastic.kt` 5; `map/PlainMapNudge.kt` 5; `map/NudgeFlingGuard.kt` 3 |
| 10 | androidx.activity | 8 | `backup/BackupSection.kt` 4; `motion/TabCrossfade.kt` 3; `map/fanout/CrowdedStackBack.kt` 2 |
| 11 | androidx.lifecycle | 7 | `track/TrackRecordingViewModel.kt` 21; `map/MapLifecycle.kt` 4; `motion/TabCrossfade.kt` 3 |
| 12 | org.maplibre.geojson | 7 | `map/OverlayFeatures.kt` 29; `map/FanOutLayers.kt` 27; `map/PlottedRouteLayers.kt` 10 |
| 13 | JVM-only: String.format | 5 | `map/NavigationView.kt` 4; `map/CentrePinLocationPicker.kt` 2; `map/NudgeElastic.kt` 2 |
| 14 | JVM-only: java.lang.Math | 5 | `map/MapReturnCover.kt` 2; `map/FanOutLayers.kt` 1; `map/MapBubbleOutline.kt` 1 |
| 15 | R | 5 | `theme/Typography.kt` 3; `map/MapPosition.kt` 2; `map/MapStartGate.kt` 2 |
| 16 | JVM-only: javaClass | 3 | `map/PatternRelayout.kt` 3; `map/NightImageSwitch.kt` 1; `map/OfflineNightRecolourApply.kt` 1 |
| 17 | java.io | 3 | `map/MapCameraMemoryRecreation.kt` 2; `map/NightImageApply.kt` 2; `track/TrackExportPanel.kt` 1 |
| 18 | JVM-only: System | 2 | `backup/BackupSection.kt` 2; `map/AppLinesUnderNames.kt` 2 |
| 19 | android.Manifest | 2 | `backup/BackupSection.kt` 2; `map/LiveLocationPuck.kt` 0 |
| 20 | android.text | 2 | `map/WaypointNameLayers.kt` 2; `format/DisplayDates.kt` 1 |
| 21 | android.widget | 2 | `credits/OpenMeteoCredit.kt` 2; `track/TrackExportPanel.kt` 1 |
| 22 | androidx.navigationevent | 2 | `motion/TabCrossfade.kt` 3; `motion/PageSlide.kt` 1 |
| 23 | java.util | 2 | `format/DisplayDates.kt` 2; `map/MapCameraMemoryRecreation.kt` 1 |
| 24 | JVM-only: ::class.java | 1 | `map/FanOutLayers.kt` 3 |
| 25 | JVM-only: @Volatile (kotlin.jvm) | 1 | `map/NightImageApply.kt` 1 |
| 26 | JVM-only: Runnable | 1 | `map/PatternRelayoutApply.kt` 4 |
| 27 | android.animation | 1 | `map/NudgeElastic.kt` 2 |
| 28 | android.annotation | 1 | `map/LiveLocationPuck.kt` 1 |
| 29 | android.app | 1 | `map/MapPosition.kt` 2 |
| 30 | android.database | 1 | `motion/ReduceMotion.kt` 1 |
| 31 | android.hardware | 1 | `map/NavigationView.kt` 2 |
| 32 | android.location | 1 | `map/MapPosition.kt` 1 |
| 33 | android.net | 1 | `track/ImportGpxButton.kt` 1 |
| 34 | android.provider | 1 | `motion/ReduceMotion.kt` 4 |
| 35 | com.google | 1 | `map/FanOutLayers.kt` 3 |

What sits inside the largest families (from `grep -h '^import'` over the slice, counted with `sort | uniq -c`):
- **`android.util` is `Log` in all 40 files** (`import android.util.Log` 40 times); one file also takes
  `DisplayMetrics` (`map/NightImageApply.kt`). The project already owns a logging interface,
  `domain/ErrorLog.kt:25` (`fun interface ErrorLog`): 9 files in this slice import it (a tenth, `map/MapListeners.kt`, names it without importing it); the 40 call `Log` directly. (Corrected in part 4: part 3 said 10 files use it, counted by a grep that also matched that tenth file.)
- **`org.maplibre.android`, 35 files,** all under `ui/map`; the class-by-class list is in section 8.
- **`android.content`, 20 files:** `Context` 12, `res.Resources` 4 (all for `displayMetrics.density`),
  `res.Configuration` 2, `Intent` 2, and one each of `AssetManager`, `pm.PackageManager`, `ContentResolver`,
  `ActivityNotFoundException`.
- **`compose-android`, 16 files:** `LocalContext` 10, `asImageBitmap` on an android `Bitmap` 3, `LocalConfiguration` 2,
  and one each of `LocalView`, `LocalResources`, `DialogWindowProvider`, `AndroidView`, `Font` (a resource font),
  `stringResource`.
- **`androidx.activity`, 8 files:** `BackHandler` 4, the activity-result pickers 2 (`rememberLauncherForActivityResult`
  with `ActivityResultContracts`), `LocalOnBackPressedDispatcherOwner` 2, and `OnBackPressedDispatcher(Owner)` in
  `motion/TabCrossfade.kt`.
- `map/LiveLocationPuck.kt:3` imports `android.Manifest` for a KDoc link only (lines 126-127); its code names it
  nowhere, which is why its count above is 0.

## 4. What depends on what

From the import lines (section 1's script; a file in a package reaches its own package without an import, so
same-package use is not in these counts).

**Other top-level packages the slice imports from** (files importing it, import lines):

| Package | Files | Import lines | What is taken |
|---|---|---|---|
| `domain` | 64 | 359 | models, use cases, `ErrorLog`, units, the clock |
| `map` | 5 | 9 | style URLs (`TRAIL_STYLE_URL`, `OFFLINE_STYLE_URL`, ...), `initializeMapLibre`, `currentOfflineRenderStyleUrl` |
| `R` (resources) | 5 | 5 | see section 8 |
| `location` | 1 | 1 | `hasLocationPermission` (`map/LiveLocationPuck.kt:6`) |
| `net` | 1 | 1 | `AndroidNetworkSignal` (`map/NoSignalTrailMap.kt:22`) |
| `export` | 1 | 1 | `TrackGpxExporter` (`track/TrackExportPanel.kt:40`) |

**Imports into the two `ui` directories outside this slice:** `ui/log` from 7 files (`adaptive/PortEdge.kt`,
5 in `ui/map`, 2 in `ui/track`; the names include `ScreenEdge`, `currentDisplayRotation`, `RecordDetailsSheet`,
`PhotoViewerDialog`, `TrackThumbnail`, `PendingDeleteCommitScope`), and `ui/availability` from 3 files in `ui/map`
(`ObservationBubble`, `rectEdgeIntersection`, `launchDirections`, `offlineRegionSizeLabel`).

**Each directory's imports from outside itself** (files):

| Directory | Imports from |
|---|---|
| `ui/adaptive` | `ui/log` 1 |
| `ui/backup` | `domain` 2, `ui/motion` 2, `ui/theme` 2, `R` 1 |
| `ui/credits` | `ui/motion` 2, `ui/theme` 1 |
| `ui/format` | `domain` 1 |
| `ui/map` | `domain` 39, `ui/map/layers` 26, `ui/theme` 24, `ui/map/fanout` 19, `ui/motion` 11, `map` 5, `ui/format` 5, `ui/log` 5, `ui/availability` 3, `R` 3, `ui/route` 1, `ui/track` 1, `location` 1, `net` 1 |
| `ui/map/fanout` | `domain` 2, `ui/motion` 2, `ui/map/layers` 2 |
| `ui/map/layers` | `domain` 2, `ui/theme` 1, `ui/format` 1, `ui/map` 1 |
| `ui/map/street` | `ui/map` 1 |
| `ui/motion` | `ui/map` 1, `ui/theme` 1 |
| `ui/route` | `domain` 5, `ui/theme` 4, `ui/map` 2, `ui/format` 1 |
| `ui/theme` | `ui/motion` 2, `R` 1 |
| `ui/track` | `domain` 13, `ui/theme` 2, `ui/log` 2, `ui/format` 1, `ui/motion` 1, `export` 1 |

**Leaf directories: none.** Every directory in the slice imports something else from the app. The two closest:
- `ui/format` imports only `domain` (one file, `format/SeaLevelConverterLocal.kt`).
- `ui/map/fanout` imports only `domain`, `ui/motion` (2 files, both for `LocalReduceMotion`) and `ui/map/layers`. (Corrected in part 5: part 4 said the two `ui/motion` imports were for `BackHandler` wrappers; `map/fanout/CrowdedStackBack.kt:5` and `map/fanout/MarkerFanOutState.kt:15` import `ui.motion.LocalReduceMotion`.)

**Cycles between directories** (each edge read from an import line):
- `ui/theme` and `ui/motion`: `theme/Theme.kt:9` imports `ui.motion.ProvideReduceMotion`, `theme/ColorSchemeFade.kt:19-20`
  imports `LocalReduceMotion` and `MotionTokens`; `motion/PressFeedback.kt:12` imports `ui.theme.Spacing`.
- `ui/motion` and `ui/map`: `motion/MotionTokens.kt:6` imports `ui.map.NAVIGATION_VIEW_TRANSITION_MILLIS`; `ui/map`
  imports `ui/motion` in 11 files.
- `ui/map` and `ui/map/layers`: `layers/TapPrecedence.kt:5` imports `ui.map.RouteHomeIds`; `ui/map` imports
  `ui/map/layers` in 26 files.
- `ui/map` with `ui/route` and with `ui/track` both ways, by the table above.

So no directory moves first whole. **Files that import nothing from the app and are `S0`: 20.** A same-package
check (`samepkg.py`, scratchpad: a file's code against the non-private top-level names declared in the other files of
its package; a heuristic, since a common word can match) found 7 of the 20 naming nothing in their own package:
`map/MapTeardown.kt`, `map/StyleFileLayers.kt`, `map/fanout/CameraMoveClassifier.kt`, `map/fanout/MarkerFanOut.kt`,
`map/layers/TrackWidthByZoom.kt`, `theme/MapPalette.kt`, `track/TrackRecordingConstants.kt`. Those are the files
that could move first, by this reading. The other 13 lean on neighbours in their own package
(for example `map/Basemap.kt`, `map/MapMode.kt` and `map/MapTypes.kt` name each other), so they move as groups.

## 5. Tests

`tests.py` (scratchpad) read every `.kt` file under `app/src/test`, `app/src/testDebug` and `app/src/androidTest`
(1,026, 4 and 1 files). A file counts as **covering the slice** if its `package` is one of the slice's packages; files
in other packages that import a slice package are counted separately. A file is **Robolectric** if it names
`RobolectricTestRunner`, `AndroidJUnit4`, `org.robolectric` or `@Config(`; **Android classes** if it is not that but
uses Compose's UI test API or imports `android.*`, `androidx.test`/`activity`/`core`/`lifecycle`/`navigationevent` or
`org.maplibre`; **plain** otherwise. `@Test` counts are occurrences of `@Test` in the file.

| | Files | `@Test` |
|---|---|---|
| In the slice's packages (all under `app/src/test`) | **181** (14 of them helpers with no `@Test`) | 1,308 |
| of which Robolectric | 59 | 359 |
| of which Android classes, no Robolectric | 23 | 254 |
| of which plain JVM | 99 | 695 |
| In other packages, importing the slice | 301 (277 Robolectric) | not counted |

By directory (in the slice's packages): `ui/map` 147 (82 plain, 46 Robolectric, 19 Android classes), `ui/track` 12
(8, 2, 2), `ui/motion` 6 (1, 5, 0), `ui/theme` 6 (5, 1, 0), `ui/credits` 3 (0, 3, 0), `ui/backup` 3 (1, 1, 1),
`ui/route` 2 (2, 0, 0), `ui/adaptive` 2 (0, 1, 1). `ui/format` has none of its own.

**What could move with the code.** Of the 99 plain files, 70 import nothing from `java.*`; 29 do, 19 of them `java.io`
(18 of the 99 read a file by path, for example a style JSON or the night sprite sheets, which a simulator test would
have to reach another way). 89 of the 99 use `org.junit`, which a common test source set replaces with `kotlin.test`.
So about 70 plain files are candidates to move once their subject does, after the `org.junit` to `kotlin.test` change;
that each one's subject is itself shareable is per row of section 1, not checked file by file here.

**What does not move as it is:** the 59 Robolectric files and the 23 that use Android classes, 82 files with 613 tests,
are Android tests. The 301 files in other packages that import this slice are mostly `ui/availability` screen tests
(277 Robolectric) and belong to that slice's count; they are listed here only because they exercise this slice's
code. Whether the coordinate-touch tests `CLAUDE.md` asks for over a map live there or here was not checked
(unverified).

`ui/NoDropDownChevronsTest.kt`, in package `ui` itself, imports no slice package and is not counted; it reads
source files with `java.io.File`.

## 6. Things that need a decision or a design

Questions only; none is answered here. "Owner's" where it changes what a user sees or does, "planner's" where it is
how the port is built. Each names where it comes from.

**The owner's**
1. **Back on iOS.** Eight files hang behaviour on Android's Back (`androidx.activity`: `BackHandler` in
   `map/MapBubbleLayer.kt`, `map/MapTypePanel.kt`, `map/fanout/CrowdedStackBack.kt`, `map/fanout/MarkerFanOutState.kt`;
   the dispatcher owners in `motion/PageSlide.kt` and `motion/TabCrossfade.kt`): Back closes a bubble, a fan, the
   crowded list, the map type panel, a sliding page. An iPhone has no Back button. What closes each of these there:
   a close control on each, the edge swipe, or both?
2. **Toasts.** `credits/OpenMeteoCredit.kt` and `track/TrackExportPanel.kt` tell the user something with
   `android.widget.Toast`. iOS has no toast. What replaces it?
3. **The typeface.** `theme/Typography.kt` and `map/WaypointNameLayers.kt` use the bundled Noto Sans by `R.font`.
   Does the iOS app ship the same font, or use the system font?
4. **The theme.** `theme/Theme.kt` uses Material3's `MaterialExpressiveTheme`. Does the iOS app keep Material's look, or
   follow iPhone conventions where they differ? (This is the plan's phase D, "the designer's first job", narrowed to
   this slice.)
5. **Backup's two Android steps.** `backup/BackupSection.kt` asks for the notification permission and has the user
   choose a backup folder (`OpenDocumentTree`). The plan's open decision 3 already asks whether scheduled backup
   exists on iOS; if it does, is a chosen folder part of it there?

**The planner's**
6. **The map's seam.** `map/MapSlot.kt` already makes the map a slot the screen fills, with `SightingsMap` its only
   implementation (`map/MapSlot.kt:103`). Is the iOS map a second implementation of that slot, and on which side of it
   do the 27 `IF` files' platform halves sit?
7. **Imperative layers against a declarative wrapper.** The layer code calls MapLibre Android imperatively
   (`addSource`, `addLayerAbove`, `getLayer`, `PropertyFactory`; section A). If the iOS map goes through the Compose
   wrapper, layers are declared, not added, so the `IF` interfaces are shaped differently than if it goes through the
   iOS SDK. Which is decided first, the wrapper (phase A2) or the interface shape?
8. **The pattern workaround.** `map/PatternRelayout.kt` and `map/PatternRelayoutApply.kt` work around a fault named in
   `PatternRelayout.kt`'s KDoc as MapLibre Native 13.5.0's. `CLAUDE.md` rules out correction logic without data showing
   the case. Is it ported only once the fault is seen on iOS?
9. **The location puck.** The puck is MapLibre Android's `LocationComponent`, fed the app's own true heading through a
   `CompassEngine` (`map/NavigationView.kt:184`) and the app's position through a `LocationEngine`
   (`map/MapPosition.kt`). On iOS, is it MapLibre iOS's user-location view fed the same way, or a layer the app draws?
10. **Logging.** 40 files call `android.util.Log` directly; `domain/ErrorLog.kt:25` exists and 9 files here use it.
    The plan's B2 puts a logging interface first: is it `ErrorLog` widened (it has only `w`), or a new one?
11. **The two files over 800 lines,** `track/TrackRecordingViewModel.kt` (860) and `map/SightingsMap.kt` (801): split in
    Forager before they are ported, or ported and split on the way?
12. **Bundled night sprites.** `map/NightImageApply.kt` reads night sprite sheets from Android `assets`. Where do they
    live for iOS, and are they generated by the same build step?
13. **JVM-only calls with no import** (`String.format` in 5 files, `Math.` in 5, `.javaClass` in 3, `System.` in 2):
    a shared replacement, or each fixed where it stands?

## A. Additions the dispatch asked of this slice

### A.1 Screens and ViewModels

The slice holds no whole tab; the tabs' screens (`AvailabilityScreen` and the journal) are in `ui/availability` and
`ui/log`. What it holds are the map itself and the pages, cards and panels those screens compose.

| Name | File | What it shows |
|---|---|---|
| `SightingsMap` | `ui/map/SightingsMap.kt:147` | the map: basemap, overlays, markers, location dot, camera; the only implementation of `MapSlot` (`ui/map/MapSlot.kt:103`) |
| `CentrePinLocationPicker` (+ `...Overlay`, `...PopUp`) | `ui/map/CentrePinLocationPicker.kt:82`, `:290`, `:345` | a pin fixed at the map's centre to place a region, entry, waypoint or trip |
| `RouteCard` | `ui/route/RouteCard.kt:160` | the plotted or saved route's card over the map: stops, legs, totals, buttons |
| `SaveRouteDialog` | `ui/route/RouteDialogs.kt:60` | name and date for a plotted route |
| `MapTypePanel` | `ui/map/MapTypePanel.kt:67` | the basemap chooser the Layers button opens |
| `MapLegendChip` | `ui/map/MapLayersSheet.kt:157` | the colour-field legend over the map |
| `MapIconBar` | `ui/map/MapIconBar.kt:90` | the map's icon cluster |
| `MapBubbleLayer` / `MapFeatureBubble` / `CrowdedStackBubble` | `ui/map/MapBubbleLayer.kt:49`, `MapFeatureBubble.kt:39`, `CrowdedStackBubble.kt:66` | the bubble for a tapped map feature, and the list for a crowded spot |
| `JournalEntriesMapChip` | `ui/map/JournalEntriesChip.kt:108` | the Maps tab's chip for journal entries on the map |
| `SourcesAndCreditsPage`, `OpenSourceSoftwarePage` | `ui/credits/SourcesAndCreditsPages.kt:53`, `:146` | data-source credits; the open-source licence list |
| `BackupSection` | `ui/backup/BackupSection.kt:55` | the backup settings section and its prompts |
| `RestoreLoadingPage`, `BackupRestoreOverlay` | `ui/backup/RestoreLoadingPage.kt:85`, `:169` | the full page shown while a restore runs |
| `TrackExportList` | `ui/track/TrackExportPanel.kt:71` | kept tracks, each shareable as GPX |
| `ImportGpxButton` | `ui/track/ImportGpxButton.kt:25` | the GPX import button and its file picker |

**ViewModels: three.** None is an `AndroidViewModel`; none takes a `Context`.

| ViewModel | File | Holds | Android framework types it touches |
|---|---|---|---|
| `BackupViewModel` | `ui/backup/BackupViewModel.kt:126` | backup and restore state, the schedule, prompts | `androidx.lifecycle.ViewModel` only; runs its own scope on an injected dispatcher (default `Dispatchers.IO`), cancelled in `onCleared` (`:429`); files and the scheduler are behind project interfaces (`BackupFiles`, `BackupScheduler`) |
| `RoutePlottingViewModel` | `ui/route/RoutePlottingViewModel.kt:121` | the route being plotted, legs, save | `androidx.lifecycle.ViewModel`, `viewModelScope`; `java.time.LocalDate` |
| `TrackRecordingViewModel` | `ui/track/TrackRecordingViewModel.kt:102` | the recording, waypoints, the way home, watches | `androidx.lifecycle.ViewModel`, `viewModelScope`; `java.time.ZoneId`; `ui.log.PendingDeleteCommitScope` from another slice; location through the project's `LocationTracker` |

### A.2 MapLibre Android classes used by `ui/map`

Every `import org.maplibre...` line in the slice, by class, with the files that import it (35 files import at least one;
all are in `ui/map`, none in its subdirectories). Generated from the import lines; checked by `diff` of the class list
against `grep -h '^import org.maplibre' | sort -u` (43 classes, no difference).

| Class (import) | Files | Files that import it |
|---|---|---|
| `org.maplibre.android.maps.Style` | 23 | `MapPosition.kt`, `AppLinesUnderNames.kt`, `MapLocationDot.kt`, `FanOutRenderSignal.kt`, `SightingsMapState.kt`, `PatternRelayoutApply.kt`, `MapRouteStopAccent.kt`, `OverlayFeatures.kt`, `OfflineNightRecolourApply.kt`, `PlacementTransitions.kt`, `PlottedRouteLayers.kt`, `MapForecastCells.kt`, `MapStyleReads.kt`, `SightingsMap.kt`, `WaypointNameLayers.kt`, `RouteHomeLayers.kt`, `NightImageApply.kt`, `LiveLocationPuck.kt`, `OverlayLayerSetup.kt`, `TrailStyleApply.kt`, `FanOutLayers.kt`, `MapStyleReload.kt`, `ReferenceTrailsVisibility.kt` |
| `org.maplibre.android.maps.MapLibreMap` | 11 | `MapCameraMoves.kt`, `MapStackCamera.kt`, `MapLocationDot.kt`, `FanOutRenderSignal.kt`, `PlainMapNudge.kt`, `SightingsMapState.kt`, `LocateGlide.kt`, `SightingsMap.kt`, `NavigationView.kt`, `LiveLocationPuck.kt`, `FanOutLayers.kt` |
| `org.maplibre.android.style.layers.PropertyFactory` | 12 | `SightingDotStyle.kt`, `PatternRelayoutApply.kt`, `OfflineNightRecolourApply.kt`, `PlottedRouteLayers.kt`, `WaypointNameLayers.kt`, `RouteHomeLayers.kt`, `NightImageApply.kt`, `OverlayLayerSetup.kt`, `TrailStyleApply.kt`, `FanOutLayers.kt`, `ReferenceTrailsVisibility.kt`, `OverlayLineSpecs.kt` |
| `org.maplibre.android.location.modes.CameraMode` | 10 | `MapCameraMoves.kt`, `MapStackCamera.kt`, `MapListeners.kt`, `MapLocationDot.kt`, `PlainMapNudge.kt`, `MapDataRefresh.kt`, `SightingsMap.kt`, `SightingsMapLayout.kt`, `NavigationView.kt`, `LiveLocationPuck.kt` |
| `org.maplibre.android.style.expressions.Expression` | 10 | `SightingDotStyle.kt`, `OfflineNightRecolourApply.kt`, `ForecastCellLayer.kt`, `PlottedRouteLayers.kt`, `WaypointNameLayers.kt`, `RouteHomeLayers.kt`, `NightImageApply.kt`, `TrailStyleApply.kt`, `FanOutLayers.kt`, `OverlayLineSpecs.kt` |
| `org.maplibre.android.style.layers.SymbolLayer` | 10 | `AppLinesUnderNames.kt`, `OverlayFeatures.kt`, `OfflineNightRecolourApply.kt`, `PlottedRouteLayers.kt`, `WaypointNameLayers.kt`, `RouteHomeLayers.kt`, `NightImageApply.kt`, `OverlayLayerSetup.kt`, `TrailStyleApply.kt`, `FanOutLayers.kt` |
| `org.maplibre.android.style.layers.Property` | 8 | `PlottedRouteLayers.kt`, `WaypointNameLayers.kt`, `RouteHomeLayers.kt`, `OverlayLayerSetup.kt`, `TrailStyleApply.kt`, `FanOutLayers.kt`, `ReferenceTrailsVisibility.kt`, `OverlayLineSpecs.kt` |
| `org.maplibre.android.style.sources.GeoJsonSource` | 8 | `MapRouteStopAccent.kt`, `OverlayFeatures.kt`, `PlottedRouteLayers.kt`, `MapForecastCells.kt`, `WaypointNameLayers.kt`, `RouteHomeLayers.kt`, `OverlayLayerSetup.kt`, `FanOutLayers.kt` |
| `org.maplibre.geojson.FeatureCollection` | 7 | `OverlayFeatures.kt`, `ForecastCellLayer.kt`, `PlottedRouteLayers.kt`, `WaypointNameLayers.kt`, `RouteHomeLayers.kt`, `FanOutLayers.kt`, `OverlayLineSpecs.kt` |
| `org.maplibre.android.camera.CameraPosition` | 6 | `MapCameraMoves.kt`, `MapStackCamera.kt`, `PlainMapNudge.kt`, `LocateGlide.kt`, `MapDataRefresh.kt`, `NavigationView.kt` |
| `org.maplibre.android.style.layers.PropertyValue` | 6 | `SightingDotStyle.kt`, `PatternRelayoutApply.kt`, `OfflineNightRecolourApply.kt`, `WaypointNameLayers.kt`, `OverlayLayerSetup.kt`, `FanOutLayers.kt` |
| `org.maplibre.geojson.Feature` | 6 | `OverlayFeatures.kt`, `ForecastCellLayer.kt`, `PlottedRouteLayers.kt`, `WaypointNameLayers.kt`, `RouteHomeLayers.kt`, `FanOutLayers.kt` |
| `org.maplibre.geojson.Point` | 6 | `OverlayFeatures.kt`, `ForecastCellLayer.kt`, `PlottedRouteLayers.kt`, `WaypointNameLayers.kt`, `RouteHomeLayers.kt`, `FanOutLayers.kt` |
| `org.maplibre.android.camera.CameraUpdateFactory` | 5 | `MapStackCamera.kt`, `LocateGlide.kt`, `SightingsMap.kt`, `NavigationView.kt`, `LiveLocationPuck.kt` |
| `org.maplibre.android.maps.MapView` | 5 | `MapListeners.kt`, `FanOutRenderSignal.kt`, `SightingsMapState.kt`, `PatternRelayoutApply.kt`, `SightingsMap.kt` |
| `org.maplibre.android.style.layers.LineLayer` | 5 | `OfflineNightRecolourApply.kt`, `PlottedRouteLayers.kt`, `RouteHomeLayers.kt`, `FanOutLayers.kt`, `OverlayLineSpecs.kt` |
| `org.maplibre.android.style.layers.FillLayer` | 4 | `PatternRelayoutApply.kt`, `OfflineNightRecolourApply.kt`, `NightImageApply.kt`, `OverlayLayerSetup.kt` |
| `org.maplibre.geojson.LineString` | 4 | `OverlayFeatures.kt`, `PlottedRouteLayers.kt`, `RouteHomeLayers.kt`, `FanOutLayers.kt` |
| `org.maplibre.android.style.layers.CircleLayer` | 3 | `PlottedRouteLayers.kt`, `OverlayLayerSetup.kt`, `FanOutLayers.kt` |
| `org.maplibre.android.style.layers.Layer` | 3 | `AppLinesUnderNames.kt`, `OfflineNightRecolourApply.kt`, `OverlayLayerSetup.kt` |
| `org.maplibre.android.location.CompassEngine` | 2 | `NavigationView.kt`, `LiveLocationPuck.kt` |
| `org.maplibre.android.location.LocationComponent` | 2 | `LiveLocationCameraRestore.kt`, `NavigationView.kt` |
| `org.maplibre.android.location.LocationComponentOptions` | 2 | `PlainMapNudge.kt`, `LiveLocationPuck.kt` |
| `org.maplibre.android.location.OnLocationCameraTransitionListener` | 2 | `LiveLocationCameraRestore.kt`, `NavigationView.kt` |
| `org.maplibre.geojson.Polygon` | 2 | `OverlayFeatures.kt`, `ForecastCellLayer.kt` |
| `org.maplibre.android.geometry.LatLng` | 7 (6 of them as `MapLibreLatLng`) | `MapCameraMoves.kt`, `MapStackCamera.kt`, `FanOutRenderSignal.kt`, `SightingsMapState.kt`, `LocateGlide.kt`, `MapDataRefresh.kt`, `FanOutLayers.kt` |
| `org.maplibre.android.geometry.LatLngBounds` | 1 | `MapCameraMoves.kt` |
| `org.maplibre.android.location.CompassListener` | 1 | `NavigationView.kt` |
| `org.maplibre.android.location.LocationComponentActivationOptions` | 1 | `LiveLocationPuck.kt` |
| `org.maplibre.android.location.OnCameraTrackingChangedListener` | 1 | `NavigationView.kt` |
| `org.maplibre.android.location.engine.LocationEngine` | 1 | `MapPosition.kt` |
| `org.maplibre.android.location.engine.LocationEngineCallback` | 1 | `MapPosition.kt` |
| `org.maplibre.android.location.engine.LocationEngineRequest` | 1 | `MapPosition.kt` |
| `org.maplibre.android.location.engine.LocationEngineResult` | 1 | `MapPosition.kt` |
| `org.maplibre.android.location.modes.RenderMode` | 1 | `LiveLocationPuck.kt` |
| `org.maplibre.android.style.layers.BackgroundLayer` | 1 | `OfflineNightRecolourApply.kt` |
| `org.maplibre.android.style.layers.HillshadeLayer` | 1 | `TrailStyleApply.kt` |
| `org.maplibre.android.style.layers.RasterLayer` | 1 | `TrailStyleApply.kt` |
| `org.maplibre.android.style.layers.TransitionOptions` | 1 | `PlacementTransitions.kt` |
| `org.maplibre.android.style.sources.RasterSource` | 1 | `TrailStyleApply.kt` |
| `org.maplibre.android.style.sources.TileSet` | 1 | `TrailStyleApply.kt` |
| `org.maplibre.android.tile.TileOperation` | 1 | `MapListeners.kt` |
| `org.maplibre.android.utils.BitmapUtils` | 1 | `MapPosition.kt` |

**Nested types used without their own import** (code lines only, comments excluded): `Style.Builder` in
`MapStyleReload.kt` and `TrailStyleApply.kt`; `MapView.OnDidFinishRenderingFrameListener` in `FanOutRenderSignal.kt`,
`MapListeners.kt`, `PatternRelayoutApply.kt`; `MapLibreMap.CancelableCallback` in `MapStackCamera.kt` and
`NavigationView.kt`; `MapView.OnTileActionListener` in `MapListeners.kt`; `MapView.OnSpriteLoadedListener` and
`OnSpriteErrorListener` in `PatternRelayoutApply.kt`; `MapLibreMap.OnCameraMoveStartedListener` in `MapCameraMoves.kt`.

**Calls on those classes, by occurrence over `ui/map`** (`grep -rhoE` and `uniq -c`; includes comments, so a guide to
weight, not an exact count): `.locationComponent` 42, `.uiSettings` 15, `.getLayer` 14, `.projection` 11,
`.addLayerAbove` 11, `.queryRenderedFeatures` 8, `.addSource` 8, `.easeCamera` 6, `.addLayer` 6, `.addImage` 6,
`.setStyle` 3, `.addLayerBelow` 3, `.snapshot` 2, `.moveCamera` 2. Listeners added: camera idle, move, move started,
camera tracking changed, map click, long click, fling, did-finish-rendering-frame, did-fail-loading-map, tile action,
sprite loaded, sprite error.

Not in this slice: MapLibre's start-up (`initializeMapLibre`) and the style URLs are in the app's top-level `map`
package (section 4), which another slice maps.

### A.3 Resources by `R.`

`grep -nE '(^|[^A-Za-z0-9_.])R\.[a-z]+\.'` over the slice; five files, nine references.

| File | Count | References |
|---|---|---|
| `ui/theme/Typography.kt` | 3 | `R.font.notosans_regular`, `R.font.notosans_medium`, `R.font.notosans_bold` (lines 21-23) |
| `ui/map/MapStartGate.kt` | 2 | `R.string.map_start_failed` (69), `R.string.map_start_try_again` (75) |
| `ui/map/MapPosition.kt` | 2 | `R.drawable.puck_approximate`, `R.drawable.puck_last_known` (both on line 85) |
| `ui/map/WaypointNameLayers.kt` | 1 | `R.font.notosans_medium` (196) |
| `ui/backup/RestoreLoadingPage.kt` | 1 | `R.mipmap.ic_launcher` (108) |

Two files read Android `assets` without `R.`: `ui/map/NightImageApply.kt:65`, `:68` (night sprite JSON and PNG) and
`ui/credits/SoftwareCredits.kt:97-98` (`credits/software.json` and the licence texts). Every other user-facing string in
the slice is a Kotlin string literal, not a resource (only two `R.string` references exist; not checked string by
string).

## 7. Disclosures

### Confirmed against inferred

**Confirmed, by a command whose output is quoted or summarised above:** the file list and its count (176); each
file's line count, import lines, fully qualified `android.`/`java.` names, JVM-only calls and `R.` references; the
family counts and rankings in section 3; the package dependencies and cycles in section 4 (from import lines); the
MapLibre class list (checked by `diff` against the raw imports); the `R.` table; the test counts in section 5, as the
regexes there define the categories; the ViewModels' supertypes and constructor lines.

**Inferred, by reading:** every row's **class** and its "what it wraps" note. For each of the 176 files the reading was
its first KDoc block, its top-level declarations, and, for the 84 files `plat.py` (scratchpad) selected by a platform import, the
number of code lines naming a platform symbol; bodies were read in part for `map/NavigationView.kt`, `map/TrueHeading.kt`,
`map/MapReturnCover.kt`, `map/NoSignalTrailMap.kt`, `map/MapChrome.kt`, `map/MapSlot.kt`, the three ViewModels, and
every line the JVM-only search matched. No file was read line by line. No row was classed from its imports alone, so
none is marked `(imports only)`; the `IF`/`IOS` boundary for the MapLibre files is the judgement most likely to move
on a full read.

**Inferred, not checked against any library:** that every Compose import counted "CMP" exists in the Compose
Multiplatform version the iOS app will pin (judged by package, not by symbol or version; `MaterialExpressiveTheme` and
`MotionScheme` in `theme/Theme.kt` are the likeliest to be missing); that `androidx.lifecycle` ViewModel,
`viewModelScope`, `LocalLifecycleOwner` and `repeatOnLifecycle`, and `androidx.navigationevent`, have multiplatform
artifacts that cover iOS; the same-package dependency check in section 4 (name matching, a heuristic).

### Could not determine

- The MapLibre iOS SDK or Compose-wrapper counterpart of each class in A.2. Nothing outside the export was read, and
  no web source was consulted.
- Whether the fault `map/PatternRelayout.kt` works around happens on MapLibre iOS.
- Which slice file each of the 301 tests in other packages exercises; and whether any test framework this slice uses
  has a counterpart on iOS (`kotlin.test` replacing `org.junit` is the one assumed).
- Whether any `S0` row is shareable in practice: 21 of 41 import other app packages (14 `domain`), which another slice
  maps.
- How many user-facing strings the slice holds: they are literals, and they were not counted.

### Premises in the brief or the plan that were wrong, or are now out of date

- **The brief's `S0` test, "no import outside Kotlin's common library and kotlinx ... read from the file's own import
  lines", passes files that do not compile off the JVM.** Calls such as `String.format` on a format string,
  `Math.toRadians`, `System.nanoTime` and `.javaClass` need no import. By import lines alone, `map/RasterShaderModel.kt`,
  `map/NightImageSwitch.kt` and `map/PatternRelayout.kt` read as `S0`; each is `S1` here for that reason. Section 1's
  JVM-only column is filled for 17 files; for 5 of them (those three, `map/CentrePinLocationPicker.kt` and
  `map/MapBubbleOutline.kt`) it is the only thing an import-only reading would miss entirely. The other three slices' tables may carry the same gap.
- **The plan's counts are older than `f29db48`** (the brief says so): the plan has `ui` at 441 files; `find ui -name
  '*.kt' | wc -l` prints 449 now. The plan's per-dependency counts (Android logging 98, MapLibre 39, Compose 267) are
  whole-app figures this slice cannot check; in this slice they are 40, 35 and 97 files.
- **The plan's row 20, "Jetpack Compose ... shared, on Compose Multiplatform",** holds for 45 of this slice's 82 `UI`
  files as they stand; the other 37 name an Android-only piece (section 3).
- Nothing in the brief's description of the slice was wrong: `ui` has no Kotlin file of its own, `ui/map` is 117 files
  and the slice is 176.

### Decided beyond scope

- **The class rules** stated at the head of section 1: a file with Compose types and no `@Composable` is `UI`; a
  ViewModel whose only other blocker is `androidx.lifecycle` is `S1`; pure-plus-MapLibre is `IF`, MapLibre-only or an
  adaptor for an existing project interface is `IOS`.
- **A column the brief did not ask for,** JVM-only calls with no import, because of the premise above.
- **Section A's placement and lettering,** so the brief's numbered parts keep their numbers.
- **Corrections to my own earlier parts were made in place and marked** (part 3's `ErrorLog` count in part 4, part 4's
  `fanout` reason in part 5, a part 5 claim marked unverified in part 6), each with a note in the text and in the
  commit message, rather than left standing.
- **Reads outside the slice's directories:** `domain/ErrorLog.kt` (lines 1-40) and a `grep` for `ErrorLog` across the
  app, to say what logging interface already exists; and `tests.py` read the import lines of every test file under
  `app/src/test`, `testDebug` and `androidTest`, including the other slices', to find which import this slice. The
  file counts of `ui/availability` (183) and `ui/log` (90) were listed, not read. Nothing else outside the slice, the
  brief, the plan's section 3 and the two `CLAUDE.md` files was opened.
- **Commit attribution:** every commit ends with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`, as the brief
  rules, although this session's own default would have added a model name and a session link; the brief forbids both.
