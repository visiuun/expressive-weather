package dev.vis.weather.wear

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.vis.weather.wear.ui.WeatherApp

class MainActivity : ComponentActivity() {
    private val vm: WeatherViewModel by viewModels()

    private val askLocation = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            WeatherApp(
                state = state,
                onRefresh = { vm.refresh(force = true) },
                onAllowLocation = {
                    askLocation.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                },
                onImperial = vm::setImperial,
                onModel = vm::setModel,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        WatchSettings.sync(this)
        vm.refresh()
    }
}
