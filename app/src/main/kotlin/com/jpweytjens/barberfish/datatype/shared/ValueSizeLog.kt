package com.jpweytjens.barberfish.datatype.shared

import com.jpweytjens.barberfish.log.LogComponent
import timber.log.Timber

/**
 * The value size a field of [typeId] draws at, written to the log each time it changes: a value
 * that grows a digit steps the size down once, not once per update. A value that does not fit its
 * cell even at that size is a warning, again once per change. [slot] is the HUD slot, counted from
 * 1, or null for a field of its own. A HUD slot also names the field it shows by its type id, so a
 * profile that puts another field in the slot reads as that, not as a size change.
 */
class ValueSizeLog(private val typeId: String, private val slot: Int? = null) {
    private var last: Triple<String?, Int, Boolean>? = null

    fun record(sp: Int, fits: Boolean) = record(sp, fits, fieldId = null)

    /** [record] for a HUD slot that shows the field of type id [fieldId]. */
    fun recordFor(fieldId: String?): (sp: Int, fits: Boolean) -> Unit = { sp, fits ->
        record(sp, fits, fieldId)
    }

    @Synchronized
    fun record(sp: Int, fits: Boolean, fieldId: String?) {
        val previous = last
        if (previous == Triple(fieldId, sp, fits)) return
        last = Triple(fieldId, sp, fits)
        val where = "type=$typeId slot=${slot ?: "-"}" + (fieldId?.let { " field=$it" }.orEmpty())
        if (previous == null || previous.first != fieldId || previous.second != sp)
            Timber.tag(LogComponent.FIELD.key).d("value size $where sp=$sp")
        if (!fits) Timber.tag(LogComponent.FIELD.key).w("value does not fit $where sp=$sp")
    }
}
