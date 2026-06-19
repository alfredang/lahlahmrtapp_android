package com.tertiaryinfotech.sgmrt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.tertiaryinfotech.sgmrt.ui.SGMRTApp
import com.tertiaryinfotech.sgmrt.ui.SGMRTTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SGMRTTheme {
                SGMRTApp()
            }
        }
    }
}
