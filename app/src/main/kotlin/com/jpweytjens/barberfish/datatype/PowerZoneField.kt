package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import io.hammerhead.karooext.models.DataType

/** The power zone the rider is in. */
val powerZoneField =
    ZoneNumberField(
        typeId = "power-zone",
        label = "Power Zone",
        icon = R.drawable.ic_col_power,
        stream = DataType.Type.POWER_ZONE,
        value = DataType.Field.POWER_ZONE,
        zones = ZoneType.POWER,
        samples = PreviewRide.powerZone,
    )
