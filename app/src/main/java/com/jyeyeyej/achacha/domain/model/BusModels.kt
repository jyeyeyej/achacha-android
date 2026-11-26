package com.jyeyeyej.achacha.domain.model

enum class BusRegion { SEOUL, GYEONGGI }

data class BusStop(
    val id: String,
    val name: String,
    val publicNumber: String?,
    val direction: String?,
    val region: BusRegion,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

data class BusRoute(
    val id: String,
    val number: String,
    val region: BusRegion,
    val direction: String?,
    val stopOrder: Int,
)

data class BusArrival(
    val vehicleId: String?,
    val remainingSeconds: Int?,
    val remainingStops: Int?,
    val message: String? = null,
)

enum class ArrivalStatus { AVAILABLE, PARTIAL, NO_SERVICE }

data class ArrivalSnapshot(
    val provider: BusRegion,
    val first: BusArrival?,
    val second: BusArrival?,
    val observedAt: String?,
    val fetchedAt: String,
    val status: ArrivalStatus,
)

data class FavoriteBus(
    val id: String,
    val label: String,
    val stop: BusStop,
    val route: BusRoute,
)

data class RelayConfig(val baseUrl: String = "", val accessToken: String = "") {
    val isConfigured: Boolean get() = baseUrl.startsWith("https://")
}
