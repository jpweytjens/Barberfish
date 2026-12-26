package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import com.jpweytjens.barberfish.extension.PowerFieldConfig
import com.jpweytjens.barberfish.extension.PowerSmoothingStream
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.UserProfile
import kotlinx.coroutines.flow.Flow

/** The live power. The chosen smoothing decides which Karoo stream it reads, and its label. */
object PowerField : Field<PowerFieldConfig> {
    override val typeId = "power"

    override fun live(
        context: Context,
        karooSystem: KarooSystemService,
        config: PowerFieldConfig,
        profile: UserProfile,
    ): Flow<FieldState> =
        smoothed(config.smoothing).live(context, karooSystem, config.colorMode, profile)

    override fun samples(config: PowerFieldConfig, profile: UserProfile): List<FieldState> =
        smoothed(config.smoothing).samples(config.colorMode, profile)

    private fun smoothed(smoothing: PowerSmoothingStream): Field<ZoneColorMode> =
        Field(
            typeId = typeId,
            label =
                if (smoothing == PowerSmoothingStream.S0) "Power" else "${smoothing.label} Power",
            icon = R.drawable.ic_col_power,
            stream = smoothing.typeId,
            value = smoothing.fieldId,
            zones = ZoneType.POWER,
            samples = PreviewRide.powerW,
        )
}
