package io.github.rishabhcli.bight.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import io.github.rishabhcli.bight.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
