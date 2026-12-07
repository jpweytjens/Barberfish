package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.EffectiveGradeMapTuning
import com.jpweytjens.barberfish.datatype.shared.FollowedRoute
import com.jpweytjens.barberfish.datatype.shared.LatLng
import com.jpweytjens.barberfish.datatype.shared.MatchedRoadLine
import com.jpweytjens.barberfish.datatype.shared.cumulativeDistancesM
import com.jpweytjens.barberfish.datatype.shared.decodeGpsPolyline
import com.jpweytjens.barberfish.extension.ElevationSimplification
import com.jpweytjens.barberfish.extension.GradeMapConfigInputs
import com.jpweytjens.barberfish.extension.GradeMapWidth
import com.jpweytjens.barberfish.extension.GradePalette
import com.jpweytjens.barberfish.extension.RejoinRoad
import io.hammerhead.karooext.models.OnNavigationState.NavigationState
import io.hammerhead.karooext.models.Symbol
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.filter
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.numericDouble
import io.kotest.property.arbitrary.numericFloat
import io.kotest.property.arbitrary.orNull
import io.kotest.property.arbitrary.pair
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import java.lang.reflect.Modifier
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// --- Generators -----------------------------------------------------------------

private val gpsPolyline: Arb<String> =
    Arb.list(
            Arb.bind(Arb.int(-9_000_000..9_000_000), Arb.int(-18_000_000..18_000_000)) { lat, lng ->
                LatLng(lat / 1e5, lng / 1e5)
            },
            1..30,
        )
        .map(RouteFixtures::encoded)

private val elevationPolyline: Arb<String> =
    Arb.list(Arb.pair(Arb.numericFloat(0f, 100_000f), Arb.numericFloat(0f, 3000f)), 1..30)
        .map(RouteFixtures::encodeElevation)

private val poi: Arb<Symbol.POI> =
    Arb.bind(Arb.string(1..8), Arb.numericDouble(-90.0, 90.0), Arb.numericDouble(-180.0, 180.0)) {
        id,
        lat,
        lng ->
        Symbol.POI(id = id, lat = lat, lng = lng)
    }

private val climb: Arb<NavigationState.Climb> =
    Arb.bind(
        Arb.numericDouble(0.0, 100_000.0),
        Arb.numericDouble(100.0, 20_000.0),
        Arb.numericDouble(1.0, 20.0),
    ) { start, length, grade ->
        NavigationState.Climb(
            startDistance = start,
            length = length,
            grade = grade,
            totalElevation = length * grade / 100.0,
        )
    }

private val routeLengthM: Arb<Double> = Arb.numericDouble(0.0, 500_000.0)

private val edge: Arb<Double?> = Arb.numericDouble(-30.0, 30.0).orNull()

private val route: Arb<FollowedRoute> =
    Arb.bind(
        gpsPolyline,
        elevationPolyline.orNull(),
        Arb.boolean(),
        routeLengthM,
        gpsPolyline.orNull(),
        Arb.numericDouble(0.0, 5000.0).orNull(),
        Arb.string().orNull(),
        poi.orNull(),
    ) { polyline, elevation, reversed, lengthM, rejoin, rejoinDistanceM, name, destination ->
        FollowedRoute(
            polyline = polyline,
            elevationPolyline = elevation,
            reversed = reversed,
            distanceM = lengthM,
            climbs = emptyList(),
            pois = emptyList(),
            rejoinPolyline = rejoin,
            rejoinDistanceM = rejoinDistanceM,
            name = name,
            destination = destination,
        )
    }

private val tuning: Arb<EffectiveGradeMapTuning> =
    Arb.bind(Arb.int(0..10), Arb.enum<ElevationSimplification>(), edge, edge) {
        skipBands,
        simplification,
        climbEdge,
        descentEdge ->
        EffectiveGradeMapTuning(skipBands, simplification, climbEdge, descentEdge)
    }

private val inputs: Arb<GradeMapConfigInputs> =
    Arb.bind(
        Arb.boolean(),
        Arb.numericDouble(0.0, 1.0),
        Arb.enum<GradeMapWidth>(),
        Arb.enum<GradePalette>(),
        tuning,
        route.orNull(),
    ) { enabled, chevronBlend, width, palette, tuning, route ->
        GradeMapConfigInputs(enabled, chevronBlend, width, palette, tuning, route)
    }

// A matched line is compared by identity, so every value drawn differs from every other.
private val roadLine: Arb<MatchedRoadLine> = gpsPolyline.map { encoded ->
    decodeGpsPolyline(encoded).let { MatchedRoadLine(it, cumulativeDistancesM(it)) }
}

private fun rejoinRoad(rejoinPolyline: String, line: MatchedRoadLine?): RejoinRoad? = line?.let {
    RejoinRoad(rejoinPolyline, it, emptyList())
}

private fun <T> twoDifferent(values: Arb<T>): Arb<Pair<T, T>> =
    Arb.pair(values, values).filter { (a, b) -> a != b }

// The rejoin offset is bucketed to 50 m; a bucket index and an offset inside the bucket.
private const val REJOIN_BUCKET_M = 50.0

private fun rejoinDistanceM(bucket: Int, offsetM: Double) = bucket * REJOIN_BUCKET_M + offsetM

private val offsetInBucket: Arb<Double> = Arb.numericDouble(0.0, REJOIN_BUCKET_M - 1.0)

// --- The classification ---------------------------------------------------------

/** A property about one field, given that field's name as "Class.field". */
private typealias Check = suspend (String) -> Unit

/**
 * What a rebuild does with one field: [changes] proves two values of it give different signatures,
 * [ignores] proves two values give the same one, for the stated [exemption]. A field may have both,
 * when only part of its value reaches the signature. [nested] fields hold a class whose own fields
 * are classified.
 */
private class Rule(
    val changes: Check? = null,
    val ignores: Check? = null,
    val exemption: String? = null,
    val nested: Boolean = false,
)

private fun <T> signatureChanges(
    values: Arb<T>,
    set: (GradeMapConfigInputs, FollowedRoute, T) -> GradeMapConfigInputs,
): Check = { field ->
    checkAll(inputs, route, twoDifferent(values)) { base, route, (a, b) ->
        assertSignatureChanges(field, set(base, route, a), set(base, route, b))
    }
}

private fun <T> signatureIgnores(
    values: Arb<T>,
    set: (GradeMapConfigInputs, FollowedRoute, T) -> GradeMapConfigInputs,
): Check = { field ->
    checkAll(inputs, route, twoDifferent(values)) { base, route, (a, b) ->
        assertSignatureIgnores(field, set(base, route, a), set(base, route, b))
    }
}

private fun <T> onTuning(change: EffectiveGradeMapTuning.(T) -> EffectiveGradeMapTuning) =
    { base: GradeMapConfigInputs, _: FollowedRoute, value: T ->
        base.copy(tuning = base.tuning.change(value))
    }

private fun <T> onRoute(change: FollowedRoute.(T) -> FollowedRoute) =
    { base: GradeMapConfigInputs, route: FollowedRoute, value: T ->
        base.copy(route = route.change(value))
    }

private val classification: Map<Class<*>, Map<String, Rule>> =
    mapOf(
        GradeMapConfigInputs::class.java to
            mapOf(
                "enabled" to
                    Rule(
                        changes = signatureChanges(Arb.boolean()) { b, _, v -> b.copy(enabled = v) }
                    ),
                "chevronBlend" to
                    Rule(
                        changes =
                            signatureChanges(Arb.numericDouble(0.0, 1.0)) { b, _, v ->
                                b.copy(chevronBlend = v)
                            }
                    ),
                "width" to
                    Rule(
                        changes =
                            signatureChanges(Arb.enum<GradeMapWidth>()) { b, _, v ->
                                b.copy(width = v)
                            }
                    ),
                "palette" to
                    Rule(
                        changes =
                            signatureChanges(Arb.enum<GradePalette>()) { b, _, v ->
                                b.copy(palette = v)
                            }
                    ),
                "tuning" to Rule(nested = true),
                "route" to Rule(nested = true),
                "followRoad" to
                    Rule(
                        changes =
                            signatureChanges(Arb.boolean()) { b, _, v -> b.copy(followRoad = v) }
                    ),
                "road" to
                    Rule(
                        changes =
                            signatureChanges(roadLine.orNull()) { b, _, v ->
                                b.copy(followRoad = true, road = v)
                            },
                        ignores =
                            signatureIgnores(roadLine.orNull()) { b, _, v ->
                                b.copy(followRoad = false, road = v)
                            },
                        exemption =
                            "while the road is not followed the band is drawn on the route's " +
                                "own chords, whatever was matched",
                    ),
                "rejoinRoad" to
                    Rule(
                        changes = { field ->
                            checkAll(inputs, route, gpsPolyline, twoDifferent(roadLine.orNull())) {
                                base,
                                route,
                                line,
                                (a, b) ->
                                val offRoute = base.copy(route = route.copy(rejoinPolyline = line))
                                assertSignatureChanges(
                                    field,
                                    offRoute.copy(rejoinRoad = rejoinRoad(line, a)),
                                    offRoute.copy(rejoinRoad = rejoinRoad(line, b)),
                                )
                            }
                        },
                        ignores = { field ->
                            checkAll(
                                inputs,
                                route,
                                twoDifferent(gpsPolyline),
                                twoDifferent(roadLine.orNull()),
                            ) { base, route, (line, another), (a, b) ->
                                val offRoute = base.copy(route = route.copy(rejoinPolyline = line))
                                assertSignatureIgnores(
                                    field,
                                    offRoute.copy(rejoinRoad = rejoinRoad(another, a)),
                                    offRoute.copy(rejoinRoad = rejoinRoad(another, b)),
                                )
                            }
                        },
                        exemption = "a result for another rejoin line is not drawn",
                    ),
            ),
        EffectiveGradeMapTuning::class.java to
            mapOf(
                "skipBands" to
                    Rule(
                        changes =
                            signatureChanges(Arb.int(0..10), onTuning { copy(skipBands = it) })
                    ),
                "simplification" to
                    Rule(
                        changes =
                            signatureChanges(
                                Arb.enum<ElevationSimplification>(),
                                onTuning { copy(simplification = it) },
                            )
                    ),
                "climbEdge" to
                    Rule(changes = signatureChanges(edge, onTuning { copy(climbEdge = it) })),
                "descentEdge" to
                    Rule(changes = signatureChanges(edge, onTuning { copy(descentEdge = it) })),
            ),
        FollowedRoute::class.java to
            mapOf(
                "polyline" to
                    Rule(changes = signatureChanges(gpsPolyline, onRoute { copy(polyline = it) })),
                "elevationPolyline" to
                    Rule(
                        changes =
                            signatureChanges(
                                elevationPolyline.orNull(),
                                onRoute { copy(elevationPolyline = it) },
                            )
                    ),
                "reversed" to
                    Rule(
                        changes = signatureChanges(Arb.boolean(), onRoute { copy(reversed = it) })
                    ),
                "rejoinPolyline" to
                    Rule(
                        changes =
                            signatureChanges(
                                gpsPolyline.orNull(),
                                onRoute { copy(rejoinPolyline = it) },
                            )
                    ),
                "rejoinDistanceM" to
                    Rule(
                        changes = { field ->
                            checkAll(
                                inputs,
                                route,
                                twoDifferent(Arb.int(0..200)),
                                offsetInBucket,
                                offsetInBucket,
                            ) { base, route, (bucketA, bucketB), offsetA, offsetB ->
                                val a =
                                    route.copy(rejoinDistanceM = rejoinDistanceM(bucketA, offsetA))
                                val b =
                                    route.copy(rejoinDistanceM = rejoinDistanceM(bucketB, offsetB))
                                assertSignatureChanges(
                                    field,
                                    base.copy(route = a),
                                    base.copy(route = b),
                                )
                            }
                        },
                        ignores =
                            signatureIgnores(
                                offsetInBucket.map { rejoinDistanceM(3, it) },
                                onRoute { copy(rejoinDistanceM = it) },
                            ),
                        exemption =
                            "bucketed to 50 m, so the filler follows the rider along the " +
                                "rejoin path without a rebuild per metre",
                    ),
                "destination" to
                    Rule(
                        changes = { field ->
                            checkAll(inputs, route, poi) { base, route, pin ->
                                assertSignatureChanges(
                                    field,
                                    base.copy(route = route.copy(destination = null)),
                                    base.copy(route = route.copy(destination = pin)),
                                )
                            }
                        },
                        ignores = signatureIgnores(poi, onRoute { copy(destination = it) }),
                        exemption =
                            "only a loaded route against a route to a pin matters; a different " +
                                "pin arrives with a different polyline",
                    ),
                "climbs" to
                    Rule(
                        ignores =
                            signatureIgnores(Arb.list(climb, 0..5), onRoute { copy(climbs = it) }),
                        exemption =
                            "the map colours from the elevation polyline, and the list shrinks " +
                                "at each climb foot",
                    ),
                "pois" to
                    Rule(
                        ignores =
                            signatureIgnores(Arb.list(poi, 0..5), onRoute { copy(pois = it) }),
                        exemption = "not drawn by the grade map",
                    ),
                "name" to
                    Rule(
                        ignores =
                            signatureIgnores(Arb.string().orNull(), onRoute { copy(name = it) }),
                        exemption = "not drawn by the grade map",
                    ),
                "distanceM" to
                    Rule(
                        ignores = signatureIgnores(routeLengthM, onRoute { copy(distanceM = it) }),
                        exemption =
                            "for a route to a pin it is computed from the two polylines in the " +
                                "signature; for a loaded route it is assumed fixed for a given " +
                                "polyline",
                    ),
            ),
    )

/** Every classified field of [inputs] that holds a value, keyed "Class.field". */
private fun fieldValues(inputs: GradeMapConfigInputs): Map<String, Any?> =
    listOfNotNull(inputs, inputs.tuning, inputs.route)
        .flatMap { owner ->
            classification
                .getValue(owner.javaClass)
                .filterValues { !it.nested }
                .keys
                .map { field ->
                    val declared = owner.javaClass.getDeclaredField(field)
                    declared.isAccessible = true
                    "${owner.javaClass.simpleName}.$field" to declared.get(owner)
                }
        }
        .toMap()

// A check proves something about its field only if that field is the one thing that differs.
private fun assertOnlyFieldDiffers(
    field: String,
    a: GradeMapConfigInputs,
    b: GradeMapConfigInputs,
) {
    val valuesA = fieldValues(a)
    val valuesB = fieldValues(b)
    val differing = (valuesA.keys + valuesB.keys).filter { valuesA[it] != valuesB[it] }.toSet()
    assertEquals("fields that differ between the two inputs", setOf(field), differing)
}

private fun assertSignatureChanges(
    field: String,
    a: GradeMapConfigInputs,
    b: GradeMapConfigInputs,
) {
    assertOnlyFieldDiffers(field, a, b)
    assertNotEquals(a.signature(), b.signature())
}

private fun assertSignatureIgnores(
    field: String,
    a: GradeMapConfigInputs,
    b: GradeMapConfigInputs,
) {
    assertOnlyFieldDiffers(field, a, b)
    assertEquals(a.signature(), b.signature())
}

private suspend fun runNamed(owner: Class<*>, field: String, check: Check) {
    try {
        check("${owner.simpleName}.$field")
    } catch (e: AssertionError) {
        throw AssertionError("${owner.simpleName}.$field: ${e.message}", e)
    }
}

class GradeMapSignaturePropertyTest {

    @Test
    fun `every field is classified`() {
        classification.forEach { (owner, rules) ->
            val fields =
                owner.declaredFields
                    .filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic }
                    .map { it.name }
                    .toSet()
            assertEquals("fields of ${owner.simpleName}", fields, rules.keys)
        }
    }

    @Test
    fun `every rule says what it proves`() {
        classification.forEach { (owner, rules) ->
            rules.forEach { (field, rule) ->
                val name = "${owner.simpleName}.$field"
                assertEquals(
                    "$name is nested or checked, not both",
                    rule.nested,
                    rule.changes == null && rule.ignores == null,
                )
                if (rule.nested) {
                    assertTrue(
                        "$name is nested, so its class is classified",
                        owner.getDeclaredField(field).type in classification.keys,
                    )
                }
                assertEquals(
                    "$name states an exemption exactly when it ignores a change",
                    rule.ignores != null,
                    rule.exemption != null,
                )
            }
        }
    }

    @Test
    fun `a must-change field changes the signature`() =
        runBlocking<Unit> {
            classification.forEach { (owner, rules) ->
                rules.forEach { (field, rule) -> rule.changes?.let { runNamed(owner, field, it) } }
            }
        }

    @Test
    fun `an exempt field leaves the signature alone`() =
        runBlocking<Unit> {
            classification.forEach { (owner, rules) ->
                rules.forEach { (field, rule) -> rule.ignores?.let { runNamed(owner, field, it) } }
            }
        }

    // "".hashCode() is 0, the value the polyline hash takes when there is no route.
    @Test
    fun `no route and an empty route have different signatures`() {
        val base =
            GradeMapConfigInputs(
                enabled = true,
                chevronBlend = 0.5,
                width = GradeMapWidth.MEDIUM,
                palette = GradePalette.KAROO,
                tuning = EffectiveGradeMapTuning(1, ElevationSimplification.HEAVY, null, null),
                route = null,
            )
        val emptyRoute =
            FollowedRoute(
                polyline = "",
                elevationPolyline = null,
                reversed = false,
                distanceM = 0.0,
                climbs = emptyList(),
                pois = emptyList(),
                rejoinPolyline = null,
                rejoinDistanceM = null,
                name = null,
                destination = null,
            )
        assertNotEquals(base.signature(), base.copy(route = emptyRoute).signature())
    }
}
