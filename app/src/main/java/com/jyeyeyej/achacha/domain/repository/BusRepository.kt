package com.jyeyeyej.achacha.domain.repository

import com.jyeyeyej.achacha.domain.model.ArrivalSnapshot
import com.jyeyeyej.achacha.domain.model.BusRegion
import com.jyeyeyej.achacha.domain.model.BusRoute
import com.jyeyeyej.achacha.domain.model.BusStop

/**
 * P2에서 서울/경기 데이터 소스를 연결할 공통 계약이다.
 * 구현체가 인증키를 보유하지 않고, 서버 또는 안전한 중계 계층과 통신하도록 설계한다.
 */
interface BusRepository {
    suspend fun searchStops(query: String, region: BusRegion): Result<List<BusStop>>

    suspend fun getRoutes(stop: BusStop): Result<List<BusRoute>>

    suspend fun getArrivals(stop: BusStop, route: BusRoute): Result<ArrivalSnapshot>
}
