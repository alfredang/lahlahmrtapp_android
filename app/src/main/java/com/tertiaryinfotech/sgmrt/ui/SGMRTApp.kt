package com.tertiaryinfotech.sgmrt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tertiaryinfotech.sgmrt.viewmodel.JourneyPlannerViewModel

private enum class AppTab(val label: String) {
    Route("Route"),
    Lines("Lines"),
    About("About"),
}

@Composable
fun SGMRTApp(viewModel: JourneyPlannerViewModel = viewModel()) {
    var selectedTab by remember { mutableStateOf(AppTab.Route) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == AppTab.Route,
                    onClick = { selectedTab = AppTab.Route },
                    icon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                    label = { Text(AppTab.Route.label) },
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.Lines,
                    onClick = { selectedTab = AppTab.Lines },
                    icon = { Icon(Icons.Filled.Map, contentDescription = null) },
                    label = { Text(AppTab.Lines.label) },
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.About,
                    onClick = { selectedTab = AppTab.About },
                    icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                    label = { Text(AppTab.About.label) },
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.material3.MaterialTheme.colorScheme.background)
                .padding(padding),
        ) {
            when (selectedTab) {
                AppTab.Route -> JourneyPlannerScreen(viewModel = viewModel)
                AppTab.Lines -> LinesScreen(network = viewModel.network)
                AppTab.About -> AboutScreen()
            }
        }
    }
}
