package com.tertiaryinfotech.sgmrt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.sgmrt.data.MRTNetwork
import com.tertiaryinfotech.sgmrt.model.MRTLine
import com.tertiaryinfotech.sgmrt.model.Station

/** Every line with its stations in order and the lines you can change to. */
@Composable
fun LinesScreen(network: MRTNetwork, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenTitle("MRT lines")
            Text("Tap a line to see its stations in order.", color = Ember.Muted, style = MaterialTheme.typography.bodyMedium)
        }
        items(network.lineStations.entries.toList(), key = { it.key.code }) { (line, stations) ->
            LineCard(line, stations)
        }
    }
}

@Composable
private fun LineCard(line: MRTLine, stations: List<Station>) {
    var expanded by rememberSaveable(line.code) { mutableStateOf(false) }
    PaperCard(Modifier.clip(RoundedCornerShape(18.dp)).clickable { expanded = !expanded }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LineBadge(line)
            Column(Modifier.weight(1f)) {
                Text(line.displayName, fontWeight = FontWeight.SemiBold)
                Text("${stations.size} stations", color = Ember.Muted, style = MaterialTheme.typography.bodySmall)
            }
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = Ember.Muted,
            )
        }
        if (expanded) {
            stations.forEach { station ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(10.dp).background(line.tint, CircleShape))
                    Text(station.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    LineBadges(station.sortedLines - line)
                }
            }
        }
    }
}

@Composable
fun LineBadge(line: MRTLine) {
    Text(
        line.code,
        Modifier.background(line.tint, RoundedCornerShape(7.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
        color = Color.White,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelMedium,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LineBadges(lines: List<MRTLine>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEach { LineBadge(it) }
    }
}
