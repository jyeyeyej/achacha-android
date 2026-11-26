package com.jyeyeyej.achacha.di

import android.content.Context
import com.jyeyeyej.achacha.data.bus.RelayBusRepository
import com.jyeyeyej.achacha.data.bus.common.RelayApiClient
import com.jyeyeyej.achacha.data.local.preferences.AppPreferences
import com.jyeyeyej.achacha.domain.repository.BusRepository
import com.jyeyeyej.achacha.domain.repository.FavoriteRepository

class AppContainer(context: Context) {
    private val preferences = AppPreferences(context)
    val favorites: FavoriteRepository = preferences
    val busRepository: BusRepository = RelayBusRepository(
        RelayApiClient(configProvider = preferences::currentRelayConfig),
    )
}
