package com.jpweytjens.barberfish.datatype.shared

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow

/** How long the lookahead pill shows after a tap. */
internal const val LOOKAHEAD_PILL_MS = 2000L

/**
 * The lookahead a surface announces: for each (tap time ms, new km) in [taps], the km until
 * [LOOKAHEAD_PILL_MS] after the tap, then null. The time counts from the tap, not from when a view
 * starts listening, so a view that starts mid-way (a page swipe, a second Profile field) shows only
 * what is left, and one that starts later shows nothing. A tap time of 0 means no tap yet. The time
 * left never exceeds [LOOKAHEAD_PILL_MS], so a wall clock set back after a tap cannot pin the pill.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun lookaheadAnnouncements(
    taps: Flow<Pair<Long, Int>>,
    nowMs: () -> Long,
): Flow<Int?> = taps.flatMapLatest { (tapMs, km) ->
    flow {
        val leftMs =
            if (tapMs == 0L) 0L
            else (tapMs + LOOKAHEAD_PILL_MS - nowMs()).coerceAtMost(LOOKAHEAD_PILL_MS)
        if (leftMs > 0) {
            emit(km)
            delay(leftMs)
        }
        emit(null)
    }
}
