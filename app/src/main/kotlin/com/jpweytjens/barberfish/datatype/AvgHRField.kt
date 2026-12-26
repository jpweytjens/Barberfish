package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.Hold
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import io.hammerhead.karooext.models.DataType

/** The average heart rate of the ride. */
val avgHRField =
    Field(
        typeId = "avg-hr",
        label = "Avg HR",
        icon = R.drawable.ic_avg_hr,
        stream = DataType.Type.AVERAGE_HR,
        value = DataType.Field.AVG_HR,
        zones = ZoneType.HR,
        samples = PreviewRide.avgHrBpm,
        hold = Hold.RIDE,
    )
