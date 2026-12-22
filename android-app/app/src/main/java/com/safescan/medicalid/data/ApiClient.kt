package com.safescan.medicalid.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object ApiClient {

    suspend fun syncProfileToCloud(profile: MedicalProfile): String? = withContext(Dispatchers.IO) {
        val body = profile.toApiPayload().toString()
        repeat(2) { attempt ->
            runCatching {
                val conn = (URL("$SAFESCAN_BASE_URL/api/profiles").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8000
                    readTimeout = 8000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val respText = stream?.use { BufferedReader(InputStreamReader(it)).readText() }.orEmpty()
                conn.disconnect()
                if (code in 200..299) {
                    val id = JSONObject(respText).optString("id", "").trim()
                    if (id.isNotEmpty()) return@withContext id
                }
            }
            if (attempt == 0) Thread.sleep(500)
        }
        null
    }

    suspend fun fetchCloudProfile(id: String): MedicalProfile? = withContext(Dispatchers.IO) {
        if (id.startsWith("offline-")) return@withContext null
        runCatching {
            val conn = (URL("$SAFESCAN_BASE_URL/api/profiles/$id").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val respText = conn.inputStream.use { BufferedReader(InputStreamReader(it)).readText() }
                conn.disconnect()
                MedicalProfile.fromJson(JSONObject(respText)).copy(syncedToCloud = true)
            } else {
                conn.disconnect()
                null
            }
        }.getOrNull()
    }

    suspend fun fetchNearbyPlaces(
        lat: Double,
        lon: Double,
        category: NearbyCategory
    ): Pair<List<NearbyPlace>, Boolean> = withContext(Dispatchers.IO) {
        val result = runCatching {
            val url = "$SAFESCAN_BASE_URL/api/nearby?lat=$lat&lon=$lon&amenity=${category.apiValue}"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val text = if (code in 200..299) {
                conn.inputStream.use { BufferedReader(InputStreamReader(it)).readText() }
            } else {
                ""
            }
            conn.disconnect()
            if (code !in 200..299 || text.isBlank()) return@runCatching emptyList()

            val elements = JSONObject(text).optJSONArray("elements") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until elements.length()) {
                    val el = elements.optJSONObject(i) ?: continue
                    val center = el.optJSONObject("center")
                    val pLat = el.optDouble("lat", center?.optDouble("lat", lat) ?: lat)
                    val pLon = el.optDouble("lon", center?.optDouble("lon", lon) ?: lon)
                    val tags = el.optJSONObject("tags")
                    val name = el.optString("name", "")
                        .ifEmpty { tags?.optString("name", "").orEmpty() }
                        .ifEmpty { tags?.optString("name:en", "").orEmpty() }
                        .ifEmpty {
                            when (category) {
                                NearbyCategory.HOSPITAL -> "Emergency Hospital"
                                NearbyCategory.PHARMACY -> "Medical Store"
                                NearbyCategory.POLICE -> "Police Station"
                            }
                        }
                    val rawPhone = el.optString("phone", "")
                        .ifEmpty { tags?.optString("phone", "").orEmpty() }
                        .ifEmpty { tags?.optString("contact:phone", "").orEmpty() }
                        .ifEmpty {
                            when (category) {
                                NearbyCategory.HOSPITAL -> "108"
                                NearbyCategory.POLICE -> "100"
                                NearbyCategory.PHARMACY -> "108"
                            }
                        }
                    val dist = el.optDouble("distance", -1.0).let {
                        if (it >= 0) it else haversineMeters(lat, lon, pLat, pLon)
                    }
                    val addr = el.optString("address", "").ifEmpty { null }
                    add(
                        NearbyPlace(
                            id = el.optString("id", "$i-$name"),
                            name = name,
                            lat = pLat,
                            lon = pLon,
                            distanceMeters = dist,
                            phone = rawPhone,
                            address = addr
                        )
                    )
                }
            }.sortedBy { it.distanceMeters }
        }.getOrNull()

        if (!result.isNullOrEmpty()) {
            result to true
        } else {
            offlineEmergencyFallback(category, lat, lon) to false
        }
    }

    fun offlineEmergencyFallback(category: NearbyCategory, lat: Double = 20.5937, lon: Double = 78.9629): List<NearbyPlace> =
        when (category) {
            NearbyCategory.HOSPITAL -> listOf(
                NearbyPlace("h108", "108 Emergency Ambulance & Trauma Dispatch", lat, lon, 0.0, "108", "All-India 24/7 Free Ambulance"),
                NearbyPlace("h112", "112 National Unified Emergency Helpline", lat, lon, 0.0, "112", "24/7 Emergency Medical Dispatch"),
                NearbyPlace("h102", "102 Maternal & Infant Emergency Ambulance", lat, lon, 0.0, "102", "Government Free Ambulance")
            )
            NearbyCategory.PHARMACY -> listOf(
                NearbyPlace("p108", "24/7 Emergency Medical & Pharmacy Guidance", lat, lon, 0.0, "108", "State Emergency Medical Helpline"),
                NearbyPlace("p_apollo", "Apollo 24/7 Emergency Pharmacy Hotline", lat, lon, 0.0, "1860-500-0101", "Nationwide 24/7 Medicines"),
                NearbyPlace("p_medplus", "MedPlus 24/7 Emergency Pharmacy Care", lat, lon, 0.0, "040-67006700", "24/7 Critical Prescriptions")
            )
            NearbyCategory.POLICE -> listOf(
                NearbyPlace("pol100", "100 Police Emergency Control Room", lat, lon, 0.0, "100", "Direct 24/7 Police Dispatch"),
                NearbyPlace("pol112", "112 National Police Emergency Service", lat, lon, 0.0, "112", "All-India Emergency Response"),
                NearbyPlace("pol1033", "1033 National Highway Accident Helpline", lat, lon, 0.0, "1033", "Highway Patrol & Rescue")
            )
        }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
        return r * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    }
}
