package com.jpweytjens.barberfish.datatype.shared

import com.jpweytjens.barberfish.log.LogComponent
import timber.log.Timber

/**
 * The value size a field of [typeId] draws at, written to the log each time it changes: a value
 * that grows a digit steps the size down once, not once per update. A value that does not fit its
 * cell even at that size is a warning, again once per change. [slot] is the HUD slot, counted from
 * 1, or null for a field of its own.
 */
class ValueSizeLog(private val typeId: String, private val slot: Int? = null) {
    private var last: Pair<Int, Boolean>? = null

    @Synchronized
    fun record(sp: Int, fits: Boolean) {
        val previous = last
        if (previous == sp to fits) return
        last = sp to fits
        val where = "type=$typeId slot=${slot ?: "-"}"
        if (previous?.first != sp) Timber.tag(LogComponent.FIELD.key).d("value size $where sp=$sp")
        if (!fits) Timber.tag(LogComponent.FIELD.key).w("value does not fit $where sp=$sp")
    }
}
