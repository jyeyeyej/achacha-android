package com.jyeyeyej.achacha.data.bus.common

import com.jyeyeyej.achacha.domain.model.ArrivalSnapshot
import com.jyeyeyej.achacha.domain.model.ArrivalStatus
import com.jyeyeyej.achacha.domain.model.BusArrival
import com.jyeyeyej.achacha.domain.model.BusRegion
import com.jyeyeyej.achacha.domain.model.BusRoute
import com.jyeyeyej.achacha.domain.model.BusStop
import kotlinx.serialization.Serializable

@Serializable
data class RelayEnvelope<T>(val data: T)

@Serializable
data class StopDto(
    val provider: String,
    val id: String,
    val publicNumber: String? = null,
    val name: String,
    val direction: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    fun toDomain() = BusStop(id, name, publicNumber, direction, BusRegion.valueOf(provider), latitude, longitude)
}

@Serializable
data class RouteDto(
    val provider: String,
    val id: String,
    val number: String,
    val direction: String? = null,
    val stopOrder: Int,
) {
    fun toDomain() = BusRoute(id, number, BusRegion.valueOf(provider), direction, stopOrder)
}

@Serializable
data class ArrivalDto(
    val vehicleId: String? = null,
    val etaSeconds: Int? = null,
    val remainingStops: Int? = null,
    val message: String? = null,
) {
    fun toDomain() = BusArrival(vehicleId, etaSeconds, remainingStops, message)
}

@Serializable
data class ArrivalSnapshotDto(
    val provider: String,
    val first: ArrivalDto? = null,
    val second: ArrivalDto? = null,
    val observedAt: String? = null,
    val fetchedAt: String,
    val status: String,
) {
    fun toDomain() = ArrivalSnapshot(
        provider = BusRegion.valueOf(provider),
        first = first?.toDomain(),
        second = second?.toDomain(),
        observedAt = observedAt,
        fetchedAt = fetchedAt,
        status = ArrivalStatus.valueOf(status),
    )
}
