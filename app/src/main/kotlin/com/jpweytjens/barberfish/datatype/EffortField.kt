package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.datatype.shared.ASCENT_MARKER
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.Rider
import com.jpweytjens.barberfish.datatype.shared.UnitConversion
import com.jpweytjens.barberfish.datatype.shared.formatFixed
import com.jpweytjens.barberfish.extension.EffortFieldConfig
import com.jpweytjens.barberfish.extension.streamDataFlow
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

private const val LABEL = "Ride\nRemaining"
private val ICON = R.drawable.ic_road

/** Ride Remaining: the distance and the climbing left on the route. */
object EffortField : Field<EffortFieldConfig> {
    override val typeId = "remaining-effort"

    override fun live(
        context: Context,
        karooSystem: KarooSystemService,
        config: EffortFieldConfig,
        rider: Rider,
    ): Flow<FieldState> =
        combine(
            karooSystem.streamDataFlow(DataType.Type.DISTANCE_TO_DESTINATION),
            karooSystem.streamDataFlow(DataType.Type.ELEVATION_REMAINING),
        ) { distState, ascentState ->
            toFieldState(distState, ascentState, rider.profile, config.climbFirst)
        }

    private fun onRouteValue(state: StreamState, fieldId: String): Double? {
        val streaming = state as? StreamState.Streaming ?: return null
        val onRoute = streaming.dataPoint.values[DataType.Field.ON_ROUTE]
        if (onRoute != null && onRoute == 0.0) return null
        return streaming.dataPoint.values[fieldId]
    }

    private fun effortFieldState(
        distText: String,
        ascentText: String,
        climbFirst: Boolean,
    ): FieldState {
        val climb = ASCENT_MARKER + ascentText
        return FieldState(
            primary = if (climbFirst) climb else distText,
            secondary = if (climbFirst) distText else climb,
            label = LABEL,
            color = FieldColor.Default,
            iconRes = ICON,
        )
    }

    fun toFieldState(
        distState: StreamState,
        ascentState: StreamState,
        profile: UserProfile,
        climbFirst: Boolean,
    ): FieldState {
        val distM = onRouteValue(distState, DataType.Field.DISTANCE_TO_DESTINATION)
        val ascentM = onRouteValue(ascentState, DataType.Field.ASCENT_REMAINING)
        if (distM == null || ascentM == null) return FieldState.noRoute(LABEL, ICON)
        return effortFieldState(
            distText = formatFixed(UnitConversion.DISTANCE.apply(distM, profile), 1),
            ascentText = formatFixed(UnitConversion.ELEVATION.apply(ascentM, profile), 0),
            climbFirst = climbFirst,
        )
    }

    override fun samples(config: EffortFieldConfig, rider: Rider): List<FieldState> {
        val samples = listOf(42_100.0 to 1240.0, 23_400.0 to 540.0, 4_800.0 to 80.0)
        return samples.map { (distM, ascentM) ->
            effortFieldState(
                distText = formatFixed(UnitConversion.DISTANCE.apply(distM, rider.profile), 1),
                ascentText = formatFixed(UnitConversion.ELEVATION.apply(ascentM, rider.profile), 0),
                climbFirst = config.climbFirst,
            )
        }
    }
}
