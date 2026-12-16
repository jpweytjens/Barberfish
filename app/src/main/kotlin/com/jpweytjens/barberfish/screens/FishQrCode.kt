package com.jpweytjens.barberfish.screens

import androidx.compose.ui.graphics.Color
import com.jpweytjens.barberfish.datatype.shared.BarberfishYellow
import com.jpweytjens.barberfish.datatype.shared.Grey100
import io.nayuki.qrcodegen.QrCode
import io.nayuki.qrcodegen.QrSegment

/**
 * The QR version, its size step: 37 modules a side. A smaller one holds the address too, but its
 * error correction has little left for glare once the fish has covered its part.
 */
private const val VERSION = 5
private const val BEST_MASK = -1

/** The Barberfish logo, a character per module: K black, Y yellow, W pale grey. */
private val FISH =
    listOf(
        "...KK......",
        "...KKKK....",
        "K.KKKKKKK..",
        "KKKYYYKWWK.",
        "KYYYYYKWKWK",
        "KYYYYYKWWWK",
        "KKKYYYKWWK.",
        "K.KKYYKKK..",
        "...KYKYK...",
    )

/** [url] as a QR code with error correction to spare for the fish. */
internal fun fishQrCode(url: String): QrCode =
    QrCode.encodeSegments(
        QrSegment.makeSegments(url),
        QrCode.Ecc.HIGH,
        VERSION,
        VERSION,
        BEST_MASK,
        false,
    )

/** The color of module ([x], [y]): the fish in the middle, a white outline around it, the code. */
internal fun QrCode.moduleColor(x: Int, y: Int): Color =
    fishColor(x, y, size) ?: if (getModule(x, y)) Color.Black else Color.White

/** The fish or its outline at ([x], [y]) of a code [size] modules wide, or null outside both. */
internal fun fishColor(x: Int, y: Int, size: Int): Color? {
    val column = x - (size - FISH.first().length) / 2
    val row = y - (size - FISH.size) / 2
    return when (fishAt(column, row)) {
        'K' -> Color.Black
        'Y' -> BarberfishYellow
        'W' -> Grey100
        else -> Color.White.takeIf { touchesFish(column, row) }
    }
}

private fun fishAt(column: Int, row: Int): Char = FISH.getOrNull(row)?.getOrNull(column) ?: '.'

private fun touchesFish(column: Int, row: Int): Boolean =
    (-1..1).any { dy -> (-1..1).any { dx -> fishAt(column + dx, row + dy) != '.' } }
