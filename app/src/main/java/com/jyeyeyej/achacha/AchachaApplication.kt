package com.jyeyeyej.achacha

import android.app.Application
import com.jyeyeyej.achacha.di.AppContainer

class AchachaApplication : Application() {
    val container by lazy { AppContainer(this) }
}
