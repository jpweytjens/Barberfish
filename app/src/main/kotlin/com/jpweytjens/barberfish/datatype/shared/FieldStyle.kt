package com.jpweytjens.barberfish.datatype.shared

import android.content.Context
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.streamDataFieldDesignConfig
import com.jpweytjens.barberfish.extension.streamZoneConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * How the rider wants every field drawn: the label and icon [design], and the [palettes] that give
 * a zone or a grade its color. A [FieldState] says what to show and knows neither, so a change here
 * repaints a field and never restarts it.
 */
data class FieldStyle(
    val design: DataFieldDesignConfig = DataFieldDesignConfig(),
    val palettes: ZoneConfig = ZoneConfig(),
)

/** The saved style, again after each change. */
fun Context.streamFieldStyle(): Flow<FieldStyle> =
    combine(streamDataFieldDesignConfig(), streamZoneConfig(), ::FieldStyle)
