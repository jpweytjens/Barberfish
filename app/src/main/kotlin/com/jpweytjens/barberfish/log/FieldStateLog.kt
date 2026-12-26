package com.jpweytjens.barberfish.log

import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.FieldStateKind
import com.jpweytjens.barberfish.datatype.shared.kind
import timber.log.Timber

/**
 * The kind a field of [typeId] shows, written to the log each time it changes: a field flickering
 * between a value and Searching writes a line per flip, not per value. [slot] is the HUD slot,
 * counted from 1, or null for a field of its own. A HUD slot also names the field it shows by its
 * type id, so a profile that puts another field in the slot reads as that, not as a sensor coming
 * or going.
 */
class FieldStateLog(private val typeId: String, private val slot: Int? = null) {
    private var last: Pair<String?, FieldStateKind>? = null

    @Synchronized
    fun record(state: FieldState, fieldId: String? = null) {
        val kind = state.kind()
        if (fieldId to kind == last) return
        last = fieldId to kind
        val field = fieldId?.let { " field=$it" }.orEmpty()
        Timber.tag(LogComponent.FIELD.key)
            .i("state type=$typeId slot=${slot ?: "-"}$field kind=$kind")
    }
}
