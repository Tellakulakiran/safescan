package com.safescan.medicalid.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.safescan.medicalid.data.ApiClient
import com.safescan.medicalid.data.NearbyCategory
import com.safescan.medicalid.data.NearbyPlace
import com.safescan.medicalid.ui.components.dialPhoneNumber
import com.safescan.medicalid.ui.components.openDirectionsInMaps
import com.safescan.medicalid.ui.theme.SafeScanColors
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@Composable
fun NearbyCareScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    var activeCategory by remember { mutableStateOf(NearbyCategory.HOSPITAL) }
    var coords by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var places by remember { mutableStateOf<List<NearbyPlace>>(emptyList()) }
    var isLiveGpsResults by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }

    suspend fun refreshCategory(cat: NearbyCategory, currentCoords: Pair<Double, Double>?) {
        loading = true
        statusNote = null
        val targetCoords = currentCoords ?: getCurrentLocation(context)?.also { coords = it }
        if (targetCoords == null) {
            places = ApiClient.offlineEmergencyFallback(cat)
            isLiveGpsResults = false
            statusNote = "Showing 24/7 emergency dispatch centers. Allow GPS to see nearby street distances."
        } else {
            val (fetched, live) = ApiClient.fetchNearbyPlaces(targetCoords.first, targetCoords.second, cat)
            places = fetched
            isLiveGpsResults = live
            if (!live) {
                statusNote = "Offline mode — showing 24/7 National Emergency Helplines."
            }
        }
        loading = false
    }

    val locLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        scope.launch { refreshCategory(activeCategory, null) }
    }

    LaunchedEffect(activeCategory) {
        if (!hasLocationPermission) {
            places = ApiClient.offlineEmergencyFallback(activeCategory)
            isLiveGpsResults = false
        } else {
            refreshCategory(activeCategory, coords)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Nearby Emergency Care", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text(
                    if (isLiveGpsResults) "Live GPS hospital & rescue lookup" else "Instant 24/7 dispatch + GPS care",
                    color = SafeScanColors.TextMuted,
                    fontSize = 12.sp
                )
            }
            IconButton(
                onClick = { scope.launch { refreshCategory(activeCategory, null) } },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SafeScanColors.BgCard)
            ) {
                Icon(Icons.Rounded.Refresh, "Refresh Location", tint = SafeScanColors.Cyan)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { dialPhoneNumber(context, "108") },
                colors = ButtonDefaults.buttonColors(containerColor = SafeScanColors.RedDark),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Call 108 Ambulance", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
            Button(
                onClick = { dialPhoneNumber(context, "112") },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Call 112 SOS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (!hasLocationPermission) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SafeScanColors.Cyan.copy(alpha = 0.12f))
                    .border(1.dp, SafeScanColors.Cyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Enable GPS to search nearby hospitals & medical stores.",
                    color = SafeScanColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        locLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SafeScanColors.Cyan),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Locate", color = SafeScanColors.BgDeep, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NearbyCategory.entries.forEach { cat ->
                val selected = activeCategory == cat
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) SafeScanColors.Cyan.copy(alpha = 0.18f) else SafeScanColors.BgCard)
                        .border(
                            1.dp,
                            if (selected) SafeScanColors.Cyan else SafeScanColors.BorderSubtle,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { activeCategory = cat }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cat.label,
                        color = if (selected) SafeScanColors.Cyan else SafeScanColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }

        statusNote?.let {
            Text(text = it, color = SafeScanColors.Amber, fontSize = 12.sp)
        }

        if (loading) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = SafeScanColors.Cyan)
                    Spacer(Modifier.height(10.dp))
                    Text("Locating nearby emergency facilities...", color = SafeScanColors.TextSecondary, fontSize = 13.sp)
                }
            }
        } else {
            places.forEach { place ->
                NearbyPlaceCard(
                    place = place,
                    onCall = { place.phone?.let { dialPhoneNumber(context, it) } },
                    onMap = { openDirectionsInMaps(context, place.lat, place.lon, place.name) }
                )
            }
        }

        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun NearbyPlaceCard(
    place: NearbyPlace,
    onCall: () -> Unit,
    onMap: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SafeScanColors.BgCard)
            .border(1.dp, SafeScanColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = place.name,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, null, tint = SafeScanColors.Emerald, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                val distLabel = when {
                    place.distanceMeters <= 0.0 -> "Immediate Dispatch"
                    place.distanceMeters < 1000.0 -> "${place.distanceMeters.toInt()} m away"
                    else -> String.format("%.1f km away", place.distanceMeters / 1000.0)
                }
                Text(text = distLabel, color = SafeScanColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            place.address?.let {
                Text(text = it, color = SafeScanColors.TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!place.phone.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(SafeScanColors.RedDark)
                        .clickable { onCall() }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Call, "Call", tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Call", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (place.distanceMeters > 0.0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                        .border(1.dp, SafeScanColors.BorderSubtle, RoundedCornerShape(10.dp))
                        .clickable { onMap() }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Map, "Directions", tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Map", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private suspend fun getCurrentLocation(context: Context): Pair<Double, Double>? {
    val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fineGranted && !coarseGranted) return null

    val mgr = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val cached = listOfNotNull(
        if (fineGranted) runCatching { mgr.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull() else null,
        runCatching { mgr.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
    ).maxByOrNull { it.time }

    if (cached != null && System.currentTimeMillis() - cached.time < 5 * 60 * 1000L) {
        return cached.latitude to cached.longitude
    }

    val live = withTimeoutOrNull(7000L) {
        suspendCancellableCoroutine<Pair<Double, Double>?> { cont ->
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    runCatching { mgr.removeUpdates(this) }
                    if (cont.isActive) cont.resume(location.latitude to location.longitude)
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            }
            val provider = when {
                fineGranted && mgr.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                mgr.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            if (provider == null) {
                if (cont.isActive) cont.resume(null)
            } else {
                runCatching {
                    mgr.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
                cont.invokeOnCancellation { runCatching { mgr.removeUpdates(listener) } }
            }
        }
    }
    return live ?: cached?.let { it.latitude to it.longitude }
}
