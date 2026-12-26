package com.jpweytjens.barberfish.extension

import android.content.Context
import com.jpweytjens.barberfish.BarberfishApplication
import com.jpweytjens.barberfish.BuildConfig
import com.jpweytjens.barberfish.datatype.shared.SensorMemory
import com.jpweytjens.barberfish.log.LogComponent
import com.jpweytjens.barberfish.log.karooModel
import com.jpweytjens.barberfish.log.logKarooContext
import com.jpweytjens.barberfish.map.GradeMap
import com.jpweytjens.barberfish.road.RejoinMatcher
import com.jpweytjens.barberfish.road.RejoinTarget
import com.jpweytjens.barberfish.road.RoadEngine
import com.jpweytjens.barberfish.road.RouteLine
import com.jpweytjens.barberfish.road.RouteMatcher
import com.jpweytjens.barberfish.road.ValhallaEngine
import com.jpweytjens.barberfish.road.mayMatchRoads
import com.jpweytjens.barberfish.route.followedRoute
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.extension.KarooExtension
import io.hammerhead.karooext.internal.Emitter
import io.hammerhead.karooext.models.MapEffect
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import timber.log.Timber

class BarberfishExtension : KarooExtension("barberfish", BuildConfig.VERSION_NAME) {

    private lateinit var karooSystem: KarooSystemService

    override val types by lazy { barberfishDataTypes(karooSystem) }

    // Records every profile the Karoo reports as active, for the per-profile HUD. Lives as long
    // as the service, so swiping through the home-screen carousel discovers every profile.
    private val discoveryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var discoveryJob: Job? = null
    private var karooContextJob: Job? = null

    // The one reset of the sensor memory. A ride can end with no field on screen, so it lives as
    // long as the service.
    private var sensorMemoryJob: Job? = null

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
            if (sensorMemoryJob?.isActive != true) {
                sensorMemoryJob = discoveryScope.launch {
                    SensorMemory.live.followRides(karooSystem.streamRideState())
                }
            }
            if (rejoinJob?.isActive != true) {
                rejoinJob = roadScope.launch {
                    rejoinWanted().collect { rejoinMatcher.match(it) }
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

    // One engine at a time: both matchers take this one lock around every match.
    private val oneMatch = Mutex()
    private val routeMatcher by lazy {
        RouteMatcher(
            roadEngineFactory(applicationContext),
            roadScope,
            roadWanted(),
            oneMatch = oneMatch,
        )
    }

    // Lives as long as the service, so a map page reopened on the same route finds its index.
    private val gradeMap by lazy { GradeMap(applicationContext, karooSystem, routeMatcher) }

    // The process's one writer of [rejoinRoad].
    private val rejoinMatcher by lazy {
        RejoinMatcher(roadEngineFactory(applicationContext), roadScope, oneMatch)
    }
    private var rejoinJob: Job? = null

    // The one statement of when the rejoin line is matched: while the rider is off a loaded route
    // and Barberfish may match roads, grade map on or off. Navigation is read only
    // while files may be read, so with the switch off the service holds no consumer for it.
    // The permissions are re-read only when the files config changes, which is enough: Android
    // restarts the process when access is granted.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun rejoinWanted(): Flow<RejoinTarget?> =
        applicationContext.streamKarooFilesConfig().flatMapLatest { files ->
            if (!applicationContext.mayMatchRoads(files.enabled)) {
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

    // The one statement of when a route is matched to its road: the one being ridden, while the
    // grade map
    // is on and Barberfish may match roads. The matcher reads it in the service's own
    // scope and stops when it names anything else, with a map page open or not.
    private fun roadWanted(): Flow<RouteLine?> =
        combine(
            applicationContext.streamGradeMapConfig(),
            applicationContext.streamKarooFilesConfig(),
            karooSystem.streamNavigationState(),
        ) { config, files, nav ->
            nav.state
                .followedRoute()
                ?.takeIf { config.enabled && applicationContext.mayMatchRoads(files.enabled) }
                ?.let { RouteLine(it.polyline, it.reversed) }
        }

    override fun onDestroy() {
        routeMatcher.stop()
        rejoinMatcher.stop()
        roadScope.cancel()
        discoveryScope.cancel()
        karooSystem.disconnect()
        super.onDestroy()
    }

    override fun startMap(emitter: Emitter<MapEffect>) = gradeMap.start(emitter)

    internal companion object {
        /** What finds the road under a line. Tests put a fake here; the engine needs a Karoo. */
        internal var roadEngineFactory: (Context) -> RoadEngine = { ValhallaEngine(it) }
    }
}
