package com.jpweytjens.barberfish.datatype.shared

import com.jpweytjens.barberfish.log.LogComponent
import timber.log.Timber

private const val PROGRESS_LOG_M = 1_000.0
private const val SLOW_SEND_MS = 100L

/**
 * The grade map's redraws, written to the log when they say something new. The map redraws every 10
 * m of road; a line for each would push a ride out of the log within hours.
 */
internal class GradeMapLog {
    private var lastKm: Int? = null
    private var lastDraw: String? = null

    /** Progress along the route, once per kilometre, and again when a new route starts it over. */
    fun progress(progressM: Double) {
        val km = (progressM / PROGRESS_LOG_M).toInt()
        if (km == lastKm) return
        lastKm = km
        Timber.tag(LogComponent.GRADEMAP.key).d("progress=${progressM.toInt()}m")
    }

    /** What a redraw shows, when any count changed, with the progress it changed at. */
    fun draw(progressM: Double, pieces: Int, ofPieces: Int, batches: Int, hiddenVisits: Int) {
        val draw = "draw $pieces/$ofPieces pieces in $batches batches, hidden visits=$hiddenVisits"
        if (draw == lastDraw) return
        lastDraw = draw
        Timber.tag(LogComponent.GRADEMAP.key).d("$draw progress=${progressM.toInt()}m")
    }

    /** A redraw that took [SLOW_SEND_MS] or longer to hand to the Karoo. */
    fun sent(effects: Int, tookMs: Long) {
        if (tookMs < SLOW_SEND_MS) return
        Timber.tag(LogComponent.GRADEMAP.key).d("slow send: $effects effects in $tookMs ms")
    }
}
