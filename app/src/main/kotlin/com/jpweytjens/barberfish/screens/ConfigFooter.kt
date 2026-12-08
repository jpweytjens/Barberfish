package com.jpweytjens.barberfish.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jpweytjens.barberfish.BuildConfig
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.MutedTextGrey

private val WaterFill = Color(0xFFEAF0F3)
private val WaterLine = Color(0xFFC9D3D8)

/** The water reaches below the back button, so the button floats over water, never over text. */
private val WATER_HEIGHT = 72.dp
private val FISH_SIZE = 34.dp

/** How far below the waterline the fish rests, so only its dorsal fin shows. */
private val FISH_SUBMERSION = 24.dp

private val RestingFishFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/**
 * The config screen's sign-off: the version and maker, over a waterline from which the barberfish's
 * fin pokes. Screenshot mode leaves the version out, so shots do not change with each release.
 */
@Composable
internal fun ConfigFooter(screenshotMode: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!screenshotMode) {
            Text(
                "${stringResource(R.string.extension_name)} ${BuildConfig.VERSION_NAME}",
                color = MutedTextGrey,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Text(
            "made by Johannes in the Flemish Ardennes",
            color = MutedTextGrey,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
        Box(
            modifier = Modifier.fillMaxWidth().height(WATER_HEIGHT),
            contentAlignment = Alignment.TopCenter,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_logo_bar),
                contentDescription = null,
                colorFilter = RestingFishFilter,
                alpha = 0.45f,
                modifier = Modifier.offset(y = FISH_SUBMERSION).size(FISH_SIZE),
            )
            Waterline(Modifier.matchParentSize().padding(top = FISH_SIZE))
        }
    }
}

/** A gentle wave along the top edge, filled below so whatever sits under it is hidden. */
@Composable
private fun Waterline(modifier: Modifier) {
    Canvas(modifier) {
        val crest = 3.dp.toPx()
        val waveLength = 40.dp.toPx()
        val wave =
            Path().apply {
                moveTo(0f, crest)
                var x = 0f
                while (x < size.width) {
                    quadraticTo(x + waveLength / 4, 0f, x + waveLength / 2, crest)
                    quadraticTo(x + waveLength * 3 / 4, 2 * crest, x + waveLength, crest)
                    x += waveLength
                }
            }
        val body =
            Path().apply {
                addPath(wave)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
        drawPath(body, WaterFill)
        drawPath(wave, WaterLine, style = Stroke(width = 1.2.dp.toPx()))
    }
}
