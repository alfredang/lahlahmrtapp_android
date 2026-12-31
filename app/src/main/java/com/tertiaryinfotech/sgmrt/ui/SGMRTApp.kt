package com.tertiaryinfotech.sgmrt.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.sgmrt.viewmodel.JourneyPlannerViewModel

private enum class AppTab(val label: String, val icon: ImageVector) {
    Route("Route", Icons.Filled.Route),
    Lines("Lines", Icons.Filled.Train),
    Map("Map", Icons.Filled.Map),
    About("About", Icons.Filled.Info),
}

@Composable
fun SGMRTApp(viewModel: JourneyPlannerViewModel) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.Route) }

    Scaffold(
        containerColor = Ember.Background,
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            when (selectedTab) {
                AppTab.Route -> JourneyPlannerScreen(viewModel, Modifier.widthIn(max = 700.dp))
                AppTab.Lines -> LinesScreen(viewModel.network, Modifier.widthIn(max = 700.dp))
                AppTab.Map -> NetworkMapScreen(viewModel.network)
                AppTab.About -> AboutScreen(Modifier.widthIn(max = 700.dp))
            }
        }
    }
}
