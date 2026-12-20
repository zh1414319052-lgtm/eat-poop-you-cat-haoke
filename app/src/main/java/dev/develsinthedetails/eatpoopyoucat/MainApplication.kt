package dev.develsinthedetails.eatpoopyoucat

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import dagger.hilt.android.HiltAndroidApp
import dev.develsinthedetails.eatpoopyoucat.utilities.AppLocaleManager
import dev.develsinthedetails.eatpoopyoucat.utilities.PartyExtrasStore

@HiltAndroidApp
class MainApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        AppLocaleManager.applyToResources(this)
        SharedPref.init(applicationContext)
        PartyExtrasStore.init(applicationContext)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLocaleManager.applyToResources(this)
    }
}
