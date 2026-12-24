package com.jpweytjens.barberfish.log

import com.jpweytjens.barberfish.datatype.shared.FieldStateLog

/**
 * What one view of a field of [typeId] last wrote to the log: its value size and state, for the
 * field or for each HUD slot. The extension builds each data type once, so two views of one field
 * would share a memory held by the type and, at different sizes or states, write a line on almost
 * every render. Each view holds its own instead.
 */
class ViewLog(private val typeId: String) {
    private val valueSizes = HashMap<Int?, ValueSizeLog>()
    private val states = HashMap<Int?, FieldStateLog>()

    /** The value size log of HUD [slot], counted from 1, or of the field itself when null. */
    @Synchronized
    fun valueSize(slot: Int? = null): ValueSizeLog =
        valueSizes.getOrPut(slot) { ValueSizeLog(typeId, slot) }

    /** The state log of HUD [slot], counted from 1, or of the field itself when null. */
    @Synchronized
    fun state(slot: Int? = null): FieldStateLog =
        states.getOrPut(slot) { FieldStateLog(typeId, slot) }
}
