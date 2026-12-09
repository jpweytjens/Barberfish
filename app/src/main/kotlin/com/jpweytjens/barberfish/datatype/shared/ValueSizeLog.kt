package com.jpweytjens.barberfish.datatype.shared

import com.jpweytjens.barberfish.log.LogComponent
import timber.log.Timber

/**
 * The value size a field of [typeId] draws at, written to the log each time it changes: a value
 * that grows a digit steps the size down once, not once per update. [slot] is the HUD slot, counted
 * from 1, or null for a field of its own. A HUD slot also names the field it shows by its type id,
 * so a profile that puts another field in the slot reads as that, not as a size change.
 */
class ValueSizeLog(private val typeId: String, private val slot: Int? = null) {
    private var last: Pair<String?, Int>? = null

    fun record(sp: Int) = record(sp, fieldId = null)

    /** [record] for a HUD slot that shows the field of type id [fieldId]. */
    fun recordFor(fieldId: String?): (sp: Int) -> Unit = { sp -> record(sp, fieldId) }

    @Synchronized
    fun record(sp: Int, fieldId: String?) {
        if (last == Pair(fieldId, sp)) return
        last = Pair(fieldId, sp)
        val where = "type=$typeId slot=${slot ?: "-"}" + (fieldId?.let { " field=$it" }.orEmpty())
        Timber.tag(LogComponent.FIELD.key).d("value size $where sp=$sp")
    }
}
