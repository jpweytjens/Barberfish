package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.Rider
import com.jpweytjens.barberfish.datatype.shared.cyclePreview
import com.jpweytjens.barberfish.extension.streamUserProfile
import com.jpweytjens.barberfish.extension.streamZoneConfig
import io.hammerhead.karooext.KarooSystemService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest

/**
 * Shows a [Field] on a ride page, with its saved [settings]. A change of the settings, the profile
 * or the palettes restarts the field. [BarberfishDataType] takes this over once every field is a
 * [Field].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FieldDataType<C>(
    private val karooSystem: KarooSystemService,
    private val field: Field<C>,
    private val settings: (Context) -> Flow<C>,
) : BarberfishDataType("barberfish", field.typeId) {

    override fun liveFlow(context: Context): Flow<FieldState> =
        withSettings(context) { config, rider -> field.live(context, karooSystem, config, rider) }

    override fun previewFlow(context: Context): Flow<FieldState> =
        withSettings(context) { config, rider -> cyclePreview(field.samples(config, rider)) }

    private fun withSettings(
        context: Context,
        states: (C, Rider) -> Flow<FieldState>,
    ): Flow<FieldState> =
        combine(
                settings(context),
                karooSystem.streamUserProfile(),
                context.streamZoneConfig(),
            ) { config, profile, palettes ->
                config to Rider(profile, palettes)
            }
            .distinctUntilChanged()
            .flatMapLatest { (config, rider) -> states(config, rider) }
}
