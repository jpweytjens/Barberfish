package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.Hold
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import io.hammerhead.karooext.models.DataType

/** The average power of this lap. */
val lapPowerField =
    Field(
        typeId = "lap-power",
        label = "Lap Avg Power",
        icon = R.drawable.ic_lap,
        stream = DataType.Type.POWER_LAP,
        value = DataType.Field.AVERAGE_POWER,
        zones = ZoneType.POWER,
        samples = PreviewRide.lapPowerW,
        secondaryIcon = R.drawable.ic_avg_power,
        hold = Hold.LAP,
    )

/** The average power of the last finished lap. */
val lastLapPowerField =
    Field(
        typeId = "last-lap-power",
        label = "LL Avg Power",
        icon = R.drawable.ic_last_lap,
        stream = DataType.Type.AVERAGE_POWER_LAST_LAP,
        value = DataType.Field.AVERAGE_POWER,
        zones = ZoneType.POWER,
        samples = PreviewRide.lastLapPowerW,
        secondaryIcon = R.drawable.ic_avg_power,
        lastLap = true,
    )
