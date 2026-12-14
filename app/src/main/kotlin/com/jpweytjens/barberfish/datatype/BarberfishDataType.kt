package com.jpweytjens.barberfish.datatype

import android.content.Context
import android.widget.RemoteViews
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.VIEW_UPDATE_INTERVAL_MS
import com.jpweytjens.barberfish.datatype.shared.ViewLog
import com.jpweytjens.barberfish.datatype.shared.fieldFillArgb
import com.jpweytjens.barberfish.datatype.shared.isNightMode
import com.jpweytjens.barberfish.datatype.shared.throttleLatest
import com.jpweytjens.barberfish.datatype.shared.toViewSizeConfig
import com.jpweytjens.barberfish.datatype.shared.withPlaceholder
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.streamDataFieldDesignConfig
import com.jpweytjens.barberfish.log.LogComponent
import io.hammerhead.karooext.extension.DataTypeImpl
import io.hammerhead.karooext.internal.ViewEmitter
import io.hammerhead.karooext.models.UpdateGraphicConfig
import io.hammerhead.karooext.models.ViewConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import timber.log.Timber

abstract class BarberfishBase<T>(extensionId: String, typeId: String) :
    DataTypeImpl(extensionId, typeId) {

    // `config` carries the live cell size (config.viewSize), so graphical fields can render
    // their bitmap at the true cell dimensions instead of a screen-fraction guess. Numeric
    // fields ignore it (see BarberfishDataType's delegating override).
    abstract fun liveFlow(context: Context, config: ViewConfig): Flow<T>

    abstract fun previewFlow(context: Context, config: ViewConfig): Flow<T>

    /** Renders [state]; [log] is the view's own memory of what it last wrote to the log. */
    abstract fun renderState(
        state: T,
        design: DataFieldDesignConfig,
        config: ViewConfig,
        context: Context,
        log: ViewLog,
    ): RemoteViews

    /**
     * An empty view to show while the first state is not yet ready, or null for none. A field the
     * Karoo draws its own text under needs one, opaque, to cover that text from the start.
     */
    open fun placeholder(context: Context, isNightMode: Boolean): RemoteViews? = null

    override fun startView(context: Context, config: ViewConfig, emitter: ViewEmitter) {
        // headerSp omitted here: it depends on DataFieldDesignConfig (label size), which is
        // combined into the render flow — logging toViewSizeConfig() with defaults would
        // misreport the live header size. See renderState for the design-aware sizing.
        logViewStarted(typeId, config, context)
        emitter.onNext(UpdateGraphicConfig(showHeader = false))
        val scope = CoroutineScope(Dispatchers.IO + Job())
        emitter.setCancellable { scope.cancel() }
        val log = ViewLog(typeId)
        scope.launch { views(context, config, log).collect(emitter::updateView) }
    }

    /**
     * The views this field shows, one after the other: its [placeholder] at once, if it has one,
     * then each state [renderState] draws. [log] is the view's own memory of what it last logged.
     */
    open fun views(context: Context, config: ViewConfig, log: ViewLog): Flow<RemoteViews> {
        val flow = if (config.preview) previewFlow(context, config) else liveFlow(context, config)
        val isNightMode = context::isNightMode
        val placeholder = placeholder(context, isNightMode())
        val inputs = renderInputs(flow, context.streamDataFieldDesignConfig(), isNightMode)
        // Before drawing: the SDK drops an update that comes too soon, and the last one of a
        // burst must not be the one dropped.
        val paced: Flow<Pair<T, DataFieldDesignConfig>?> =
            if (placeholder == null) inputs.throttleLatest(VIEW_UPDATE_INTERVAL_MS)
            else inputs.withPlaceholder(VIEW_UPDATE_INTERVAL_MS)
        return paced.mapNotNull { pair ->
            pair?.let { (state, design) -> renderState(state, design, config, context, log) }
                ?: placeholder
        }
    }
}

/** One line per view started: the cell the ride app gave it, which a new geometry restarts. */
internal fun logViewStarted(typeId: String, config: ViewConfig, context: Context) {
    val density = context.resources.displayMetrics.density
    val message =
        "view started type=$typeId cell=${config.viewSize.first}x${config.viewSize.second}px " +
            "density=$density text_size=${config.textSize} " +
            "grid=${config.gridSize.first}x${config.gridSize.second} preview=${config.preview}"
    Timber.tag(LogComponent.FIELD.key).i(message)
}

/**
 * The (state, design) pairs a view renders: each differs from the one before, so an update that
 * repeats what is on screen builds no RemoteViews. Night mode is read per update and counts as a
 * change, since the render reads it too: a steady value still repaints when the theme flips. A
 * renderer that falls behind sees only the latest pair, since [combine] already keeps just the
 * newest value of each input.
 */
internal fun <T, D> renderInputs(
    states: Flow<T>,
    design: Flow<D>,
    isNightMode: () -> Boolean,
): Flow<Pair<T, D>> =
    combine(states, design) { state, d -> Triple(state, d, isNightMode()) }
        .distinctUntilChanged()
        .map { (state, d, _) -> state to d }

abstract class BarberfishDataType(extensionId: String, typeId: String) :
    BarberfishBase<FieldState>(extensionId, typeId) {

    // Numeric fields don't need the cell size in their flow; they implement the context-only
    // forms and the base's config-carrying forms delegate here.
    abstract fun liveFlow(context: Context): Flow<FieldState>

    abstract fun previewFlow(context: Context): Flow<FieldState>

    final override fun liveFlow(context: Context, config: ViewConfig): Flow<FieldState> =
        liveFlow(context)

    final override fun previewFlow(context: Context, config: ViewConfig): Flow<FieldState> =
        previewFlow(context)

    override fun placeholder(context: Context, isNightMode: Boolean): RemoteViews =
        RemoteViews(context.packageName, R.layout.barberfish_field).apply {
            setInt(R.id.field_root, "setBackgroundColor", fieldFillArgb(null, isNightMode, true))
        }

    override fun renderState(
        state: FieldState,
        design: DataFieldDesignConfig,
        config: ViewConfig,
        context: Context,
        log: ViewLog,
    ): RemoteViews {
        // Previews show sample states, not the ride's.
        if (!config.preview) log.state().record(state)
        val sizeConfig = config.toViewSizeConfig(design = design)
        return barberfishFieldRemoteViews(
            field = state,
            alignment = config.alignment,
            colorMode = state.colorMode,
            sizeConfig = sizeConfig,
            preview = config.preview,
            opaque = true,
            context = context,
            // Previews render sample values, not the ride's.
            onValueSize = if (config.preview) null else log.valueSize()::record,
        )
    }
}
