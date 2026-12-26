package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import io.hammerhead.karooext.models.DataType

/** The heart rate zone the rider is in. */
val hrZoneField =
    ZoneNumberField(
        typeId = "hr-zone",
        label = "HR Zone",
        icon = R.drawable.ic_col_hr,
        stream = DataType.Type.HR_ZONE,
        value = DataType.Field.HR_ZONE,
        zones = ZoneType.HR,
        samples = PreviewRide.hrZone,
    )
