package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.Hold
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import io.hammerhead.karooext.models.DataType

/** The highest heart rate of the ride. */
val maxHRField =
    Field(
        typeId = "max-hr",
        label = "Max HR",
        icon = R.drawable.ic_col_hr,
        stream = DataType.Type.MAX_HR,
        value = DataType.Field.MAX_HR,
        zones = ZoneType.HR,
        samples = PreviewRide.maxHrBpm,
        zeroIsNoValue = true,
        hold = Hold.RIDE,
    )
