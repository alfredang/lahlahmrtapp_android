package com.tertiaryinfotech.sgmrt.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.sgmrt.BuildConfig
import com.tertiaryinfotech.sgmrt.R

const val LTA_RAIL_URL =
    "https://www.lta.gov.sg/content/ltagov/en/getting_around/public_transport/rail_network.html"

@Composable
fun rememberLinkOpener(): (String) -> Unit {
    val context = LocalContext.current
    // No browser installed (some review devices) must not crash the app.
    return { url -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
}

@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    val open = rememberLinkOpener()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PaperCard(spacing = 6.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painterResource(R.drawable.logo), contentDescription = null, Modifier.size(96.dp))
                ScreenTitle("LahLah MRT", Modifier.padding(top = 8.dp))
                Text("Singapore MRT journey planner", color = Ember.Muted)
                Text(
                    "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    color = Ember.Muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        PaperCard {
            Text(
                "Plan the fastest MRT route between any two stations, watch your train move along it, and get an " +
                    "alarm when you reach your stop. Your location is only used on this device.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Independent app. Not affiliated with, endorsed by, or operated by LTA, SMRT or SBS Transit.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        PaperCard(spacing = 4.dp) {
            Text("Data sources", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Data: LTA DataMall. Live train service alerts and platform crowd levels come from the Land Transport " +
                    "Authority's open data service. Network as of 26 December 2026. Travel times are estimates " +
                    "calculated in the app.",
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = { open("https://datamall.lta.gov.sg") }) { Text("LTA DataMall") }
            TextButton(onClick = { open(LTA_RAIL_URL) }) { Text("LTA rail network and system map") }
            TextButton(onClick = { open("https://data.gov.sg/datasets/d_b39d3a0871985372d7e1637193335da5/view") }) {
                Text("Station locations on data.gov.sg")
            }
        }

        PaperCard(spacing = 4.dp) {
            Text("Tertiary Infotech Academy Pte. Ltd.", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { open("https://www.tertiaryinfotech.com") }) { Text("tertiaryinfotech.com") }
            TextButton(onClick = { open("https://www.tertiaryinfotech.com/privacy") }) { Text("Privacy policy") }
            TextButton(onClick = { open("https://www.tertiaryinfotech.com/terms") }) { Text("Terms of use") }
            TextButton(onClick = { open("https://github.com/alfredang/lahlahmrtapp_android/issues") }) { Text("Report an issue") }
        }
    }
}
