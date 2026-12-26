package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.Hold
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import io.hammerhead.karooext.models.DataType

/** The highest power of the ride. */
val maxPowerField =
    Field(
        typeId = "max-power",
        label = "Max Power",
        icon = R.drawable.ic_col_power,
        stream = DataType.Type.MAX_POWER,
        value = DataType.Field.MAX_POWER,
        zones = ZoneType.POWER,
        samples = PreviewRide.maxPowerW,
        zeroIsNoValue = true,
        hold = Hold.RIDE,
    )
