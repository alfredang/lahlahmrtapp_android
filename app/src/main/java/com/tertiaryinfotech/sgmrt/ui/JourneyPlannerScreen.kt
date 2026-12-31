package com.tertiaryinfotech.sgmrt.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TripOrigin
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.sgmrt.data.LOCATION_PERMISSIONS
import com.tertiaryinfotech.sgmrt.data.canUseLocation
import com.tertiaryinfotech.sgmrt.model.CrowdDensity
import com.tertiaryinfotech.sgmrt.model.RouteResult
import com.tertiaryinfotech.sgmrt.model.Station
import com.tertiaryinfotech.sgmrt.model.TrainServiceAlert
import com.tertiaryinfotech.sgmrt.ride.Headline
import com.tertiaryinfotech.sgmrt.ride.JourneyTracker
import com.tertiaryinfotech.sgmrt.ride.Ride
import com.tertiaryinfotech.sgmrt.ride.headline
import com.tertiaryinfotech.sgmrt.viewmodel.JourneyPlannerUiState
import com.tertiaryinfotech.sgmrt.viewmodel.JourneyPlannerViewModel
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun JourneyPlannerScreen(viewModel: JourneyPlannerViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val journey by Ride.journey.collectAsState()
    val route = journey?.route ?: state.route

    val askForLocation = rememberLauncherForActivityResult(RequestMultiplePermissions()) { viewModel.startLocation() }
    LaunchedEffect(Unit) { if (viewModel.shouldAskForLocation()) askForLocation.launch(LOCATION_PERMISSIONS) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenTitle("LahLah MRT")
        if (journey == null) StationsCard(viewModel, state)

        if (route != null && route.stations.size > 1) {
            JourneyCard(viewModel, route, journey)
            RouteSummaryCard(route)
            if (viewModel.hasLiveData) {
                LiveServiceCard(
                    route = route,
                    alerts = state.alerts,
                    crowdDensity = state.crowdDensity,
                    isLoading = state.isLoadingLiveData,
                    errorMessage = state.errorMessage,
                )
            }
        } else {
            PaperCard { Text("Pick two different stations to see the route.", color = Ember.Muted) }
        }
    }
}

@Composable
private fun StationsCard(viewModel: JourneyPlannerViewModel, state: JourneyPlannerUiState) {
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    PaperCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val nearest = state.nearest
                    StationButton(
                        caption = if (state.startIsNearest && nearest != null) {
                            "Start · nearest station, ${distance(nearest.metres)} away"
                        } else {
                            "Start"
                        },
                        station = state.start,
                        icon = Icons.Filled.TripOrigin,
                        modifier = Modifier.weight(1f),
                    ) { pickingStart = true }
                    if (!state.startIsNearest) NearestButton(viewModel)
                }
                HorizontalDivider(Modifier.padding(start = 38.dp), color = Ember.Hairline)
                StationButton("End", state.end, Icons.Filled.LocationOn) { pickingEnd = true }
            }
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = viewModel::swapStations,
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Ember.Selected, contentColor = Ember.Accent),
            ) { Icon(Icons.Filled.SwapVert, contentDescription = "Swap start and end") }
        }
    }

    if (pickingStart) {
        StationPickerDialog(
            title = "Start Station",
            stations = viewModel.network.stations,
            selection = state.start,
            onDismiss = { pickingStart = false },
            onSelect = {
                viewModel.chooseStart(it)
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
                viewModel.chooseEnd(it)
                pickingEnd = false
            },
        )
    }
}

private fun distance(metres: Double): String =
    if (metres < 1000) "${metres.toInt()} m" else String.format(Locale.US, "%.1f km", metres / 1000)

/** Fills in the nearest station again. Asks for location, or opens the settings when Android no longer asks. */
@Composable
private fun NearestButton(viewModel: JourneyPlannerViewModel) {
    val context = LocalContext.current
    var askedAt by remember { mutableLongStateOf(0L) }
    val ask = rememberLauncherForActivityResult(RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) {
            viewModel.useNearestStart()
        } else if (Ride.now() - askedAt < 400) {
            // Too fast for a person: Android refused without showing the question.
            val settings = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            runCatching { context.startActivity(settings) }
        }
    }
    IconButton(
        onClick = {
            if (context.canUseLocation()) {
                viewModel.useNearestStart()
            } else {
                askedAt = Ride.now()
                ask.launch(LOCATION_PERMISSIONS)
            }
        },
    ) {
        Icon(Icons.Filled.MyLocation, contentDescription = "Use nearest station", tint = Ember.Accent)
    }
}

@Composable
private fun StationButton(
    caption: String,
    station: Station?,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Ember.Accent, modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f)) {
            Text(caption, style = MaterialTheme.typography.labelMedium, color = Ember.Muted)
            Text(station?.name ?: "Select station", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** The animated map with the ride's headline and its one action: start, end or stop the alarm. */
@Composable
private fun JourneyCard(viewModel: JourneyPlannerViewModel, route: RouteResult, journey: JourneyTracker?) {
    val destination = route.stations.last().name
    val runsInBackground by Ride.runsInBackground.collectAsState()
    // The ride starts whatever the answer is; the card then says what the alarm can do.
    val start = rememberLauncherForActivityResult(RequestMultiplePermissions()) { viewModel.startJourney() }

    PaperCard {
        val text = if (journey == null) summary(route) else rideHeadline(journey)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(text.detail, color = Ember.Muted, style = MaterialTheme.typography.bodyMedium)
        }
        RouteMap(
            viewModel.network, route, journey,
            Modifier
                .fillMaxWidth()
                .height(270.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Ember.Background.copy(alpha = 0.6f)),
        )
        when {
            journey == null -> {
                EmberButton(onClick = { start.launch(ridePermissions()) }) { ButtonLabel(Icons.Filled.NotificationsActive, "Start journey") }
                Caption("Tap as you board. An alarm wakes you when the train reaches $destination. Your location is used during the ride, also with the phone locked.")
            }
            journey.arrival != null ->
                EmberButton(onClick = viewModel::endJourney) { ButtonLabel(Icons.Filled.NotificationsOff, "Stop alarm") }
            else -> {
                OutlinedButton(onClick = viewModel::endJourney, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    ButtonLabel(Icons.Filled.Close, "End journey")
                }
                Caption(
                    if (runsInBackground) {
                        "The alarm sounds as you reach $destination, even with the phone locked. In tunnels without GPS it goes by the running time."
                    } else {
                        "Location is off for LahLah MRT, so the alarm goes by the running time and only sounds while this screen is open."
                    }
                )
            }
        }
    }
}

private fun ridePermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= 33) LOCATION_PERMISSIONS + Manifest.permission.POST_NOTIFICATIONS else LOCATION_PERMISSIONS

private fun summary(route: RouteResult): Headline {
    val stops = route.stations.size - 1
    val changes = when (route.transferCount) {
        0 -> "no change of train"
        1 -> "1 change of train"
        else -> "${route.transferCount} changes of train"
    }
    return Headline("${route.estimatedMinutes} min", "$stops ${if (stops == 1) "stop" else "stops"} · $changes")
}

@Composable
private fun rideHeadline(journey: JourneyTracker): Headline {
    var now by remember { mutableLongStateOf(Ride.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            now = Ride.now()
        }
    }
    return headline(journey, now)
}

@Composable
private fun ButtonLabel(icon: ImageVector, text: String) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
    Spacer(Modifier.width(8.dp))
    Text(text, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun Caption(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = Ember.Muted)

/** The legs of the route: which line to take, where to change and the stops on the way. */
@Composable
private fun RouteSummaryCard(route: RouteResult) {
    PaperCard(spacing = 16.dp) {
        route.steps.forEach { step ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.width(6.dp).fillMaxHeight().background(step.line.tint, RoundedCornerShape(3.dp)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row {
                        Text(step.line.displayName, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("${step.minutes} min", fontWeight = FontWeight.SemiBold)
                    }
                    Text("${step.stations.first().name} to ${step.stations.last().name}")
                    Caption(step.stations.joinToString("  ·  ") { it.name })
                }
            }
        }
    }
}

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
        if (query.isBlank()) stations else stations.filter { it.name.contains(query.trim(), ignoreCase = true) }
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
                                Text(station.name, color = Ember.Ink, style = MaterialTheme.typography.bodyLarge)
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
private fun LiveServiceCard(
    route: RouteResult,
    alerts: List<TrainServiceAlert>,
    crowdDensity: List<CrowdDensity>,
    isLoading: Boolean,
    errorMessage: String?,
) {
    val routeLines = route.steps.map { it.line.code }.toSet()
    val relevantAlerts = alerts.filter { it.line == null || routeLines.contains(it.line) }

    PaperCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Radio, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Live service info", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        }

        when {
            errorMessage != null -> StatusRow(Icons.Filled.Warning, errorMessage, Ember.Accent)
            relevantAlerts.isEmpty() -> StatusRow(Icons.Filled.CheckCircle, "No route-line disruptions reported.", Ember.Good)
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

@Composable
private fun StatusRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = tint)
    }
}
