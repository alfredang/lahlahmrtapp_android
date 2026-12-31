package com.tertiaryinfotech.sgmrt.data

import android.content.Context
import android.content.pm.PackageManager
import com.tertiaryinfotech.sgmrt.model.AlertMessage
import com.tertiaryinfotech.sgmrt.model.CrowdDensity
import com.tertiaryinfotech.sgmrt.model.MRTLine
import com.tertiaryinfotech.sgmrt.model.TrainServiceAlert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class LTADataMallClient(context: Context) {
    private val appContext = context.applicationContext
    private val baseUrl = "https://datamall2.mytransport.sg/ltaodataservice"

    private val accountKey: String by lazy {
        val appInfo = appContext.packageManager.getApplicationInfo(
            appContext.packageName,
            PackageManager.GET_META_DATA,
        )
        appInfo.metaData?.getString("com.tertiaryinfotech.sgmrt.LTA_ACCOUNT_KEY").orEmpty()
    }

    val hasKey: Boolean get() = accountKey.isNotBlank()

    suspend fun fetchTrainServiceAlerts(): List<TrainServiceAlert> = withContext(Dispatchers.IO) {
        val root = JSONObject(get("$baseUrl/TrainServiceAlerts"))
        val value = root.optJSONObject("value") ?: JSONObject()
        val affectedSegments = value.optJSONArray("AffectedSegments")
        if (affectedSegments != null && affectedSegments.length() > 0) {
            buildList {
                for (index in 0 until affectedSegments.length()) {
                    add(affectedSegments.getJSONObject(index).toTrainServiceAlert())
                }
            }
        } else {
            val messages = value.optJSONArray("Message")
            buildList {
                if (messages != null) {
                    for (index in 0 until messages.length()) {
                        add(
                            TrainServiceAlert(
                                status = value.optIntOrNull("Status"),
                                line = null,
                                direction = null,
                                stations = null,
                                message = messages.getJSONObject(index).toAlertMessage(),
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun fetchCrowdDensity(line: MRTLine): List<CrowdDensity> = withContext(Dispatchers.IO) {
        val query = URLEncoder.encode(line.code, "UTF-8")
        val root = JSONObject(get("$baseUrl/PCDRealTime?TrainLine=$query"))
        val values = root.optJSONArray("value") ?: return@withContext emptyList()
        buildList {
            for (index in 0 until values.length()) {
                val item = values.getJSONObject(index)
                add(
                    CrowdDensity(
                        station = item.optString("Station"),
                        startTime = item.optNullableString("StartTime"),
                        endTime = item.optNullableString("EndTime"),
                        crowdLevel = item.optString("CrowdLevel"),
                    )
                )
            }
        }
    }

    private fun get(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("AccountKey", accountKey)
            setRequestProperty("accept", "application/json")
        }
        return try {
            val status = connection.responseCode
            if (status !in 200..299) error("LTA request failed with HTTP $status")
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

private fun JSONObject.toTrainServiceAlert(): TrainServiceAlert =
    TrainServiceAlert(
        status = optIntOrNull("Status"),
        line = optNullableString("Line"),
        direction = optNullableString("Direction"),
        stations = optNullableString("Stations"),
        message = optJSONObject("Message")?.toAlertMessage(),
    )

private fun JSONObject.toAlertMessage(): AlertMessage =
    AlertMessage(
        content = optNullableString("Content"),
        createdDate = optNullableString("CreatedDate"),
    )

private fun JSONObject.optNullableString(name: String): String? =
    if (isNull(name)) null else optString(name).ifBlank { null }

private fun JSONObject.optIntOrNull(name: String): Int? =
    if (isNull(name) || !has(name)) null else optInt(name)
