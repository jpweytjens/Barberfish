package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.extension.AvailableVersion
import com.jpweytjens.barberfish.extension.UpdateRecord
import com.jpweytjens.barberfish.extension.announceUpdate
import com.jpweytjens.barberfish.extension.newerThan
import com.jpweytjens.barberfish.extension.parseManifest
import io.hammerhead.karooext.models.RideState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateNoticeTest {

    private val manifest =
        """
        {
            "label": "Barberfish",
            "packageName": "com.jpweytjens.barberfish",
            "latestApkUrl": "https://example.org/barberfish.apk",
            "latestVersion": "5.1",
            "latestVersionCode": 16,
            "releaseNotes": "",
            "tags": ["performance"]
        }
        """
            .trimIndent()

    @Test
    fun `parseManifest reads the version name and code`() {
        assertEquals(AvailableVersion("5.1", 16), parseManifest(manifest.encodeToByteArray()))
    }

    @Test
    fun `parseManifest gives null for a manifest without a version`() {
        assertNull(parseManifest("{}".encodeToByteArray()))
        assertNull(parseManifest("not json".encodeToByteArray()))
    }

    /** One rider's Karoo: the stored record, what was posted, and the ride states it reports. */
    private class Karoo(var record: UpdateRecord = UpdateRecord()) {
        val posted = mutableListOf<AvailableVersion>()
        var writes = 0

        suspend fun announce(
            installedCode: Int,
            fetched: AvailableVersion?,
            rideStates: Flow<RideState> = flowOf(RideState.Idle),
        ) =
            announceUpdate(
                installedCode = installedCode,
                fetchLatest = { fetched },
                rideStates = rideStates,
                editRecord = { change ->
                    writes++
                    change(record).also { record = it }
                },
                post = { posted += it },
            )
    }

    @Test
    fun `posts once when idle`() = runTest {
        val karoo = Karoo()
        karoo.announce(installedCode = 15, fetched = AvailableVersion("5.1", 16))
        assertEquals(listOf(AvailableVersion("5.1", 16)), karoo.posted)
        assertEquals(
            UpdateRecord(latest = AvailableVersion("5.1", 16), notifiedCode = 16),
            karoo.record,
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `waits for idle`() = runTest {
        val karoo = Karoo()
        val rideStates = flow {
            emit(RideState.Recording)
            delay(1_000)
            emit(RideState.Paused(true))
            delay(1_000)
            emit(RideState.Idle)
        }
        launch { karoo.announce(15, AvailableVersion("5.1", 16), rideStates) }
        runCurrent()
        assertEquals(emptyList<AvailableVersion>(), karoo.posted)
        advanceTimeBy(1_500)
        assertEquals(emptyList<AvailableVersion>(), karoo.posted)
        advanceTimeBy(1_000)
        assertEquals(listOf(AvailableVersion("5.1", 16)), karoo.posted)
    }

    @Test
    fun `no repost for the same version`() = runTest {
        val karoo = Karoo(UpdateRecord(AvailableVersion("5.1", 16), notifiedCode = 16))
        karoo.announce(15, AvailableVersion("5.1", 16))
        assertEquals(emptyList<AvailableVersion>(), karoo.posted)
    }

    @Test
    fun `posts again for a newer version`() = runTest {
        val karoo = Karoo(UpdateRecord(AvailableVersion("5.1", 16), notifiedCode = 16))
        karoo.announce(15, AvailableVersion("5.2", 17))
        assertEquals(listOf(AvailableVersion("5.2", 17)), karoo.posted)
        assertEquals(17, karoo.record.notifiedCode)
    }

    @Test
    fun `no banner when current or ahead`() = runTest {
        val current = Karoo()
        current.announce(installedCode = 16, fetched = AvailableVersion("5.1", 16))
        val ahead = Karoo()
        ahead.announce(installedCode = 20, fetched = AvailableVersion("5.1", 16))
        assertEquals(emptyList<AvailableVersion>(), current.posted + ahead.posted)
        assertNull(ahead.record.newerThan(20))
        assertEquals(AvailableVersion("5.1", 16), ahead.record.newerThan(15))
    }

    @Test
    fun `failed fetch keeps the record`() = runTest {
        val karoo = Karoo(UpdateRecord(AvailableVersion("5.1", 16)))
        karoo.announce(15, fetched = null)
        assertEquals(emptyList<AvailableVersion>(), karoo.posted)
        assertEquals(0, karoo.writes)
        assertEquals(UpdateRecord(AvailableVersion("5.1", 16)), karoo.record)
    }
}
