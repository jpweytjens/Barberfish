package com.jpweytjens.barberfish.datatype.shared

import com.jpweytjens.barberfish.log.LogComponent
import timber.log.Timber

/**
 * The value size a field of [typeId] draws at, written to the log each time it changes: a value
 * that grows a digit steps the size down once, not once per update. [slot] is the HUD slot, counted
 * from 1, or null for a field of its own.
 */
class ValueSizeLog(private val typeId: String, private val slot: Int? = null) {
    private var last: Int? = null

    @Synchronized
    fun record(sp: Int) {
        if (sp == last) return
        last = sp
        Timber.tag(LogComponent.FIELD.key).d("value size type=$typeId slot=${slot ?: "-"} sp=$sp")
    }
}
