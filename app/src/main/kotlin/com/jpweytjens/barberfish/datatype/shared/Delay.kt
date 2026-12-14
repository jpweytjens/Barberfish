package com.jpweytjens.barberfish.datatype.shared

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.transform

// Cycle interval for preview animations (the config screen cycles through preview
// FieldStates at this rate so the user sees the field's appearance vary).
internal const val PREVIEW_DELAY_MS = 1000L

// HUD + sparkline render tick. The HUD and the live sparkline both throttle their
// upstream data flows to 1 Hz to avoid spending CPU on bitmap regeneration faster
// than the human eye registers, and the debug sweep emits at the same rate.
internal const val HUD_UPDATE_INTERVAL_MS = 1000L

/**
 * [this] on the render tick: at most one emission per [HUD_UPDATE_INTERVAL_MS], the latest. Apply
 * it once, to a view's combined inputs and before drawing: a clock on each input lets every input
 * trigger its own draw.
 */
@OptIn(FlowPreview::class)
internal fun <T> Flow<T>.onRenderTick(): Flow<T> = sample(HUD_UPDATE_INTERVAL_MS)

// The least time between two updates of one field's view. The SDK's ViewEmitter drops an update
// that comes within 900 ms of the one before ("ignoring updateView, too soon"); this leaves a
// margin over that floor.
internal const val VIEW_UPDATE_INTERVAL_MS = 1000L

/**
 * [this] at most once per [intervalMs], never losing the latest: the first value goes out at once,
 * and a value that comes too soon waits for the interval to end, replaced by any newer one. Unlike
 * `sample`, a lone value is not held back; unlike a dropped update, the last value of a burst is
 * always sent, so a view that then holds steady does not stay on a stale state. The interval runs
 * from the start of each send by [clock], so the time spent drawing it counts: a field updating
 * once a second goes out on every second instead of slipping behind.
 */
internal fun <T> Flow<T>.throttleLatest(
    intervalMs: Long,
    clock: () -> Long = SystemClock::elapsedRealtime,
): Flow<T> =
    conflate().transform {
        val sentAt = clock()
        emit(it)
        delay(intervalMs - (clock() - sentAt))
    }

/**
 * [this] behind a placeholder: null, standing for the placeholder view, goes out at once, so a
 * field covers the Karoo's own text before its first state is ready. The states follow on the same
 * [throttleLatest], so the first of them never comes too soon after the placeholder to be shown.
 */
internal fun <T : Any> Flow<T>.withPlaceholder(
    intervalMs: Long,
    clock: () -> Long = SystemClock::elapsedRealtime,
): Flow<T?> {
    val states: Flow<T?> = this
    return states.onStart { emit(null) }.throttleLatest(intervalMs, clock)
}

fun <T> cyclePreview(states: List<T>): Flow<T> = flow {
    var i = 0
    while (true) {
        emit(states[i++ % states.size])
        delay(PREVIEW_DELAY_MS)
    }
}
    .flowOn(Dispatchers.IO)
