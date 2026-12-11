package com.jpweytjens.barberfish.log

import android.content.ComponentCallbacks
import android.content.Context
import android.content.res.Configuration
import android.util.Log
import com.jpweytjens.barberfish.extension.streamActiveRideProfile
import com.jpweytjens.barberfish.extension.streamRideState
import com.jpweytjens.barberfish.extension.streamUserProfile
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.ActiveRideProfile
import io.hammerhead.karooext.models.RideState
import io.hammerhead.karooext.models.UserProfile
import java.text.DecimalFormatSymbols
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest

/**
 * The Karoo settings and state Barberfish runs in, as the debug log records them: the [locale] as a
 * language tag and its [decimalSeparator], whether the theme is [night], the preferred distance
 * [units], how many power and heart rate zones are set, the active ride profile by id, and the
 * [rideState]. Zone counts only: the rider's zones, weight, FTP and heart rates stay out.
 */
data class KarooContext(
    val locale: String,
    val decimalSeparator: Char,
    val night: Boolean,
    val units: String,
    val powerZones: Int,
    val hrZones: Int,
    val profileId: String?,
    val rideState: String,
) {
    fun message(): String =
        "karoo context " +
            logfmtFields(
                listOf(
                    "locale" to locale,
                    "decimal" to decimalSeparator.toString(),
                    "night" to night.toString(),
                    "units" to units,
                    "power_zones" to powerZones.toString(),
                    "hr_zones" to hrZones.toString(),
                    "profile" to (profileId ?: "none"),
                    "ride_state" to rideState,
                )
            )
}

private fun rideStateName(state: RideState): String =
    when (state) {
        is RideState.Idle -> "idle"
        is RideState.Recording -> "recording"
        is RideState.Paused -> if (state.auto) "auto_paused" else "paused"
    }

fun karooContext(
    user: UserProfile,
    profile: ActiveRideProfile,
    rideState: RideState,
    configuration: Configuration,
): KarooContext {
    val locale = configuration.locales[0]
    return KarooContext(
        locale = locale.toLanguageTag(),
        decimalSeparator = DecimalFormatSymbols.getInstance(locale).decimalSeparator,
        night =
            (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES,
        units = user.preferredUnit.distance.name.lowercase(),
        powerZones = user.powerZones.size,
        hrZones = user.heartRateZones.size,
        profileId = profile.profile.id,
        rideState = rideStateName(rideState),
    )
}

/** The Karoo context, once to start and again each time it changes. */
fun karooContexts(
    users: Flow<UserProfile>,
    profiles: Flow<ActiveRideProfile>,
    rideStates: Flow<RideState>,
    configurations: Flow<Configuration>,
): Flow<KarooContext> =
    combine(users, profiles, rideStates, configurations, ::karooContext).distinctUntilChanged()

/**
 * Writes each of [contexts] to [tree] while it is on, as a header record, so each file of the log
 * opens with the latest and a rollover never loses it. The wait is on the tree itself, not the
 * setting: a context sent before the tree is on would be dropped and, with no change, never sent
 * again. Switching the tree on starts [contexts] afresh, so the current one is written then.
 */
@OptIn(ExperimentalCoroutinesApi::class)
suspend fun logKarooContext(contexts: Flow<KarooContext>, tree: FileTree) =
    tree.on
        .flatMapLatest { on -> if (on) contexts else emptyFlow() }
        .collect { tree.writeHeader(LogComponent.KAROO, Log.INFO, it.message()) }

/**
 * This context's configuration, now and on every change: the locale and night mode change through
 * it, not through any Karoo event.
 */
fun Context.configurations(): Flow<Configuration> = callbackFlow {
    trySend(Configuration(resources.configuration))
    val callbacks =
        object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                trySend(Configuration(newConfig))
            }

            @Deprecated("Deprecated in Java") override fun onLowMemory() = Unit
        }
    registerComponentCallbacks(callbacks)
    awaitClose { unregisterComponentCallbacks(callbacks) }
}

/** Writes the Karoo context to [tree] while it is on: nothing else reads it. */
suspend fun Context.logKarooContext(karooSystem: KarooSystemService, tree: FileTree) =
    logKarooContext(
        karooContexts(
            karooSystem.streamUserProfile(),
            karooSystem.streamActiveRideProfile(),
            karooSystem.streamRideState(),
            configurations(),
        ),
        tree,
    )
