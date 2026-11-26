package com.jyeyeyej.achacha.data.bus

import com.jyeyeyej.achacha.data.bus.common.ArrivalSnapshotDto
import com.jyeyeyej.achacha.data.bus.common.RelayApiClient
import com.jyeyeyej.achacha.domain.model.BusRegion
import com.jyeyeyej.achacha.domain.model.BusRoute
import com.jyeyeyej.achacha.domain.model.BusStop
import com.jyeyeyej.achacha.domain.model.RelayConfig
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class RelayBusRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: RelayBusRepository

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        repository = RelayBusRepository(
            RelayApiClient(
                configProvider = { RelayConfig(server.url("/").toString(), "test-token") },
                client = OkHttpClient(),
                json = Json { ignoreUnknownKeys = true },
                allowHttpForTests = true,
            ),
        )
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun searchStops_mapsProviderIdsAndDirection() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"data":[{"provider":"SEOUL","id":"101","publicNumber":"02003","name":"서울역","direction":"숭례문"}]}""",
            ),
        )

        val stops = repository.searchStops("서울역", BusRegion.SEOUL).getOrThrow()

        assertEquals("101", stops.single().id)
        assertEquals("02003", stops.single().publicNumber)
        assertEquals("숭례문", stops.single().direction)
        assertEquals("Bearer test-token", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun arrivals_keepVehicleId_andAllowMissingSecondBus() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"data":{"provider":"GYEONGGI","first":{"vehicleId":"11","etaSeconds":90,"remainingStops":1},"second":null,"fetchedAt":"2026-11-25T10:00:00Z","status":"PARTIAL"}}""",
            ),
        )
        val stop = BusStop("200", "수원역", "03000", "수원시", BusRegion.GYEONGGI)
        val route = BusRoute("300", "83-1", BusRegion.GYEONGGI, "수원대학교", 4)

        val result = repository.getArrivals(stop, route).getOrThrow()

        assertEquals("11", result.first?.vehicleId)
        assertEquals(90, result.first?.remainingSeconds)
        assertNull(result.second)
    }

    @Test
    fun arrivalDto_doesNotChangeVehicleId() {
        val dto = Json.decodeFromString<ArrivalSnapshotDto>(
            """{"provider":"SEOUL","first":{"vehicleId":"115065707","etaSeconds":238},"fetchedAt":"now","status":"PARTIAL"}""",
        )
        assertEquals("115065707", dto.toDomain().first?.vehicleId)
    }
}
