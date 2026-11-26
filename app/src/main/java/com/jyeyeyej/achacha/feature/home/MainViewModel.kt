package com.jyeyeyej.achacha.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jyeyeyej.achacha.domain.model.ArrivalSnapshot
import com.jyeyeyej.achacha.domain.model.BusRegion
import com.jyeyeyej.achacha.domain.model.BusRoute
import com.jyeyeyej.achacha.domain.model.BusStop
import com.jyeyeyej.achacha.domain.model.FavoriteBus
import com.jyeyeyej.achacha.domain.model.RelayConfig
import com.jyeyeyej.achacha.domain.repository.BusRepository
import com.jyeyeyej.achacha.domain.repository.FavoriteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppScreen { HOME, CONFIG, SEARCH, ROUTES, NAME, ARRIVAL }

data class MainUiState(
    val screen: AppScreen = AppScreen.HOME,
    val favorites: List<FavoriteBus> = emptyList(),
    val config: RelayConfig = RelayConfig(),
    val region: BusRegion = BusRegion.SEOUL,
    val query: String = "",
    val stops: List<BusStop> = emptyList(),
    val selectedStop: BusStop? = null,
    val routes: List<BusRoute> = emptyList(),
    val selectedRoute: BusRoute? = null,
    val selectedFavorite: FavoriteBus? = null,
    val arrival: ArrivalSnapshot? = null,
    val loading: Boolean = false,
    val searched: Boolean = false,
    val error: String? = null,
)

class MainViewModel(
    private val busRepository: BusRepository,
    private val favoriteRepository: FavoriteRepository,
) : ViewModel() {
    private val local = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = combine(local, favoriteRepository.favorites, favoriteRepository.relayConfig) { state, favorites, config ->
        state.copy(favorites = favorites, config = config)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState())

    fun openRegistration() = local.update { it.copy(screen = if (it.config.isConfigured) AppScreen.SEARCH else AppScreen.CONFIG, error = null) }
    fun openConfig() = local.update { it.copy(screen = AppScreen.CONFIG, error = null) }
    fun home() = local.update { MainUiState(screen = AppScreen.HOME) }
    fun backToSearch() = local.update { it.copy(screen = AppScreen.SEARCH, routes = emptyList(), selectedStop = null, error = null) }
    fun setRegion(region: BusRegion) = local.update { it.copy(region = region, stops = emptyList(), searched = false, error = null) }
    fun setQuery(query: String) = local.update { it.copy(query = query) }

    fun saveConfig(baseUrl: String, token: String) = viewModelScope.launch {
        val normalized = baseUrl.trim().trimEnd('/')
        if (!normalized.startsWith("https://")) {
            local.update { it.copy(error = "중계 서버는 https:// 주소만 사용할 수 있어요.") }
            return@launch
        }
        favoriteRepository.saveRelayConfig(RelayConfig(normalized, token))
        local.update { it.copy(screen = AppScreen.SEARCH, error = null) }
    }

    fun search() = viewModelScope.launch {
        val state = local.value
        if (state.query.trim().length < 2) {
            local.update { it.copy(error = "정류장 이름이나 번호를 두 글자 이상 입력해 주세요.") }
            return@launch
        }
        local.update { it.copy(loading = true, error = null, searched = true, stops = emptyList()) }
        busRepository.searchStops(state.query.trim(), state.region)
            .onSuccess { stops -> local.update { it.copy(loading = false, stops = stops) } }
            .onFailure { error -> local.update { it.copy(loading = false, error = error.safeMessage()) } }
    }

    fun selectStop(stop: BusStop) = viewModelScope.launch {
        local.update { it.copy(loading = true, error = null, selectedStop = stop, routes = emptyList(), screen = AppScreen.ROUTES) }
        busRepository.getRoutes(stop)
            .onSuccess { routes -> local.update { it.copy(loading = false, routes = routes) } }
            .onFailure { error -> local.update { it.copy(loading = false, error = error.safeMessage()) } }
    }

    fun selectRoute(route: BusRoute) = local.update { it.copy(selectedRoute = route, screen = AppScreen.NAME, error = null) }

    fun saveFavorite(label: String) = viewModelScope.launch {
        val state = local.value
        val stop = state.selectedStop ?: return@launch
        val route = state.selectedRoute ?: return@launch
        if (label.isBlank()) {
            local.update { it.copy(error = "즐겨찾기 이름을 입력해 주세요.") }
            return@launch
        }
        val favorite = FavoriteBus(UUID.randomUUID().toString(), label.trim(), stop, route)
        favoriteRepository.save(favorite)
        local.update { MainUiState(screen = AppScreen.ARRIVAL, selectedFavorite = favorite, loading = true) }
        refresh(favorite)
    }

    fun openFavorite(favorite: FavoriteBus) {
        local.update { MainUiState(screen = AppScreen.ARRIVAL, selectedFavorite = favorite, loading = true) }
        refresh(favorite)
    }

    fun refresh(favorite: FavoriteBus? = local.value.selectedFavorite) = viewModelScope.launch {
        favorite ?: return@launch
        local.update { it.copy(loading = true, error = null) }
        busRepository.getArrivals(favorite.stop, favorite.route)
            .onSuccess { snapshot -> local.update { it.copy(loading = false, arrival = snapshot) } }
            .onFailure { error -> local.update { it.copy(loading = false, arrival = null, error = error.safeMessage()) } }
    }

    fun rename(favorite: FavoriteBus, label: String) = viewModelScope.launch {
        if (label.isNotBlank()) favoriteRepository.rename(favorite.id, label)
    }

    fun delete(favorite: FavoriteBus) = viewModelScope.launch { favoriteRepository.delete(favorite.id) }

    private fun Throwable.safeMessage() = message?.takeIf { it.isNotBlank() } ?: "버스 정보를 불러오지 못했습니다."
}
