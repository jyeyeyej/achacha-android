package com.jyeyeyej.achacha.domain.repository

import com.jyeyeyej.achacha.domain.model.FavoriteBus
import com.jyeyeyej.achacha.domain.model.RelayConfig
import kotlinx.coroutines.flow.Flow

interface FavoriteRepository {
    val favorites: Flow<List<FavoriteBus>>
    val relayConfig: Flow<RelayConfig>
    suspend fun save(favorite: FavoriteBus)
    suspend fun delete(id: String)
    suspend fun rename(id: String, label: String)
    suspend fun saveRelayConfig(config: RelayConfig)
}
