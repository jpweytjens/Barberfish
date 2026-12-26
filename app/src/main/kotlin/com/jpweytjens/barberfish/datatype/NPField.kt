package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.Hold
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import io.hammerhead.karooext.models.DataType

/** Normalized Power, which has no value until its 30 s window has filled. */
val npField =
    Field(
        typeId = "np",
        label = "NP",
        icon = R.drawable.ic_col_power,
        stream = DataType.Type.NORMALIZED_POWER,
        value = DataType.Field.NORMALIZED_POWER,
        zones = ZoneType.POWER,
        samples = PreviewRide.npW,
        hold = Hold.RIDE,
        noValue = FieldState::needs30sPower,
    )
