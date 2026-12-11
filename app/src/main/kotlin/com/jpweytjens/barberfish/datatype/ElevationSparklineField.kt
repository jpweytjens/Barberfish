package com.jpweytjens.barberfish.datatype

import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.LookaheadPillSpec
import com.jpweytjens.barberfish.datatype.shared.ViewLog
import com.jpweytjens.barberfish.datatype.shared.lookaheadAnnouncements
import com.jpweytjens.barberfish.datatype.shared.lookaheadPillBitmap
import com.jpweytjens.barberfish.datatype.shared.lookaheadText
import com.jpweytjens.barberfish.datatype.shared.sparklineBitmapFlow
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.SparklineTapReceiver
import com.jpweytjens.barberfish.extension.streamFieldSparklineConfig
import com.jpweytjens.barberfish.extension.streamUserProfile
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.ViewConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class ElevationSparklineField(private val karooSystem: KarooSystemService) :
    BarberfishBase<SparklineRender>("barberfish", TYPE_ID) {

    private fun bitmapFlow(
        context: Context,
        config: ViewConfig,
        isPreview: Boolean,
    ): Flow<SparklineRender> {
        val cfgFlow = context.streamFieldSparklineConfig()
        return cfgFlow
            .map { it.showHeader }
            .distinctUntilChanged()
            .flatMapLatest { showHeader ->
                val (widthPx, heightPx) = sparklineImageSize(config, context, showHeader)
                val frames =
                    sparklineBitmapFlow(
                        karooSystem,
                        context,
                        configFlow = cfgFlow,
                        widthPx = widthPx,
                        heightPx = heightPx,
                        isPreview = isPreview,
                    )
                if (isPreview) {
                    frames.map { SparklineRender(it.bitmap, showHeader, it.noRoute) }
                } else {
                    // Joined after the frames' own render tick, so a tap shows at once.
                    combine(
                        frames,
                        lookaheadAnnouncements(
                            SparklineTapReceiver.fieldTapSignal,
                            System::currentTimeMillis,
                        ),
                        karooSystem.streamUserProfile(),
                    ) { frame, km, profile ->
                        SparklineRender(
                            frame.bitmap,
                            showHeader,
                            frame.noRoute,
                            pillText = km?.let { lookaheadText(it, profile) },
                            dotColor = frame.dotColor,
                        )
                    }
                }
            }
    }

    override fun liveFlow(context: Context, config: ViewConfig): Flow<SparklineRender> =
        bitmapFlow(context, config, isPreview = false)

    override fun previewFlow(context: Context, config: ViewConfig): Flow<SparklineRender> =
        bitmapFlow(context, config, isPreview = true)

    override fun renderState(
        state: SparklineRender,
        design: DataFieldDesignConfig,
        config: ViewConfig,
        context: Context,
        log: ViewLog,
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.barberfish_sparkline)
        if (state.showHeader) {
            applySparklineHeaderChrome(
                rv,
                context.getString(R.string.elevation_sparkline_name),
                R.drawable.ic_grade,
                config,
                context,
            )
            rv.setViewVisibility(R.id.field_header, View.VISIBLE)
        } else {
            rv.setViewVisibility(R.id.field_header, View.GONE)
        }
        state.bitmap?.let { rv.setImageViewBitmap(R.id.sparkline_image, it) }
        applySparklineNoRoute(rv, state.noRoute, config, context)
        if (state.pillText != null) {
            val pill =
                lookaheadPillBitmap(
                    context,
                    LookaheadPillSpec(
                        state.pillText,
                        state.dotColor,
                        context.resources.displayMetrics.density,
                    ),
                )
            rv.setImageViewBitmap(R.id.lookahead_pill, pill)
            rv.setViewVisibility(R.id.lookahead_pill, View.VISIBLE)
        } else {
            rv.setViewVisibility(R.id.lookahead_pill, View.GONE)
        }
        // Without a route a tap would cycle a lookahead nobody can see. The null clears a tap
        // left by an earlier frame, in case the host reapplies frames to the same view.
        if (!config.preview) {
            val pi =
                SparklineTapReceiver.tapIntent(
                        context,
                        SparklineTapReceiver.SURFACE_FIELD,
                        R.layout.barberfish_sparkline,
                    )
                    .takeUnless { state.noRoute }
            rv.setOnClickPendingIntent(R.id.sparkline_root, pi)
        }
        return rv
    }

    companion object {
        const val TYPE_ID = "elevation-sparkline"
    }
}
