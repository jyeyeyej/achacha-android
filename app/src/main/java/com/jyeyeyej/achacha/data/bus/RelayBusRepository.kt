package com.jyeyeyej.achacha.data.bus

import com.jyeyeyej.achacha.data.bus.common.ArrivalSnapshotDto
import com.jyeyeyej.achacha.data.bus.common.RelayApiClient
import com.jyeyeyej.achacha.data.bus.common.RelayEnvelope
import com.jyeyeyej.achacha.data.bus.common.RouteDto
import com.jyeyeyej.achacha.data.bus.common.StopDto
import com.jyeyeyej.achacha.domain.model.BusRegion
import com.jyeyeyej.achacha.domain.model.BusRoute
import com.jyeyeyej.achacha.domain.model.BusStop
import com.jyeyeyej.achacha.domain.repository.BusRepository
import kotlinx.serialization.builtins.ListSerializer

class RelayBusRepository(private val api: RelayApiClient) : BusRepository {
    override suspend fun searchStops(query: String, region: BusRegion) = runCatching {
        api.get(
            path = "v1/stops",
            parameters = mapOf("region" to region.name, "query" to query),
            deserializer = RelayEnvelope.serializer(ListSerializer(StopDto.serializer())),
        ).map(StopDto::toDomain)
    }

    override suspend fun getRoutes(stop: BusStop) = runCatching {
        api.get(
            path = "v1/routes",
            parameters = buildMap {
                put("region", stop.region.name)
                put("stopId", stop.id)
                stop.publicNumber?.let { put("publicNumber", it) }
            },
            deserializer = RelayEnvelope.serializer(ListSerializer(RouteDto.serializer())),
        ).map(RouteDto::toDomain)
    }

    override suspend fun getArrivals(stop: BusStop, route: BusRoute) = runCatching {
        api.get(
            path = "v1/arrivals",
            parameters = mapOf(
                "region" to stop.region.name,
                "stopId" to stop.id,
                "routeId" to route.id,
                "stopOrder" to route.stopOrder.toString(),
            ),
            deserializer = RelayEnvelope.serializer(ArrivalSnapshotDto.serializer()),
        ).toDomain()
    }
}
