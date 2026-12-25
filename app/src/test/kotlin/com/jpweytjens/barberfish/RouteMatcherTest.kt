package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.road.MatchedRoad
import com.jpweytjens.barberfish.road.MatchedRoadLine
import com.jpweytjens.barberfish.road.RoadEngine
import com.jpweytjens.barberfish.road.RouteLine
import com.jpweytjens.barberfish.road.RouteMatchStatus
import com.jpweytjens.barberfish.road.RouteMatcher
import com.jpweytjens.barberfish.route.LatLng
import com.jpweytjens.barberfish.route.cumulativeDistancesM
import com.jpweytjens.barberfish.route.decodeGpsPolyline
import com.jpweytjens.barberfish.route.encodeGpsPolyline
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RouteMatcherTest {
    // A line east along the polyline grid: [steps] chords of 50.1 m, [latE5] grid rows north.
    private fun route(steps: Int, latE5: Int = 0): String =
        encodeGpsPolyline((0..steps).map { LatLng(latE5 * 1e-5, it * 45 * 1e-5) })

    // 60.1 km: pieces of 200, 500 and 500 chords.
    private val routeA = route(1200)
    private val pointsA = decodeGpsPolyline(routeA)
    private val cumA = cumulativeDistancesM(pointsA)
    private val routeB = route(1200, latE5 = 90)
    private val pointsB = decodeGpsPolyline(routeB)

    // One piece each.
    private val shortA = route(100)
    private val shortB = route(100, latE5 = 90)

    private val status = MutableStateFlow(RouteMatchStatus.IDLE)

    private fun TestScope.matcher(engine: RoadEngine, wanted: Flow<RouteLine?> = emptyFlow()) =
        RouteMatcher(engine, backgroundScope, wanted, status)

    private fun kmOfFirstPoint(call: List<LatLng>) = cumA[pointsA.indexOf(call.first())] / 1000

    @Test
    fun pieces_are_matched_from_the_rider_outward() = runTest {
        val engine = FakeEngine()
        matcher(engine).match(routeA, reversed = false, riderM = 20_000.0)
        runCurrent()
        assertEquals(4, engine.calls.size)
        listOf(19.7, 29.7, 54.8, 0.0).forEachIndexed { i, km ->
            assertEquals(km, kmOfFirstPoint(engine.calls[i]), 0.1)
        }
    }

    @Test
    fun an_echoing_engine_makes_every_chord_follow() = runTest {
        val matcher = matcher(FakeEngine())
        assertNull(matcher.line.value)
        matcher.match(routeA, false, 20_000.0)
        runCurrent()
        assertEquals(1200, matcher.line.value!!.followingChords)
        assertEquals(pointsA, matcher.line.value!!.points)
        assertEquals(RouteMatchStatus.FOLLOWING, status.value)
    }

    @Test
    fun overlap_chords_are_not_kept() = runTest {
        val matcher =
            matcher(FakeEngine { call, points -> MatchedRoad(points).takeIf { call == 0 } })
        matcher.match(routeA, false, 20_000.0)
        runCurrent()
        // The first piece was sent with 300 m extra at both ends and keeps its 10 km only.
        assertEquals(200, matcher.line.value!!.followingChords)
        assertEquals(RouteMatchStatus.FOLLOWING, status.value)
    }

    @Test
    fun a_piece_without_an_answer_leaves_the_others() = runTest {
        val engine = FakeEngine { call, points -> MatchedRoad(points).takeIf { call != 1 } }
        val matcher = matcher(engine)
        matcher.match(routeA, false, 20_000.0)
        runCurrent()
        assertEquals(4, engine.calls.size)
        assertEquals(1200 - 500, matcher.line.value!!.followingChords)
    }

    @Test
    fun a_road_that_cannot_be_read_costs_its_piece_and_nothing_else() = runTest {
        val broken =
            object : AbstractList<LatLng>() {
                override val size = 5

                override fun get(index: Int): LatLng = error("unreadable road")
            }
        val engine = FakeEngine { call, points ->
            if (call == 0) MatchedRoad(broken) else MatchedRoad(points)
        }
        val matcher = matcher(engine)
        matcher.match(routeA, false, 0.0)
        runCurrent()
        assertEquals(3, engine.calls.size)
        assertEquals(1200 - 200, matcher.line.value!!.followingChords)
        assertEquals(RouteMatchStatus.FOLLOWING, status.value)
    }

    @Test
    fun no_answer_at_all_ends_as_no_map() = runTest {
        val engine = FakeEngine { _, _ -> null }
        val matcher = matcher(engine)
        matcher.match(routeA, false, 20_000.0)
        runCurrent()
        assertEquals(4, engine.calls.size)
        assertNull(matcher.line.value)
        assertEquals(RouteMatchStatus.NO_MAP, status.value)
    }

    @Test
    fun a_road_nowhere_near_the_route_ends_as_no_map() = runTest {
        val matcher = matcher(FakeEngine { _, _ -> MatchedRoad(pointsB) })
        matcher.match(routeA, false, 0.0)
        runCurrent()
        assertNull(matcher.line.value)
        assertEquals(RouteMatchStatus.NO_MAP, status.value)
    }

    @Test
    fun a_route_change_drops_the_running_match_and_the_pieces_behind_it() = runTest {
        lateinit var matcher: RouteMatcher
        val engine = FakeEngine { call, points ->
            if (call == 0) matcher.match(routeB, false, 0.0)
            MatchedRoad(points)
        }
        matcher = matcher(engine)
        matcher.match(routeA, false, 0.0)
        runCurrent()
        assertEquals(1, engine.calls.count { it.first() in pointsA })
        assertEquals(pointsB, matcher.line.value!!.points)
        assertEquals(1200, matcher.line.value!!.followingChords)
    }

    // The next three change the route after the match has returned.

    @Test
    fun a_stop_after_the_match_returned_publishes_nothing() = runTest {
        lateinit var matcher: RouteMatcher
        val engine = FakeEngine { _, points ->
            MatchedRoad(TripwireList(points) { matcher.stop() })
        }
        matcher = matcher(engine)
        matcher.match(routeA, false, 0.0)
        runCurrent()
        assertNull(matcher.line.value)
        assertEquals(RouteMatchStatus.IDLE, status.value)
        assertEquals(1, engine.calls.size)
    }

    @Test
    fun a_route_change_after_the_match_returned_keeps_the_new_route_clean() = runTest {
        lateinit var matcher: RouteMatcher
        val engine = FakeEngine { call, points ->
            if (call == 0) {
                MatchedRoad(TripwireList(points) { matcher.match(routeB, false, 0.0) })
            } else {
                MatchedRoad(points)
            }
        }
        matcher = matcher(engine)
        val seen = mutableListOf<MatchedRoadLine?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            matcher.line.toList(seen)
        }
        matcher.match(routeA, false, 0.0)
        runCurrent()
        assertEquals(pointsB, matcher.line.value!!.points)
        assertTrue(seen.filterNotNull().isNotEmpty())
        assertTrue(seen.filterNotNull().all { it.points == pointsB })
    }

    @Test
    fun a_late_no_map_does_not_overwrite_the_new_routes_status() = runTest {
        lateinit var matcher: RouteMatcher
        val engine = FakeEngine { call, points ->
            if (call == 0) {
                // Route A's only piece gets no answer, after route B has taken over.
                matcher.match(shortB, false, 0.0)
                null
            } else {
                MatchedRoad(points)
            }
        }
        matcher = matcher(engine)
        val seen = mutableListOf<RouteMatchStatus>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { status.toList(seen) }
        matcher.match(shortA, false, 0.0)
        runCurrent()
        assertEquals(2, engine.calls.size)
        assertEquals(RouteMatchStatus.FOLLOWING, status.value)
        assertFalse(RouteMatchStatus.NO_MAP in seen)
    }

    @Test
    fun stop_wins_against_a_job_on_another_thread() {
        // Real threads. Probabilistic: it can pass on a broken build, it cannot fail on a
        // correct one.
        val scope = CoroutineScope(Dispatchers.Default)
        val matcher = RouteMatcher(FakeEngineThreadSafe, scope, emptyFlow(), status)
        val short = route(20)
        repeat(2_000) {
            matcher.match(short, false, 0.0)
            if (it % 2 == 0) Thread.yield()
            matcher.stop()
            assertNull(matcher.line.value)
            assertEquals(RouteMatchStatus.IDLE, status.value)
        }
        runBlocking { scope.coroutineContext.job.children.toList().joinAll() }
        assertNull(matcher.line.value)
        assertEquals(RouteMatchStatus.IDLE, status.value)
        scope.cancel()
    }

    private object FakeEngineThreadSafe : RoadEngine {
        override fun match(points: List<LatLng>) = MatchedRoad(points)
    }

    // The watch.

    @Test
    fun a_route_no_longer_wanted_is_dropped() = runTest {
        val a = RouteLine(routeA, false)
        val wanted = MutableStateFlow<RouteLine?>(a)
        val matcher = matcher(FakeEngine(), wanted)
        for (other in listOf(null, RouteLine(routeB, false), RouteLine(routeA, true))) {
            wanted.value = a
            matcher.match(routeA, false, 0.0)
            runCurrent()
            assertEquals(RouteMatchStatus.FOLLOWING, status.value)
            wanted.value = other
            runCurrent()
            assertNull(matcher.line.value)
            assertEquals(RouteMatchStatus.IDLE, status.value)
        }
    }

    @Test
    fun an_unwanted_route_stops_being_matched() = runTest {
        val wanted = MutableStateFlow<RouteLine?>(RouteLine(routeA, false))
        val engine = FakeEngine { call, points ->
            if (call == 0) wanted.value = null
            MatchedRoad(points)
        }
        val matcher = matcher(engine, wanted)
        matcher.match(routeA, false, 0.0)
        runCurrent()
        assertEquals(1, engine.calls.size)
        assertNull(matcher.line.value)
        assertEquals(RouteMatchStatus.IDLE, status.value)
    }

    @Test
    fun a_wanted_route_is_left_alone() = runTest {
        val wanted = MutableSharedFlow<RouteLine?>(replay = 1)
        wanted.emit(RouteLine(routeA, false))
        val engine = FakeEngine()
        val matcher = matcher(engine, wanted)
        matcher.match(routeA, false, 0.0)
        runCurrent()
        wanted.emit(RouteLine(routeA, false))
        runCurrent()
        assertEquals(1200, matcher.line.value!!.followingChords)
        assertEquals(3, engine.calls.size)
    }

    @Test
    fun the_watch_of_an_old_route_does_not_stop_the_new_one() = runTest {
        val wanted = MutableStateFlow<RouteLine?>(RouteLine(routeA, false))
        val matcher = matcher(FakeEngine(), wanted)
        matcher.match(routeA, false, 0.0)
        runCurrent()
        // No dispatch in between: route A's watch wakes after route B is being followed.
        wanted.value = RouteLine(routeB, false)
        matcher.match(routeB, false, 0.0)
        runCurrent()
        assertEquals(pointsB, matcher.line.value!!.points)
        assertEquals(RouteMatchStatus.FOLLOWING, status.value)
    }

    @Test
    fun a_route_followed_while_another_is_wanted_is_stopped() = runTest {
        val wanted = MutableStateFlow<RouteLine?>(RouteLine(routeA, false))
        val matcher = matcher(FakeEngine(), wanted)
        matcher.match(routeB, false, 0.0)
        runCurrent()
        assertNull(matcher.line.value)
        assertEquals(RouteMatchStatus.IDLE, status.value)
    }

    @Test
    fun following_the_same_route_again_matches_nothing_new() = runTest {
        val engine = FakeEngine()
        val matcher = matcher(engine)
        matcher.match(routeA, false, 0.0)
        runCurrent()
        val line = matcher.line.value
        matcher.match(routeA, false, 30_000.0)
        runCurrent()
        assertEquals(3, engine.calls.size)
        assertTrue(line === matcher.line.value)
    }

    @Test
    fun a_reversed_route_starts_at_the_rider_and_matches_in_saved_order() = runTest {
        val engine = FakeEngine()
        val matcher = matcher(engine)
        matcher.match(routeA, reversed = true, riderM = 0.0)
        runCurrent()
        // The ride starts at the saved line's end: its last 10 km, plus 300 m of overlap.
        val first = engine.calls.first()
        assertEquals(pointsA.last(), first.last())
        assertEquals(cumA.last() / 1000 - 10.3, kmOfFirstPoint(first), 0.1)
        assertEquals(pointsA.subList(pointsA.indexOf(first.first()), pointsA.size), first)
        assertEquals(1200, matcher.line.value!!.followingChords)
        assertEquals(pointsA, matcher.line.value!!.points)
    }

    @Test
    fun stop_drops_the_line_and_goes_idle() = runTest {
        val engine = FakeEngine()
        val matcher = matcher(engine)
        matcher.match(routeA, false, 0.0)
        runCurrent()
        matcher.stop()
        assertNull(matcher.line.value)
        assertEquals(RouteMatchStatus.IDLE, status.value)
        // Stopped, the same route can be followed again.
        matcher.match(routeA, false, 0.0)
        runCurrent()
        assertEquals(6, engine.calls.size)
        assertEquals(RouteMatchStatus.FOLLOWING, status.value)
    }

    @Test
    fun a_route_too_short_to_have_a_chord_ends_as_no_map() = runTest {
        val engine = FakeEngine()
        val matcher = matcher(engine)
        matcher.match(route(0), false, 0.0)
        runCurrent()
        matcher.stop()
        matcher.match("", false, 0.0)
        runCurrent()
        assertTrue(engine.calls.isEmpty())
        assertNull(matcher.line.value)
        assertEquals(RouteMatchStatus.NO_MAP, status.value)
    }
}
