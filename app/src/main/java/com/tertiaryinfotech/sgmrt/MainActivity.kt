package com.tertiaryinfotech.sgmrt

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.tertiaryinfotech.sgmrt.ui.SGMRTApp
import com.tertiaryinfotech.sgmrt.ui.SGMRTTheme
import com.tertiaryinfotech.sgmrt.viewmodel.JourneyPlannerViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: JourneyPlannerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Dark icons on the system bars, also when the phone is in dark mode.
        val light = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(light, light)
        super.onCreate(savedInstanceState)
        setContent {
            SGMRTTheme {
                SGMRTApp(viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.startLocation()
    }

    override fun onStop() {
        viewModel.stopLocation()
        super.onStop()
    }
}
