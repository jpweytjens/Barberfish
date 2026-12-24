package com.jpweytjens.barberfish.extension

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.toArgb
import com.jpweytjens.barberfish.BarberfishApplication
import com.jpweytjens.barberfish.BuildConfig
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.AvgHRField
import com.jpweytjens.barberfish.datatype.AvgPowerField
import com.jpweytjens.barberfish.datatype.AvgSpeedField
import com.jpweytjens.barberfish.datatype.BarberfishBase
import com.jpweytjens.barberfish.datatype.CadenceField
import com.jpweytjens.barberfish.datatype.ETAField
import com.jpweytjens.barberfish.datatype.ETAKind
import com.jpweytjens.barberfish.datatype.EffortField
import com.jpweytjens.barberfish.datatype.ElevationSparklineField
import com.jpweytjens.barberfish.datatype.GradeField
import com.jpweytjens.barberfish.datatype.HRField
import com.jpweytjens.barberfish.datatype.HRMaxPercentField
import com.jpweytjens.barberfish.datatype.HRZoneField
import com.jpweytjens.barberfish.datatype.HUDField
import com.jpweytjens.barberfish.datatype.LapAvgHRField
import com.jpweytjens.barberfish.datatype.LapPowerField
import com.jpweytjens.barberfish.datatype.LastLapAvgHRField
import com.jpweytjens.barberfish.datatype.MaxHRField
import com.jpweytjens.barberfish.datatype.MaxPowerField
import com.jpweytjens.barberfish.datatype.NPField
import com.jpweytjens.barberfish.datatype.PowerField
import com.jpweytjens.barberfish.datatype.PowerZoneField
import com.jpweytjens.barberfish.datatype.RouteRemainingField
import com.jpweytjens.barberfish.datatype.SpeedField
import com.jpweytjens.barberfish.datatype.TimeField
import com.jpweytjens.barberfish.datatype.TimeKind
import com.jpweytjens.barberfish.datatype.ValueField
import com.jpweytjens.barberfish.datatype.ValueKind
import com.jpweytjens.barberfish.datatype.WindField
import com.jpweytjens.barberfish.datatype.shared.FollowedRoute
import com.jpweytjens.barberfish.datatype.shared.GradeMapLog
import com.jpweytjens.barberfish.datatype.shared.LatLng
import com.jpweytjens.barberfish.datatype.shared.RerouteRed
import com.jpweytjens.barberfish.datatype.shared.cumulativeDistancesM
import com.jpweytjens.barberfish.datatype.shared.decodeElevationPolyline
import com.jpweytjens.barberfish.datatype.shared.decodeGpsPolyline
import com.jpweytjens.barberfish.datatype.shared.followedRoute
import com.jpweytjens.barberfish.datatype.shared.forecastClock
import com.jpweytjens.barberfish.datatype.shared.isForecastStale
import com.jpweytjens.barberfish.datatype.shared.whileOn
import com.jpweytjens.barberfish.datatype.shared.windAt
import com.jpweytjens.barberfish.log.LogComponent
import com.jpweytjens.barberfish.log.karooModel
import com.jpweytjens.barberfish.log.logKarooContext
import com.jpweytjens.barberfish.map.CASING_COLOR
import com.jpweytjens.barberfish.map.CASING_SETTLE_MS
import com.jpweytjens.barberfish.map.ChevronZoomBand
import com.jpweytjens.barberfish.map.EffectiveGradeMapTuning
import com.jpweytjens.barberfish.map.GRADE_MAP_REJOIN_CASING_ID
import com.jpweytjens.barberfish.map.GRADE_MAP_REJOIN_ID
import com.jpweytjens.barberfish.map.GradeMapChevronController
import com.jpweytjens.barberfish.map.GradeMapController
import com.jpweytjens.barberfish.map.GradeMapLayerPlanner
import com.jpweytjens.barberfish.map.GradeMapProgress
import com.jpweytjens.barberfish.map.GradeMapSpecs
import com.jpweytjens.barberfish.map.RejoinSpecs
import com.jpweytjens.barberfish.map.RideVisibility
import com.jpweytjens.barberfish.map.RouteIndex
import com.jpweytjens.barberfish.map.WindSockController
import com.jpweytjens.barberfish.map.buildGradeMapSpecs
import com.jpweytjens.barberfish.map.buildGradedRejoinSpecs
import com.jpweytjens.barberfish.map.buildRejoinSpecs
import com.jpweytjens.barberfish.map.buildRouteIndex
import com.jpweytjens.barberfish.map.chevronIconLengthM
import com.jpweytjens.barberfish.map.emitLayerBatches
import com.jpweytjens.barberfish.map.gradeChevronDrawable
import com.jpweytjens.barberfish.map.gradeMapRejoinChevronId
import com.jpweytjens.barberfish.map.gradeMapRejoinSegmentId
import com.jpweytjens.barberfish.map.gradeMapRouteKey
import com.jpweytjens.barberfish.map.lineCapTrimM
import com.jpweytjens.barberfish.map.metresPerPixel
import com.jpweytjens.barberfish.map.nativeChevronWindowHalfM
import com.jpweytjens.barberfish.map.polylineAxisProgressM
import com.jpweytjens.barberfish.map.resolveGradeMapTuning
import com.jpweytjens.barberfish.map.selectChevrons
import com.jpweytjens.barberfish.map.windSockBands
import com.jpweytjens.barberfish.map.windSockSymbol
import com.jpweytjens.barberfish.road.MatchedRoadLine
import com.jpweytjens.barberfish.road.RejoinFollower
import com.jpweytjens.barberfish.road.RejoinRoad
import com.jpweytjens.barberfish.road.RejoinTarget
import com.jpweytjens.barberfish.road.RoadFollower
import com.jpweytjens.barberfish.road.RoadMatcher
import com.jpweytjens.barberfish.road.RouteLine
import com.jpweytjens.barberfish.road.ValhallaRoadMatcher
import com.jpweytjens.barberfish.road.rejoinRoad
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.extension.KarooExtension
import io.hammerhead.karooext.internal.Emitter
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.MapEffect
import io.hammerhead.karooext.models.OnLocationChanged
import io.hammerhead.karooext.models.OnMapZoomLevel
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.Symbol
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import timber.log.Timber

// Chevron cadence: on-device-tunable placeholders driving placeChevronsByCadence's
// intensity blend of grade magnitude and grade change.
private const val CHEVRON_SPACING_MAX_PX = 130.0 // sparse ceiling (intensity 0)
private const val CHEVRON_SPACING_MIN_PX = 34.0 // dense floor (intensity 1)
private const val CHEVRON_GRADE_FULL_PCT = 15.0
private const val CHEVRON_CHANGE_WINDOW_M = 60.0
private const val CHEVRON_CHANGE_FULL_PCT_PER_M = 0.2

// Chevron icon height in dp — keep in sync with ic_climber_chevron_f0d800.xml. Drives the
// collision-dedup spacing so chevrons never overlap regardless of zoom.
private const val CHEVRON_ICON_HEIGHT_DP = 16f

// Zoom assumed until the map reports one, so the overlay builds on route load. Provisional:
// the first real zoom replaces it whatever band it lands in.
private const val SEED_ZOOM = 15.0

// Screen radius in pixels beyond which a ridden repeated visit is out of view and may hide. The
// Karoo 3 screen is 480 by 800 px, so this exceeds every visible distance from the rider.
private const val VIEW_RADIUS_PX = 800.0

// Route distance in pixels past the rider's progress within which chevrons draw, so a later leg
// that passes close by on the ground shows no marks until it is nearly next.
private const val CHEVRON_LOOKAHEAD_PX = 800.0

// Order matches extension_info.xml — keep in sync when adding fields.
// Top-level so the instrumented preview-render harness can iterate every field.
fun barberfishDataTypes(karooSystem: KarooSystemService): List<BarberfishBase<*>> =
    listOf(
        HUDField(karooSystem, HUDField.TYPE_ID),
        HUDField(karooSystem, HUDField.COMPACT_TYPE_ID),
        // Power
        PowerField(karooSystem),
        AvgPowerField(karooSystem),
        NPField(karooSystem),
        LapPowerField(karooSystem, isLastLap = false),
        LapPowerField(karooSystem, isLastLap = true),
        PowerZoneField(karooSystem),
        MaxPowerField(karooSystem),
        // HR
        HRField(karooSystem),
        AvgHRField(karooSystem),
        LapAvgHRField(karooSystem),
        LastLapAvgHRField(karooSystem),
        HRMaxPercentField(karooSystem),
        MaxHRField(karooSystem),
        HRZoneField(karooSystem),
        // Speed
        SpeedField(karooSystem),
        AvgSpeedField(karooSystem, includePaused = true),
        AvgSpeedField(karooSystem, includePaused = false),
        // Other
        CadenceField(karooSystem),
        WindField(karooSystem),
        GradeField(karooSystem),
        ElevationSparklineField(karooSystem),
        // Distance & route-remaining
        ValueField(karooSystem, ValueKind.DISTANCE),
        ValueField(karooSystem, ValueKind.DISTANCE_REMAINING),
        ValueField(karooSystem, ValueKind.ELEVATION_REMAINING),
        ValueField(karooSystem, ValueKind.DESCENT_REMAINING),
        EffortField(karooSystem),
        RouteRemainingField(karooSystem),
        // Time
        TimeField(karooSystem, TimeKind.TOTAL),
        TimeField(karooSystem, TimeKind.RIDING),
        TimeField(karooSystem, TimeKind.PAUSED),
        TimeField(karooSystem, TimeKind.LAP),
        TimeField(karooSystem, TimeKind.LAST_LAP),
        ETAField(karooSystem, ETAKind.REMAINING_RIDE_TIME),
        ETAField(karooSystem, ETAKind.TIME_TO_DESTINATION),
        ETAField(karooSystem, ETAKind.TIME_OF_ARRIVAL),
        TimeField(karooSystem, TimeKind.TIME_TO_SUNRISE),
        TimeField(karooSystem, TimeKind.TIME_TO_SUNSET),
        TimeField(karooSystem, TimeKind.TIME_TO_CIVIL_DAWN),
        TimeField(karooSystem, TimeKind.TIME_TO_CIVIL_DUSK),
    )

// Most of the class is startMap, the whole grade map; it moves into its own class in v6.
@Suppress("LargeClass")
class BarberfishExtension : KarooExtension("barberfish", BuildConfig.VERSION_NAME) {

    private lateinit var karooSystem: KarooSystemService

    override val types by lazy { barberfishDataTypes(karooSystem) }

    // Records every profile the Karoo reports as active, for the per-profile HUD. Lives as long
    // as the service, so swiping through the home-screen carousel discovers every profile.
    private val discoveryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var discoveryJob: Job? = null
    private var karooContextJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        karooSystem = KarooSystemService(applicationContext)
        karooSystem.connect {
            Timber.tag(LogComponent.APP.key)
                .i("Karoo connected: %s", karooModel(karooSystem.hardwareType))
            if (discoveryJob?.isActive != true) {
                discoveryJob = discoveryScope.launch {
                    karooSystem.streamActiveRideProfile().collect {
                        // A failed write must not crash the extension, which hosts every field,
                        // nor stop discovery: log it and wait for the next sighting.
                        try {
                            applicationContext.recordActiveProfile(it.profile.id, it.profile.name)
                        } catch (e: IOException) {
                            Timber.w(e, "Could not record the active profile")
                        }
                    }
                }
            }
            if (karooContextJob?.isActive != true) {
                karooContextJob = discoveryScope.launch {
                    applicationContext.logKarooContext(
                        karooSystem,
                        (application as BarberfishApplication).debugLog,
                    )
                }
            }
            if (rejoinJob?.isActive != true) {
                rejoinJob = roadScope.launch {
                    rejoinWanted().collect { rejoinFollower.follow(it) }
                }
            }
            if (updateJob == null) {
                updateJob = discoveryScope.launch { checkForUpdate(karooSystem) }
            }
        }
    }

    // One update check per service start: the store binds the service at boot.
    private var updateJob: Job? = null

    // Matches the followed route to the road for the grade map. Lives as long as the service,
    // so a map page reopened on the same route keeps the road already matched (a piece takes
    // seconds), and matching carries on while the map page is closed.
    private val roadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // One engine at a time: both followers take this one lock around every match.
    private val oneMatch = Mutex()
    private val roadFollower by lazy {
        RoadFollower(
            roadMatcherFactory(applicationContext),
            roadScope,
            roadWanted(),
            oneMatch = oneMatch,
        )
    }

    // The process's one writer of [rejoinRoad].
    private val rejoinFollower by lazy {
        RejoinFollower(roadMatcherFactory(applicationContext), roadScope, oneMatch)
    }
    private var rejoinJob: Job? = null

    // The one statement of when the rejoin line is matched: while the rider is off a loaded route
    // and Barberfish may read the Karoo's files, grade map on or off. Navigation is read only
    // while files may be read, so with the switch off the service holds no consumer for it.
    // The permissions are re-read only when the files config changes, which is enough: Android
    // restarts the process when access is granted.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun rejoinWanted(): Flow<RejoinTarget?> =
        applicationContext.streamKarooFilesConfig().flatMapLatest { files ->
            if (!applicationContext.mayReadKarooFiles(files.enabled)) {
                flowOf(null)
            } else {
                karooSystem.streamNavigationState().map { nav ->
                    nav.state
                        .followedRoute()
                        ?.takeIf { it.destination == null }
                        ?.let { route ->
                            route.rejoinPolyline?.let {
                                RejoinTarget(
                                    rejoinPolyline = it,
                                    route = RouteLine(route.polyline, route.reversed),
                                    routeElevationPolyline = route.elevationPolyline,
                                )
                            }
                        }
                }
            }
        }

    // The one statement of when a road is followed: the route being ridden, while the grade map
    // is on and Barberfish may read the Karoo's files. The follower reads it in the service's own
    // scope and stops when it names anything else, with a map page open or not.
    private fun roadWanted(): Flow<RouteLine?> =
        combine(
            applicationContext.streamGradeMapConfig(),
            applicationContext.streamKarooFilesConfig(),
            karooSystem.streamNavigationState(),
        ) { config, files, nav ->
            nav.state
                .followedRoute()
                ?.takeIf { config.enabled && applicationContext.mayReadKarooFiles(files.enabled) }
                ?.let { RouteLine(it.polyline, it.reversed) }
        }

    override fun onDestroy() {
        roadFollower.stop()
        rejoinFollower.stop()
        roadScope.cancel()
        discoveryScope.cancel()
        karooSystem.disconnect()
        super.onDestroy()
    }

    // The route index is a property of the route geometry and direction; it is built once per
    // route identity and shared by every rebuild. Visibility lives with it. Both outlive one map
    // session, so a map page reopened on the same route does not rebuild the index (2 s on a
    // 295 km route) or forget which visits are hidden. Touched only from the startMap job.
    private var routeIndex: RouteIndex? = null
    private var routeIndexKey: Long? = null
    private var visibility: RideVisibility? = null

    override fun startMap(emitter: Emitter<MapEffect>) {
        Timber.tag(LogComponent.GRADEMAP.key).d("startMap invoked")
        val layerPlanner = GradeMapLayerPlanner()
        val chevronController = GradeMapChevronController()
        val rejoinController = GradeMapController(casingId = GRADE_MAP_REJOIN_CASING_ID)
        val rejoinChevronController = GradeMapChevronController(::gradeMapRejoinChevronId)
        val zoomBand = ChevronZoomBand()
        val xdpi = applicationContext.resources.displayMetrics.xdpi
        val density = applicationContext.resources.displayMetrics.density
        val scope = CoroutineScope(Dispatchers.IO)
        val job: Job = scope.launch {
            // The rideapp keeps drawn map symbols across extension process death and startMap
            // restarts, and this generation's controllers know nothing about them. Seed the
            // controllers with the id ranges the last emission minted, so their first diff
            // hides whatever a dead predecessor left painted.
            var drawnIdSpans = applicationContext.streamGradeMapDrawnIdSpans().first()
            layerPlanner.assumeStale(drawnIdSpans.segments)
            chevronController.assumeStale(drawnIdSpans.chevrons)
            // The solid rejoin fill has one fixed id; hiding it when nothing is painted is a
            // no-op. The graded band's pieces are positional, bounded by their stored span.
            rejoinController.assumeStale(
                setOf(GRADE_MAP_REJOIN_ID) +
                    (0 until drawnIdSpans.rejoinSegments).map(::gradeMapRejoinSegmentId)
            )
            rejoinChevronController.assumeStale(drawnIdSpans.rejoinChevrons)
            // Invariant: the persisted spans always cover the painted ids, whatever instant
            // the process dies. Raised to the ceiling of old and new before a draw, settled
            // to the exact spans after it, zeroed after a clear.
            suspend fun persistDrawnIdSpans(spans: GradeMapDrawnIdSpans) {
                if (spans != drawnIdSpans) {
                    applicationContext.saveGradeMapDrawnIdSpans(spans)
                    drawnIdSpans = spans
                }
            }
            // Branch A: config + nav (changes rarely — route load, settings edit).
            // Seven flows: combine takes five with their types, so the Karoo files switch joins
            // the grade map config first, and the rejoin line's road joins the route's.
            val configNavFlow =
                combine(
                    combine(
                        applicationContext.streamGradeMapConfig(),
                        applicationContext.streamKarooFilesConfig(),
                        ::Pair,
                    ),
                    applicationContext.streamFieldSparklineConfig(),
                    applicationContext.streamZoneConfig(),
                    karooSystem.streamNavigationState(),
                    combine(roadFollower.line, rejoinRoad, ::Pair),
                ) { (gradeMapCfg, filesCfg), sparklineCfg, zoneCfg, navEvent, (road, rejoin) ->
                    // Resolve sparkline-sync here so the signature() below hashes the
                    // effective tuning and a sparkline edit triggers a rebuild while synced.
                    val eff = resolveGradeMapTuning(gradeMapCfg, sparklineCfg, zoneCfg.gradePalette)
                    GradeMapConfigInputs(
                        enabled = gradeMapCfg.enabled,
                        chevronBlend = gradeMapCfg.chevronBlend,
                        width = gradeMapCfg.width,
                        palette = zoneCfg.gradePalette,
                        tuning = eff,
                        route = navEvent.state.followedRoute(),
                        followRoad = filesCfg.enabled,
                        road = road.takeIf { filesCfg.enabled },
                        rejoinRoad = rejoin,
                    )
                }
            // Branch B: zoom + location (changes on every GPS tick / map interaction).
            // onStart seeds defaults so the combine fires immediately on route load even
            // before the first location fix.
            //
            // The zoom is frozen per integer band before the combine, never inside it: the
            // band's provisional-seed rule must see one call per zoom emission, and a
            // location tick arriving with an unchanged zoom would otherwise spend it.
            val zoomFlow =
                karooSystem
                    .consumerFlow<OnMapZoomLevel>()
                    .map { it.zoomLevel }
                    .onStart { emit(SEED_ZOOM) }
                    .map { zoomBand.effectiveZoom(it) }
                    .distinctUntilChanged()
            val viewportFlow =
                combine(
                    zoomFlow,
                    karooSystem.consumerFlow<OnLocationChanged>().onStart {
                        emit(OnLocationChanged(0.0, 0.0, null))
                    },
                ) { zoom, loc ->
                    ViewportInputs(zoom, loc.lat, loc.lng)
                }

            val progressLatch = GradeMapProgress()
            val gradeMapLog = GradeMapLog()
            var lastRoute: FollowedRoute? = null
            // Distance samples carry no route identity, so a sample queued behind a route
            // change was computed against the old route; fed to the fresh latch it would
            // commit a bogus monotonic jump on the new one. Hold ticks briefly after every
            // reset until the stream reflects the new route.
            var progressSettleUntilMs = 0L
            var drawing: RouteDrawing? = null
            // The rider's last fix, for the out-of-view clause; null until the first one.
            var riderFix: LatLng? = null

            suspend fun drawRoute(d: RouteDrawing) {
                d.visibility.update(
                    polylineAxisProgressM(
                        progressLatch.progressM,
                        d.sdkRouteDistanceM,
                        d.index.lengthM,
                    ),
                    riderFix,
                    d.viewRadiusM,
                )
                val pieces = d.specs.polylines.filter { d.visibility.pieceDrawable(it.visitKey) }
                val batches = layerPlanner.plan(pieces, d.width.fillDp, d.width.casingDp)
                gradeMapLog.draw(
                    progressM = progressLatch.progressM,
                    pieces = pieces.size,
                    ofPieces = d.specs.polylines.size,
                    batches = batches.size,
                    hiddenVisits = d.visibility.hiddenVisits.size,
                )
                val emitStartMs = System.currentTimeMillis()
                emitLayerBatches(emitter, batches)
                // Without the settle waits, which are there by design.
                val settledMs = batches.count { it.settleAfter } * CASING_SETTLE_MS
                gradeMapLog.sent(
                    effects = batches.sumOf { it.effects.size },
                    tookMs = System.currentTimeMillis() - emitStartMs - settledMs,
                )
                chevronController.emit(
                    emitter,
                    selectChevrons(
                        d.specs.chevrons,
                        d.visibility,
                        d.collisionRadiusM,
                        // Before the first fix, the window sits on the route start.
                        riderFix ?: d.index.gps.first(),
                        d.viewRadiusM,
                        d.chevronLookaheadM,
                    ),
                    d.iconRes,
                )
            }
            val rebuildFlow =
                configNavFlow
                    .combine(viewportFlow) { cfg, vp -> GradeMapRebuild(cfg, vp) }
                    .distinctUntilChanged { prev, next ->
                        prev.inputs.signature() == next.inputs.signature() &&
                            prev.viewport.bucketedSignature() == next.viewport.bucketedSignature()
                    }
            // Progress alone never triggers a rebuild: a tick costs a HideSymbols batch, nothing
            // else. The latch's bucketing keeps ticks rare; extra samples return false and stop
            // here.
            val progressFlow =
                karooSystem.streamDataFlow(DataType.Type.DISTANCE_TO_DESTINATION).map { state ->
                    val streaming = state as? StreamState.Streaming
                    GradeMapProgressTick(
                        distanceToDestinationM =
                            streaming
                                ?.dataPoint
                                ?.values
                                ?.get(DataType.Field.DISTANCE_TO_DESTINATION),
                        onRoute =
                            streaming?.dataPoint?.values?.get(DataType.Field.ON_ROUTE)?.let {
                                it >= 0.5
                            } ?: true,
                    )
                }
            val locationFlow =
                karooSystem.consumerFlow<OnLocationChanged>().map {
                    GradeMapLocationTick(LatLng(it.lat, it.lng))
                }
            // Withdraws everything this generation drew and persists that nothing is painted.
            suspend fun clearDrawing() {
                drawing = null
                emitLayerBatches(emitter, layerPlanner.clearAll())
                chevronController.clearAll(emitter)
                rejoinController.clearAll(emitter)
                rejoinChevronController.clearAll(emitter)
                persistDrawnIdSpans(GradeMapDrawnIdSpans())
            }
            // Off: no nav, GPS, zoom or distance streams, only one event that clears the map.
            applicationContext
                .streamGradeMapConfig()
                .whileOn({ it.enabled }, off = GradeMapOff) {
                    merge(rebuildFlow, progressFlow, locationFlow)
                }
                .collect { event ->
                    when (event) {
                        GradeMapOff -> {
                            // A disable keeps the latch, since the route identity is unchanged.
                            lastRoute = null
                            clearDrawing()
                        }
                        is GradeMapProgressTick -> {
                            val route = lastRoute ?: return@collect
                            if (System.currentTimeMillis() < progressSettleUntilMs) return@collect
                            val advanced =
                                progressLatch.advance(
                                    event.distanceToDestinationM,
                                    event.onRoute,
                                    route.distanceM,
                                )
                            if (advanced) {
                                gradeMapLog.progress(progressLatch.progressM)
                                drawing?.let { drawRoute(it) }
                            } else {
                                progressLatch.heldM?.let {
                                    Timber.tag(LogComponent.GRADEMAP.key)
                                        .d(
                                            GRADEMAP_PROGRESS_HELD_LOG,
                                            it.toInt(),
                                            event.distanceToDestinationM,
                                            event.onRoute,
                                            route.distanceM.toInt(),
                                        )
                                }
                            }
                        }
                        is GradeMapLocationTick -> riderFix = event.fix
                        is GradeMapRebuild -> {
                            val inputs = event.inputs
                            val viewport = event.viewport
                            val route = inputs.route
                            // Keep the progress branch's view of the route current.
                            lastRoute = route?.takeIf { inputs.enabled }
                            if (!inputs.enabled || route == null) {
                                // Navigation cleared forgets progress; a mere disable keeps the
                                // latch, since the route identity is unchanged.
                                if (route == null) {
                                    progressLatch.clear()
                                    routeIndex = null
                                    routeIndexKey = null
                                    visibility = null
                                }
                                clearDrawing()
                                return@collect
                            }
                            // Reset the latch when the route identity changes.
                            val routeKey = gradeMapRouteKey(route.polyline, route.reversed)
                            if (progressLatch.trackRoute(routeKey)) {
                                progressSettleUntilMs =
                                    System.currentTimeMillis() + PROGRESS_SETTLE_MS
                            }
                            val index =
                                routeIndex?.takeIf { routeIndexKey == routeKey }
                                    ?: run {
                                        val builtAtMs = System.currentTimeMillis()
                                        buildRouteIndex(route.polyline, route.reversed).also {
                                            val buildMs = System.currentTimeMillis() - builtAtMs
                                            routeIndex = it
                                            routeIndexKey = routeKey
                                            visibility = RideVisibility(it)
                                            val repeated =
                                                it.visits.filter { v -> v.nextVisitM != null }
                                            val repeatSummary =
                                                repeated.take(12).joinToString(",") { v ->
                                                    "${v.startM.toInt()}-${v.endM.toInt()}"
                                                } + if (repeated.size > 12) "..." else ""
                                            val scaledEndM =
                                                polylineAxisProgressM(
                                                    route.distanceM,
                                                    route.distanceM,
                                                    it.lengthM,
                                                )
                                            Timber.tag(LogComponent.GRADEMAP.key)
                                                .d(
                                                    GRADEMAP_ROUTE_INDEX_LOG,
                                                    it.visits.size,
                                                    repeated.size,
                                                    it.visits.maxOfOrNull { v -> v.depth },
                                                    route.distanceM / it.lengthM,
                                                    scaledEndM.toInt(),
                                                    buildMs,
                                                    repeatSummary,
                                                )
                                        }
                                    }
                            // The map page only ever starts the road being followed. Stopping is
                            // the follower's own, from the settings and the navigation state, so
                            // it also happens with no map page open. Matching begins at the rider.
                            // Without storage access every piece would come back empty and the
                            // route would end as "no offline map"; not starting leaves it to
                            // the first redraw after access is granted.
                            if (applicationContext.mayReadKarooFiles(inputs.followRoad)) {
                                roadFollower.follow(
                                    route.polyline,
                                    route.reversed,
                                    polylineAxisProgressM(
                                        progressLatch.progressM,
                                        route.distanceM,
                                        index.lengthM,
                                    ),
                                )
                            }
                            val ride = visibility ?: RideVisibility(index).also { visibility = it }
                            // Spacing/window are zoom-driven; latitude only scales the cos(lat)
                            // term. Before the first GPS fix viewport.lat is 0.0 (equator) — the
                            // sparsest case — which is the safe direction to err. Once a fix lands
                            // it tightens to the true value.
                            val chevronWindow =
                                nativeChevronWindowHalfM(xdpi, viewport.lat, viewport.zoomLevel)
                            val chevronCollision =
                                chevronIconLengthM(
                                    CHEVRON_ICON_HEIGHT_DP,
                                    density,
                                    viewport.lat,
                                    viewport.zoomLevel,
                                )
                            // Viewport filtering disabled for now — the rideapp's IPC reordering
                            // between HideSymbols and ShowSymbols causes chevrons to vanish when
                            // the set shrinks rapidly (200 → 5). The bucketed distinctUntilChanged
                            // already prevents excessive rebuilds.
                            val bounds: com.jpweytjens.barberfish.map.LatLngBounds? = null
                            // Diagnostic only — buildGradeMapSpecs colours from the elevation
                            // polyline and ignores climbs. Logged raw, matching what
                            // SparklineDataFlow consumes; the reference frame of reroute-time
                            // climb distances is unverified, so no correction is applied.
                            val climbRanges =
                                route.climbs.map {
                                    it.startDistance to (it.startDistance + it.length)
                                }
                            // Zoomed out, every width draws as narrow; a zoom across the boundary
                            // changes the widths and so restacks the band.
                            val width = inputs.width.atZoom(viewport.zoomLevel)
                            val routeLat =
                                decodeGpsPolyline(route.polyline).firstOrNull()?.lat ?: viewport.lat
                            val capTrimM =
                                lineCapTrimM(
                                    width.fillDp,
                                    density,
                                    routeLat,
                                    viewport.zoomLevel,
                                )
                            val casingCapTrimM =
                                lineCapTrimM(
                                    width.casingDp,
                                    density,
                                    routeLat,
                                    viewport.zoomLevel,
                                )
                            val specs =
                                buildGradeMapSpecs(
                                    routePolyline = route.polyline,
                                    routeElevationPolyline = route.elevationPolyline,
                                    palette = inputs.palette,
                                    readable = false,
                                    tuning = inputs.tuning,
                                    includeChevrons = width.drawsChevrons,
                                    chevronBlend = inputs.chevronBlend,
                                    chevronGradeFullPct = CHEVRON_GRADE_FULL_PCT,
                                    chevronChangeWindowM = CHEVRON_CHANGE_WINDOW_M,
                                    chevronChangeFullPctPerM = CHEVRON_CHANGE_FULL_PCT_PER_M,
                                    chevronSpacingMaxM =
                                        CHEVRON_SPACING_MAX_PX * metresPerPixel(viewport.zoomLevel),
                                    chevronSpacingMinM =
                                        CHEVRON_SPACING_MIN_PX * metresPerPixel(viewport.zoomLevel),
                                    chevronWindowHalfM = chevronWindow,
                                    chevronMinSpacingM = 0.0,
                                    chevronViewport = bounds,
                                    capTrimM = capTrimM,
                                    casingCapTrimM = casingCapTrimM,
                                    reversed = route.reversed,
                                    metresPerPixel = metresPerPixel(viewport.zoomLevel),
                                    routeIndex = index,
                                    matchedRoadLine = inputs.road,
                                )
                            Timber.tag(LogComponent.GRADEMAP.key)
                                .d(
                                    GRADEMAP_SPECS_LOG,
                                    specs.polylines.size,
                                    specs.chevrons.size,
                                    inputs.chevronBlend,
                                    chevronWindow.toInt(),
                                    chevronCollision.toInt(),
                                    viewport.zoomLevel,
                                    inputs.palette,
                                    inputs.tuning.simplification,
                                    inputs.tuning.climbEdge,
                                    inputs.tuning.descentEdge,
                                )
                            if (BuildConfig.DEBUG) {
                                val elev =
                                    decodeElevationPolyline(route.elevationPolyline.orEmpty())
                                Timber.tag(LogComponent.GRADEMAP.key)
                                    .d(
                                        GRADEMAP_ROUTE_LOG,
                                        route.distanceM.toInt(),
                                        route.rejoinDistanceM?.toInt(),
                                        route.reversed,
                                        elev.firstOrNull()?.first?.toInt(),
                                        elev.lastOrNull()?.first?.toInt(),
                                        route.climbs.size,
                                        climbRanges.map {
                                            "${it.first.toInt()}-${it.second.toInt()}"
                                        },
                                    )
                                Timber.tag(LogComponent.GRADEMAP.key)
                                    .d(
                                        GRADEMAP_DIRECTION_LOG,
                                        route.reversed,
                                        elev.firstOrNull()?.second,
                                        elev.lastOrNull()?.second,
                                    )
                                // Direction diagnostic. routePolyline always arrives in saved
                                // order, so gpsFirst/gpsLast are identical forward and reversed;
                                // segStart is what moves once the reversal is applied.
                                val gpsPts = decodeGpsPolyline(route.polyline)
                                val segStart =
                                    specs.polylines.firstOrNull()?.let {
                                        decodeGpsPolyline(it.encoded).firstOrNull()
                                    }
                                Timber.d(
                                    "grademap: direction name=${route.name} reversed=${route.reversed} gpsFirst=${gpsPts.firstOrNull()} gpsLast=${gpsPts.lastOrNull()} segStart=$segStart elevFirst=${elev.firstOrNull()?.second} elevLast=${elev.lastOrNull()?.second}"
                                )
                                val segLen =
                                    specs.polylines
                                        .map { decodeGpsPolyline(it.encoded) }
                                        .map {
                                            if (it.size < 2) 0.0
                                            else cumulativeDistancesM(it).last()
                                        }
                                        .sorted()
                                Timber.tag(LogComponent.GRADEMAP.key)
                                    .d(
                                        GRADEMAP_SEGMENTS_LOG,
                                        segLen.firstOrNull()?.toInt(),
                                        segLen.getOrNull(segLen.size / 2)?.toInt(),
                                        segLen.lastOrNull()?.toInt(),
                                        segLen.count { it < chevronCollision },
                                    )
                            }
                            // The reroute band: the path back to the route while off it. Graded on
                            // the road when the rejoin line matched is this very line; old terrain
                            // is never drawn on a new line.
                            val gradedRejoinSpecs =
                                inputs.currentRejoinRoad
                                    ?.let { road ->
                                        gradedRejoinBandOrNull {
                                            buildGradedRejoinSpecs(
                                                road = road,
                                                palette = inputs.palette,
                                                tuning = inputs.tuning,
                                                includeChevrons = width.drawsChevrons,
                                                chevronBlend = inputs.chevronBlend,
                                                chevronGradeFullPct = CHEVRON_GRADE_FULL_PCT,
                                                chevronChangeWindowM = CHEVRON_CHANGE_WINDOW_M,
                                                chevronChangeFullPctPerM =
                                                    CHEVRON_CHANGE_FULL_PCT_PER_M,
                                                chevronSpacingMaxM =
                                                    CHEVRON_SPACING_MAX_PX *
                                                        metresPerPixel(viewport.zoomLevel),
                                                chevronSpacingMinM =
                                                    CHEVRON_SPACING_MIN_PX *
                                                        metresPerPixel(viewport.zoomLevel),
                                                chevronWindowHalfM = chevronWindow,
                                                // No draw-time selection follows for the rejoin
                                                // band, so chevrons are spaced apart here.
                                                chevronMinSpacingM = chevronCollision,
                                                capTrimM = capTrimM,
                                                casingCapTrimM =
                                                    lineCapTrimM(
                                                        width.rejoinCasingDp,
                                                        density,
                                                        routeLat,
                                                        viewport.zoomLevel,
                                                    ),
                                                metresPerPixel = metresPerPixel(viewport.zoomLevel),
                                            )
                                        }
                                    }
                                    ?.takeIf { it.fills.isNotEmpty() }
                            // Otherwise in the rerouting red with chevrons at the route's sparse
                            // cadence.
                            val rejoinSpecs =
                                gradedRejoinSpecs
                                    ?: route.rejoinPolyline?.let {
                                        buildRejoinSpecs(
                                            rejoinPolyline = it,
                                            colorArgb = RerouteRed.toArgb(),
                                            chevronSpacingM =
                                                CHEVRON_SPACING_MAX_PX *
                                                    metresPerPixel(viewport.zoomLevel),
                                            chevronMinSpacingM = chevronCollision,
                                            capTrimM = capTrimM,
                                            casingCapTrimM = casingCapTrimM,
                                            includeChevrons = width.drawsChevrons,
                                        )
                                    }
                            val newSpans =
                                GradeMapDrawnIdSpans(
                                    segments = specs.segmentIdSpan,
                                    chevrons = specs.chevronIdSpan,
                                    rejoinChevrons = rejoinSpecs?.chevronIdSpan ?: 0,
                                    rejoinSegments = rejoinSpecs?.segmentIdSpan ?: 0,
                                )
                            persistDrawnIdSpans(
                                GradeMapDrawnIdSpans(
                                    segments = maxOf(drawnIdSpans.segments, newSpans.segments),
                                    chevrons = maxOf(drawnIdSpans.chevrons, newSpans.chevrons),
                                    rejoinChevrons =
                                        maxOf(drawnIdSpans.rejoinChevrons, newSpans.rejoinChevrons),
                                    rejoinSegments =
                                        maxOf(drawnIdSpans.rejoinSegments, newSpans.rejoinSegments),
                                )
                            )
                            val current =
                                RouteDrawing(
                                    index = index,
                                    visibility = ride,
                                    specs = specs,
                                    collisionRadiusM = chevronCollision,
                                    viewRadiusM =
                                        VIEW_RADIUS_PX * metresPerPixel(viewport.zoomLevel),
                                    chevronLookaheadM =
                                        CHEVRON_LOOKAHEAD_PX * metresPerPixel(viewport.zoomLevel),
                                    sdkRouteDistanceM = route.distanceM,
                                    iconRes = gradeChevronDrawable(inputs.palette),
                                    width = width,
                                )
                            drawing = current
                            drawRoute(current)
                            if (rejoinSpecs != null) {
                                val graded = gradedRejoinSpecs != null
                                rejoinController.emit(
                                    emitter,
                                    casingEncoded = rejoinSpecs.casing,
                                    specs = rejoinSpecs.fills,
                                    fillWidth = width.fillDp,
                                    casingWidth =
                                        if (graded) width.rejoinCasingDp else width.casingDp,
                                    casingColor = if (graded) RerouteRed.toArgb() else CASING_COLOR,
                                )
                                rejoinChevronController.emit(
                                    emitter,
                                    rejoinSpecs.chevrons,
                                    if (graded) {
                                        gradeChevronDrawable(inputs.palette)
                                    } else {
                                        R.drawable.ic_climber_chevron_f80000
                                    },
                                )
                            } else {
                                rejoinController.clearAll(emitter)
                                rejoinChevronController.clearAll(emitter)
                            }
                            persistDrawnIdSpans(newSpans)
                        }
                    }
                }
        }
        val windSockController = WindSockController()
        val windJob: Job = scope.launch {
            // A dead generation may have left the sock painted; start clean.
            windSockController.clear(emitter)
            windSockSymbols(density).collect { symbol -> windSockController.emit(emitter, symbol) }
        }
        emitter.setCancellable {
            Timber.tag(LogComponent.GRADEMAP.key).d("startMap cancelled")
            job.cancel()
            windJob.cancel()
            scope.cancel()
        }
    }

    /**
     * The map sock's symbol over time, null to hide it. While the sock is off nothing is subscribed
     * behind it: no Headwind binding, no fixes, zoom or clock.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun windSockSymbols(density: Float): Flow<Symbol.Icon?> =
        applicationContext
            .streamWindSockConfig()
            .map { it.enabled }
            .distinctUntilChanged()
            .flatMapLatest { enabled ->
                if (!enabled) flowOf(null)
                else
                    combine(
                            karooSystem.streamRiderFix(),
                            karooSystem
                                .consumerFlow<OnMapZoomLevel>()
                                .map { it.zoomLevel }
                                .onStart { emit(SEED_ZOOM) },
                            applicationContext.streamHeadwindSnapshots(),
                            forecastClock(),
                        ) { (fix, course), zoom, snapshot, now ->
                            val wind = snapshot.windAt(fix, now)
                            val bands = wind?.let { windSockBands(it.speedMs) } ?: 0
                            val muted =
                                isForecastStale(snapshot?.lastSuccessfulFetchEpochSeconds, now)
                            WindInputs(fix, course, zoom, wind?.fromDeg, bands, muted)
                        }
                        .map { it.toSockSymbol(density) }
            }

    internal companion object {
        /** What matches a line to the road. Tests put a fake here; the engine needs a Karoo. */
        internal var roadMatcherFactory: (Context) -> RoadMatcher = { ValhallaRoadMatcher(it) }
    }
}

// How long progress ticks are held after a route change, while the distance stream may
// still deliver samples computed against the previous route.
private const val PROGRESS_SETTLE_MS = 2_000L

// Debug lines of the grade map, formatted by Timber only when a tree keeps them.
private const val GRADEMAP_PROGRESS_HELD_LOG =
    "progress held at %sm (distanceToDestination=%s onRoute=%s routeDist=%s)"
private const val GRADEMAP_ROUTE_INDEX_LOG =
    "route index %s visits, %s repeated, deepest=%s axisRatio=%s scaledEnd=%sm " +
        "buildMs=%s repeats=%s"
private const val GRADEMAP_SPECS_LOG =
    "%s polylines, %s chevrons (blend=%s window±%sm collision=%sm zoom=%s palette=%s " +
        "simpl=%s climbEdge=%s descentEdge=%s)"
private const val GRADEMAP_ROUTE_LOG =
    "routeDist=%sm rejoinDist=%s reversed=%s elevSpan=%s..%s climbs=%s ranges=%s"
private const val GRADEMAP_DIRECTION_LOG = "direction reversed=%s elevFirst=%s elevLast=%s"
private const val GRADEMAP_SEGMENTS_LOG =
    "segment lengths (m) min=%s median=%s max=%s <collision=%s"

// The three event kinds the map collector consumes, one of which only stores the rider's fix,
// merged into one serially-collected flow so the single-consumer controllers never see
// concurrent calls.
private sealed interface GradeMapEvent

private data class GradeMapRebuild(
    val inputs: GradeMapConfigInputs,
    val viewport: ViewportInputs,
) : GradeMapEvent

private data class GradeMapProgressTick(
    val distanceToDestinationM: Double?,
    val onRoute: Boolean,
) : GradeMapEvent

private data class GradeMapLocationTick(val fix: LatLng) : GradeMapEvent

/** The grade map switched off: clear it. */
private data object GradeMapOff : GradeMapEvent

// Everything a progress tick needs to redraw the route without rebuilding it.
// Suppressed: a snapshot holder, one field per independent input; bundling them would
// invent types that mean nothing outside this call.
@Suppress("LongParameterList")
private class RouteDrawing(
    val index: RouteIndex,
    val visibility: RideVisibility,
    val specs: GradeMapSpecs,
    val collisionRadiusM: Double,
    val viewRadiusM: Double,
    val chevronLookaheadM: Double,
    // The rideapp's route length, for rescaling latch progress onto the polyline axis.
    val sdkRouteDistanceM: Double,
    @DrawableRes val iconRes: Int,
    val width: GradeMapWidth,
)

internal data class GradeMapConfigInputs(
    val enabled: Boolean,
    val chevronBlend: Double,
    val width: GradeMapWidth,
    val palette: GradePalette,
    // Sparkline-sync is resolved upstream, so everything downstream — the rebuild signature
    // and the specs themselves — reads one already-effective tuning.
    val tuning: EffectiveGradeMapTuning,
    val route: FollowedRoute?,
    val followRoad: Boolean = false,
    // The road matched so far for the followed route, null unless [followRoad]. A new snapshot
    // per matched piece.
    val road: MatchedRoadLine? = null,
    // The rejoin line as matched, for whichever line it was; the rebuild checks it is the
    // current one.
    val rejoinRoad: RejoinRoad? = null,
) {
    /** [rejoinRoad] when it is for the current rejoin line, the one the rebuild draws. */
    val currentRejoinRoad: RejoinRoad?
        get() = rejoinRoad?.takeIf { it.rejoinPolyline == route?.rejoinPolyline }

    internal fun signature(): GradeMapConfigSignature =
        GradeMapConfigSignature(
            followRoad = followRoad,
            // Compared by identity: each matched piece gives a new snapshot, and that is what
            // has to redraw the band.
            road = road,
            // By identity too: a result arriving or withdrawn redraws the rejoin band. Only a
            // result for the current line counts, as only that one is drawn.
            rejoinRoad = currentRejoinRoad,
            enabled = enabled,
            chevronBlend = chevronBlend,
            width = width,
            palette = palette,
            simplification = tuning.simplification,
            skipBands = tuning.skipBands,
            climbEdge = tuning.climbEdge,
            descentEdge = tuning.descentEdge,
            // The hashes below read 0 for a missing route, and so does an empty polyline.
            hasRoute = route != null,
            routeElevationHash = route?.elevationPolyline?.hashCode() ?: 0,
            routePolylineHash = route?.polyline?.hashCode() ?: 0,
            // Climbs stay out of the signature: buildGradeMapSpecs colours from the
            // elevation polyline and never reads them, and the upcoming-only list
            // shrinking at each climb foot would churn a full rebuild mid-climb.
            reversed = route?.reversed ?: false,
            // Bucket the rejoin offset to ~50 m so the filler tracks the rider riding the
            // rejoin path without rebuilding on every metre.
            rejoinBucket = ((route?.rejoinDistanceM ?: 0.0) / 50.0).toInt(),
            rejoinHash = route?.rejoinPolyline?.hashCode() ?: 0,
            // A loaded route and a nav-to-pin route over the same streets differ in length and
            // rejoin handling, so switching between them must rebuild.
            isDestination = route?.destination != null,
        )
}

internal data class GradeMapConfigSignature(
    val enabled: Boolean,
    val chevronBlend: Double,
    val width: GradeMapWidth,
    val palette: GradePalette,
    val simplification: ElevationSimplification,
    val skipBands: Int,
    val climbEdge: Double?,
    val descentEdge: Double?,
    val hasRoute: Boolean,
    val routeElevationHash: Int,
    val routePolylineHash: Int,
    val reversed: Boolean,
    val rejoinBucket: Int,
    val rejoinHash: Int,
    val isDestination: Boolean,
    val followRoad: Boolean,
    val road: MatchedRoadLine?,
    val rejoinRoad: RejoinRoad?,
)

// Suppressed: this runs in the service's process, which hosts every field. A graded rejoin band
// that cannot be built, whatever the reason, leaves the solid band and costs nothing else.
@Suppress("TooGenericExceptionCaught")
private inline fun gradedRejoinBandOrNull(build: () -> RejoinSpecs): RejoinSpecs? =
    try {
        build()
    } catch (e: RuntimeException) {
        Timber.w(e, "could not grade the rejoin band")
        null
    }

private data class ViewportInputs(
    val zoomLevel: Double,
    val lat: Double,
    val lng: Double,
) {
    /**
     * Bucket lat at 0.05 deg (~5.5 km). Location's only use in the rebuild is the cos(lat) term in
     * the spacing math, which is insensitive below tens of km; lng is unused (log line only), so it
     * stays out of the signature entirely. Zoom is already frozen per integer band at the flow
     * source, so it needs no bucketing.
     */
    fun bucketedSignature() =
        ViewportSignature(
            zoomLevel = zoomLevel,
            latBucket = (lat / 0.05).toLong(),
        )
}

private data class ViewportSignature(
    val zoomLevel: Double,
    val latBucket: Long,
)

// One collected snapshot of the wind sock's four independent inputs.
private data class WindInputs(
    val fix: LatLng?,
    val courseDeg: Double?,
    val zoom: Double,
    val windFromDeg: Double?,
    val bands: Int,
    val muted: Boolean,
)

private fun WindInputs.toSockSymbol(density: Float): Symbol.Icon? =
    if (fix != null && courseDeg != null && windFromDeg != null)
        windSockSymbol(fix, courseDeg, zoom, density, windFromDeg, bands, muted)
    else null
