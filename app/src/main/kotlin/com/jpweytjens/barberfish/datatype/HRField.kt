package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import io.hammerhead.karooext.models.DataType

/** The live heart rate. */
val hrField =
    Field(
        typeId = "hr",
        label = "HR",
        icon = R.drawable.ic_col_hr,
        stream = DataType.Type.HEART_RATE,
        value = DataType.Field.HEART_RATE,
        zones = ZoneType.HR,
        samples = PreviewRide.hrBpm,
    )
