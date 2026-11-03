package com.tertiaryinfotech.sgmrt.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tertiaryinfotech.sgmrt.BuildConfig

@Composable
fun AboutScreen() {
    val context = LocalContext.current
    val open: (String) -> Unit = { url ->
        // No browser installed (some review devices) must not crash the app.
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "MRT Route Planner",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Plan journeys across Singapore's MRT network, " +
                "with estimated travel times and interchange details.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = "Independent app. Not affiliated with, endorsed by, or operated by " +
                "LTA, SMRT or SBS Transit.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Data source",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Data: LTA DataMall. Live train service alerts and platform crowd " +
                        "levels come from the Land Transport Authority's open data service. " +
                        "Route times are estimates calculated in the app.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = { open("https://datamall.lta.gov.sg") }) {
                    Text("datamall.lta.gov.sg")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Developer",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Tertiary Infotech Academy Pte. Ltd.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = { open("https://www.tertiaryinfotech.com") }) {
                    Text("tertiaryinfotech.com")
                }
                TextButton(onClick = { open("https://www.tertiaryinfotech.com/privacy") }) {
                    Text("Privacy policy")
                }
            }
        }

        Text(
            text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
