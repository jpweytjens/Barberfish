package com.jpweytjens.barberfish.datatype.shared

import android.content.Context
import android.content.res.Configuration

/** Whether the Karoo shows its night theme. */
internal fun Configuration.isNightMode(): Boolean =
    (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

/** Whether the Karoo shows its night theme, read anew on each call. */
internal fun Context.isNightMode(): Boolean = resources.configuration.isNightMode()
