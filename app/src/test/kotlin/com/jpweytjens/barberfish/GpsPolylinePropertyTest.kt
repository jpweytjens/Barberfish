package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.LatLng
import com.jpweytjens.barberfish.datatype.shared.cumulativeDistancesM
import com.jpweytjens.barberfish.datatype.shared.decodeGpsPolyline
import com.jpweytjens.barberfish.datatype.shared.encodeGpsPolyline
import com.jpweytjens.barberfish.datatype.shared.latLngDistanceM
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.numericDouble
import io.kotest.property.arbitrary.pair
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// A point on the 1e-5 degree grid the encoding stores. Dividing by 1e5 is what the decoder does,
// so a round-trip compares exactly.
private val gridPoint: Arb<LatLng> =
    Arb.bind(Arb.int(-9_000_000..9_000_000), Arb.int(-18_000_000..18_000_000)) { lat, lng ->
        LatLng(lat / 1e5, lng / 1e5)
    }

// One point in four is doubled, so repeated neighbours (zero-length segments) occur.
private fun gridPolyline(sizes: IntRange): Arb<List<LatLng>> =
    Arb.list(Arb.pair(gridPoint, Arb.int(0..3)), sizes).map { drawn ->
        drawn.flatMap { (point, roll) -> if (roll == 0) listOf(point, point) else listOf(point) }
    }

private val anyPoint: Arb<LatLng> =
    Arb.bind(Arb.numericDouble(-90.0, 90.0), Arb.numericDouble(-180.0, 180.0)) { lat, lng ->
        LatLng(lat, lng)
    }

class GpsPolylinePropertyTest {

    @Test
    fun `decode inverts encode on the grid`() =
        runBlocking<Unit> {
            checkAll(gridPolyline(0..200)) { points ->
                assertEquals(points, decodeGpsPolyline(encodeGpsPolyline(points)))
            }
        }

    @Test
    fun `encode inverts decode on encoder output`() =
        runBlocking<Unit> {
            checkAll(gridPolyline(0..200)) { points ->
                val encoded = encodeGpsPolyline(points)
                assertEquals(encoded, encodeGpsPolyline(decodeGpsPolyline(encoded)))
            }
        }

    @Test
    fun `cumulative distances start at zero and never decrease`() =
        runBlocking<Unit> {
            checkAll(Arb.list(anyPoint, 0..100)) { points ->
                val distances = cumulativeDistancesM(points)
                assertEquals(points.size, distances.size)
                if (distances.isNotEmpty()) assertEquals(0.0, distances[0], 0.0)
                for (i in 1 until distances.size) {
                    assertTrue("decreases at $i", distances[i] >= distances[i - 1])
                }
            }
        }

    @Test
    fun `distance is symmetric, non-negative and zero to itself`() =
        runBlocking<Unit> {
            checkAll(anyPoint, anyPoint) { a, b ->
                assertEquals(latLngDistanceM(a, b), latLngDistanceM(b, a), 0.0)
                assertTrue(latLngDistanceM(a, b) >= 0.0)
                assertEquals(0.0, latLngDistanceM(a, a), 0.0)
            }
        }

    @Test
    fun `a truncated encoding decodes to the points that are complete`() =
        runBlocking<Unit> {
            checkAll(gridPolyline(1..20)) { points ->
                val encoded = encodeGpsPolyline(points)
                for (length in 0..encoded.length) {
                    val decoded = decodeGpsPolyline(encoded.take(length))
                    assertEquals(points.take(decoded.size), decoded)
                }
            }
        }

    @Test
    fun `decode never throws on an arbitrary string`() =
        runBlocking<Unit> { checkAll(Arb.string()) { decodeGpsPolyline(it) } }

    // The shrunk counterexample: a latitude with no longitude after it.
    @Test
    fun `a lone latitude decodes to no points`() {
        assertEquals(emptyList<LatLng>(), decodeGpsPolyline("I"))
    }
}
