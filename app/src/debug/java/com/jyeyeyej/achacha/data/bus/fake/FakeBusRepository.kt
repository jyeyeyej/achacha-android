package com.jyeyeyej.achacha.data.bus.fake

import com.jyeyeyej.achacha.domain.model.ArrivalSnapshot
import com.jyeyeyej.achacha.domain.model.ArrivalStatus
import com.jyeyeyej.achacha.domain.model.BusRegion
import com.jyeyeyej.achacha.domain.model.BusRoute
import com.jyeyeyej.achacha.domain.model.BusStop
import com.jyeyeyej.achacha.domain.repository.BusRepository

/** 개발·Preview용 구현. 실제 네트워크 요청이나 인증정보를 포함하지 않는다. */
class FakeBusRepository : BusRepository {
    override suspend fun searchStops(query: String, region: BusRegion) = Result.success(emptyList<BusStop>())

    override suspend fun getRoutes(stop: BusStop) = Result.success(emptyList<BusRoute>())

    override suspend fun getArrivals(stop: BusStop, route: BusRoute) = Result.success(
        ArrivalSnapshot(
            provider = stop.region,
            first = null,
            second = null,
            observedAt = null,
            fetchedAt = "",
            status = ArrivalStatus.NO_SERVICE,
        ),
    )
}
