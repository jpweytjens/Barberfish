package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.Hold
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import io.hammerhead.karooext.models.DataType

/** The average heart rate of this lap. */
val lapAvgHRField =
    Field(
        typeId = "lap-avg-hr",
        label = "Lap Avg HR",
        icon = R.drawable.ic_lap,
        stream = DataType.Type.AVERAGE_LAP_HR,
        value = DataType.Field.AVG_HR,
        zones = ZoneType.HR,
        samples = PreviewRide.lapAvgHrBpm,
        secondaryIcon = R.drawable.ic_avg_hr,
        hold = Hold.LAP,
    )
