package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import io.hammerhead.karooext.models.DataType

/** The average heart rate of the last finished lap. */
val lastLapAvgHRField =
    Field(
        typeId = "last-lap-avg-hr",
        label = "LL Avg HR",
        icon = R.drawable.ic_last_lap,
        stream = DataType.Type.AVERAGE_HR_LAST_LAP,
        value = DataType.Field.AVG_HR,
        zones = ZoneType.HR,
        samples = PreviewRide.lastLapAvgHrBpm,
        secondaryIcon = R.drawable.ic_avg_hr,
        lastLap = true,
    )
