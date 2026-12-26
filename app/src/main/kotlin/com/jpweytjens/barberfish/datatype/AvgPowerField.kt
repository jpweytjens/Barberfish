package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.Hold
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import io.hammerhead.karooext.models.DataType

/** The average power of the ride. */
val avgPowerField =
    Field(
        typeId = "avg-power",
        label = "Avg Power",
        icon = R.drawable.ic_avg_power,
        stream = DataType.Type.AVERAGE_POWER,
        value = DataType.Field.AVERAGE_POWER,
        zones = ZoneType.POWER,
        samples = PreviewRide.avgPowerW,
        hold = Hold.RIDE,
    )
