package com.tertiaryinfotech.sgmrt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.sgmrt.model.CrowdDensity
import com.tertiaryinfotech.sgmrt.model.MRTLine
import com.tertiaryinfotech.sgmrt.model.RouteResult
import com.tertiaryinfotech.sgmrt.model.Station
import com.tertiaryinfotech.sgmrt.model.TrainServiceAlert
import com.tertiaryinfotech.sgmrt.viewmodel.JourneyPlannerViewModel

@Composable
fun JourneyPlannerScreen(viewModel: JourneyPlannerViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "MRT Route Planner",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StationSelectButton("Start", state.start, true) { pickingStart = true }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    OutlinedButton(onClick = viewModel::swapStations) {
                        Icon(Icons.Filled.ImportExport, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Swap")
                    }
                }
                StationSelectButton("End", state.end, false) { pickingEnd = true }
            }
        }

        Button(
            onClick = { viewModel.calculateRoute() },
            enabled = state.start != null && state.end != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Find shortest route")
        }

        state.route?.let { route ->
            RouteSummaryCard(route)
            LiveServiceCard(
                route = route,
                alerts = state.alerts,
                crowdDensity = viewModel.crowdForRoute(),
                isLoading = state.isLoadingLiveData,
                errorMessage = state.errorMessage,
            )
        }
    }

    if (pickingStart) {
        StationPickerDialog(
            title = "Start Station",
            stations = viewModel.network.stations,
            selection = state.start,
            onDismiss = { pickingStart = false },
            onSelect = {
                viewModel.setStart(it)
                pickingStart = false
            },
        )
    }

    if (pickingEnd) {
        StationPickerDialog(
            title = "End Station",
            stations = viewModel.network.stations,
            selection = state.end,
            onDismiss = { pickingEnd = false },
            onSelect = {
                viewModel.setEnd(it)
                pickingEnd = false
            },
        )
    }
}

@Composable
private fun StationSelectButton(
    title: String,
    station: Station?,
    isStart: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isStart) Icons.Filled.MyLocation else Icons.Filled.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            Text(
                text = station?.name ?: "Select station",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StationPickerDialog(
    title: String,
    stations: List<Station>,
    selection: Station?,
    onDismiss: () -> Unit,
    onSelect: (Station) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, stations) {
        if (query.isBlank()) stations else stations.filter { it.name.contains(query, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(modifier = Modifier.height(520.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Search station") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn {
                    items(filtered, key = { it.id }) { station ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(station) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(station.name, style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.height(6.dp))
                                LineBadges(station.sortedLines)
                            }
                            if (station == selection) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun RouteSummaryCard(route: RouteResult) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${route.estimatedMinutes} min",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${route.stations.size} stations • ${route.transferCount} transfers",
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Icon(
                    Icons.Filled.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }

            route.steps.forEach { step ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(108.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(step.line.tint),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(step.line.code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                step.line.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text("${step.minutes} min", fontWeight = FontWeight.SemiBold)
                        }
                        Text("${step.stations.firstOrNull()?.name.orEmpty()} to ${step.stations.lastOrNull()?.name.orEmpty()}")
                        Text(
                            text = step.stations.joinToString("  •  ") { it.name },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveServiceCard(
    route: RouteResult,
    alerts: List<TrainServiceAlert>,
    crowdDensity: List<CrowdDensity>,
    isLoading: Boolean,
    errorMessage: String?,
) {
    val routeLines = route.steps.map { it.line.code }.toSet()
    val relevantAlerts = alerts.filter { it.line == null || routeLines.contains(it.line) }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Radio, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Live service info", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            }

            when {
                errorMessage != null -> StatusRow(Icons.Filled.Warning, errorMessage, Color(0xFFB36B00))
                relevantAlerts.isEmpty() -> StatusRow(Icons.Filled.CheckCircle, "No route-line disruptions reported.", Color(0xFF18864B))
                else -> relevantAlerts.forEach { alert ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${alert.line ?: "Train"} alert", fontWeight = FontWeight.SemiBold)
                        Text(
                            alert.message?.content ?: alert.direction ?: "Service advisory available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }

            if (crowdDensity.isNotEmpty()) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Crowd density on route", fontWeight = FontWeight.SemiBold)
                        crowdDensity.take(8).forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.station, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                Text(
                                    item.displayLevel,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = tint)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LineBadges(lines: List<MRTLine>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEach { line ->
            FilterChip(
                selected = false,
                onClick = {},
                label = {
                    Text(
                        line.code,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                    containerColor = line.tint,
                ),
                border = null,
            )
        }
    }
}
