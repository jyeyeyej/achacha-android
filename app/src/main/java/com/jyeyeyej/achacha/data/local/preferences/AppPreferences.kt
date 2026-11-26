package com.jyeyeyej.achacha.data.local.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jyeyeyej.achacha.domain.model.BusRegion
import com.jyeyeyej.achacha.domain.model.BusRoute
import com.jyeyeyej.achacha.domain.model.BusStop
import com.jyeyeyej.achacha.domain.model.FavoriteBus
import com.jyeyeyej.achacha.domain.model.RelayConfig
import com.jyeyeyej.achacha.domain.repository.FavoriteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.achachaDataStore by preferencesDataStore("achacha")

@Serializable
private data class FavoriteRecord(
    val id: String,
    val label: String,
    val region: String,
    val stopId: String,
    val stopName: String,
    val publicNumber: String? = null,
    val stopDirection: String? = null,
    val routeId: String,
    val routeNumber: String,
    val routeDirection: String? = null,
    val stopOrder: Int,
) {
    fun toDomain() = FavoriteBus(
        id = id,
        label = label,
        stop = BusStop(stopId, stopName, publicNumber, stopDirection, BusRegion.valueOf(region)),
        route = BusRoute(routeId, routeNumber, BusRegion.valueOf(region), routeDirection, stopOrder),
    )

    companion object {
        fun from(value: FavoriteBus) = FavoriteRecord(
            value.id, value.label, value.stop.region.name, value.stop.id, value.stop.name,
            value.stop.publicNumber, value.stop.direction, value.route.id, value.route.number,
            value.route.direction, value.route.stopOrder,
        )
    }
}

class AppPreferences(context: Context) : FavoriteRepository {
    private val store = context.achachaDataStore
    private val json = Json { ignoreUnknownKeys = true }
    private val favoriteSerializer = ListSerializer(FavoriteRecord.serializer())

    override val favorites: Flow<List<FavoriteBus>> = store.data.map { prefs ->
        runCatching { json.decodeFromString(favoriteSerializer, prefs[FAVORITES].orEmpty()) }
            .getOrDefault(emptyList())
            .map(FavoriteRecord::toDomain)
    }

    override val relayConfig: Flow<RelayConfig> = store.data.map { prefs ->
        RelayConfig(prefs[RELAY_URL].orEmpty(), prefs[RELAY_TOKEN].orEmpty())
    }

    suspend fun currentRelayConfig(): RelayConfig = relayConfig.first()

    override suspend fun save(favorite: FavoriteBus) = updateFavorites { list ->
        list.filterNot { it.id == favorite.id } + favorite
    }

    override suspend fun delete(id: String) = updateFavorites { list -> list.filterNot { it.id == id } }

    override suspend fun rename(id: String, label: String) = updateFavorites { list ->
        list.map { if (it.id == id) it.copy(label = label.trim()) else it }
    }

    override suspend fun saveRelayConfig(config: RelayConfig) {
        store.edit { prefs ->
            prefs[RELAY_URL] = config.baseUrl.trim().trimEnd('/')
            prefs[RELAY_TOKEN] = config.accessToken.trim()
        }
    }

    private suspend fun updateFavorites(transform: (List<FavoriteBus>) -> List<FavoriteBus>) {
        store.edit { prefs ->
            val current = runCatching { json.decodeFromString(favoriteSerializer, prefs[FAVORITES].orEmpty()) }
                .getOrDefault(emptyList()).map(FavoriteRecord::toDomain)
            prefs[FAVORITES] = json.encodeToString(favoriteSerializer, transform(current).map(FavoriteRecord::from))
        }
    }

    private companion object {
        val FAVORITES = stringPreferencesKey("favorites_json")
        val RELAY_URL = stringPreferencesKey("relay_url")
        val RELAY_TOKEN = stringPreferencesKey("relay_token")
    }
}
