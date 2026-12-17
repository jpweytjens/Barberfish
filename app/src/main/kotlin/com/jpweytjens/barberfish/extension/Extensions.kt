package com.jpweytjens.barberfish.extension

import android.content.Context
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.LatLng
import de.timklge.headwind.client.HeadwindClient
import de.timklge.headwind.client.HeadwindServiceUnavailableException
import de.timklge.headwind.client.HeadwindSnapshot
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.ActiveRideProfile
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.HttpResponseState
import io.hammerhead.karooext.models.KarooEvent
import io.hammerhead.karooext.models.OnGlobalPOIs
import io.hammerhead.karooext.models.OnHttpResponse
import io.hammerhead.karooext.models.OnLocationChanged
import io.hammerhead.karooext.models.OnNavigationState
import io.hammerhead.karooext.models.OnStreamState
import io.hammerhead.karooext.models.RideState
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.scan

fun KarooSystemService.streamDataFlow(dataTypeId: String): Flow<StreamState> = callbackFlow {
    val listenerId =
        addConsumer(OnStreamState.StartStreaming(dataTypeId)) { event: OnStreamState ->
            trySendBlocking(event.state)
        }
    awaitClose { removeConsumer(listenerId) }
}

inline fun <reified T : KarooEvent> KarooSystemService.consumerFlow(): Flow<T> = callbackFlow {
    val listenerId = addConsumer<T> { trySend(it) }
    awaitClose { removeConsumer(listenerId) }
}

fun KarooSystemService.streamUserProfile(): Flow<UserProfile> = consumerFlow()

/** The profile selected on the Karoo. Emits on connect and on every carousel swipe. */
fun KarooSystemService.streamActiveRideProfile(): Flow<ActiveRideProfile> = consumerFlow()

fun KarooSystemService.streamNavigationState(): Flow<OnNavigationState> = consumerFlow()

fun KarooSystemService.streamRideState(): Flow<RideState> = consumerFlow()

/**
 * The Headwind extension's weather snapshots from its service. Null until the first arrives, and
 * from then on for good when Headwind is not installed or its service cannot be bound.
 */
fun Context.streamHeadwindSnapshots(): Flow<HeadwindSnapshot?> =
    HeadwindClient(this)
        .snapshots()
        .onStart<HeadwindSnapshot?> { emit(null) }
        .catch { e -> if (e is HeadwindServiceUnavailableException) emit(null) else throw e }

/**
 * Position and course from location fixes. The course is held at the last non-null value: at rest
 * the fix carries none, and the map keeps its last rotation the same way. Both null before the
 * first fix.
 */
internal data class RiderFix(val position: LatLng?, val courseDeg: Double?)

internal fun KarooSystemService.streamRiderFix(): Flow<RiderFix> =
    consumerFlow<OnLocationChanged>().scan(RiderFix(null, null)) { held, loc ->
        RiderFix(LatLng(loc.lat, loc.lng), loc.orientation ?: held.courseDeg)
    }

/**
 * The body of a GET of [url] through the Karoo's own connection, waiting for one if it is offline.
 * Null on an error or any status but 200.
 */
suspend fun KarooSystemService.fetch(url: String): ByteArray? = callbackFlow {
    val listenerId =
        addConsumer(
            OnHttpResponse.MakeHttpRequest("GET", url, waitForConnection = true),
            onError = { close() },
        ) { event: OnHttpResponse ->
            (event.state as? HttpResponseState.Complete)?.let { trySend(it) }
        }
    awaitClose { removeConsumer(listenerId) }
}
    .firstOrNull()
    ?.takeIf { it.statusCode == 200 }
    ?.body

/**
 * Global (saved) POIs, delivered independently of the active route. Uses the explicit
 * [OnGlobalPOIs.Params] consumer so the event is actually started, rather than the param-less
 * [consumerFlow] overload which may not begin emitting for this event.
 */
fun KarooSystemService.streamGlobalPOIs(): Flow<OnGlobalPOIs> = callbackFlow {
    val listenerId =
        addConsumer(OnGlobalPOIs.Params) { event: OnGlobalPOIs -> trySendBlocking(event) }
    awaitClose { removeConsumer(listenerId) }
}

/**
 * Returns a [FieldState] for non-Streaming states, or null if the state is [StreamState.Streaming].
 * [notAvailable] lets a field say what its NotAvailable means (e.g. [FieldState.noSensor] for
 * sensor fields, [FieldState.noGps] for GPS-derived fields); the default keeps the generic text.
 */
fun StreamState.toErrorFieldState(
    label: String = "",
    iconRes: Int? = null,
    notAvailable: FieldState = FieldState.notAvailable(label, iconRes),
): FieldState? =
    when (this) {
        is StreamState.Streaming -> null
        is StreamState.Searching -> FieldState.searching(label, iconRes)
        is StreamState.NotAvailable -> notAvailable
        else -> FieldState.idle(label, iconRes) // Idle: sensor stopped emitting data
    }

/** Current lap number from a LAP_NUMBER stream state; 0 if not streaming or missing. */
fun lapNumberFrom(state: StreamState): Int =
    (state as? StreamState.Streaming)?.dataPoint?.values?.get(DataType.Field.LAP_NUMBER)?.toInt()
        ?: 0
