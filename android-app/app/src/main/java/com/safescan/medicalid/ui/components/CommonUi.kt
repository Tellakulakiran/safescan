package com.safescan.medicalid.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safescan.medicalid.data.MedicalProfile
import com.safescan.medicalid.ui.theme.SafeScanColors

enum class NavTab { HOME, MY_ID, SCAN, NEARBY }

@Composable
fun SafeScanTopBar(onSosClick: () -> Unit) {
    Surface(
        color = SafeScanColors.BgDeep.copy(alpha = 0.94f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SafeScanColors.Cyan.copy(alpha = 0.14f))
                            .border(1.dp, SafeScanColors.Cyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "SafeScan Shield",
                            tint = SafeScanColors.Cyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "SafeScan",
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(SafeScanColors.Emerald)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "EMERGENCY READY • OFFLINE",
                                color = SafeScanColors.Emerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(SafeScanColors.RedDark, SafeScanColors.Red)))
                        .clickable { onSosClick() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "Call 112",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "SOS 112",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(SafeScanColors.BorderSubtle)
            )
        }
    }
}

@Composable
fun SafeScanBottomBar(
    activeTab: NavTab,
    hasSavedProfile: Boolean,
    onHome: () -> Unit,
    onMyId: () -> Unit,
    onScan: () -> Unit,
    onNearby: () -> Unit,
    onSos: () -> Unit
) {
    Surface(
        color = SafeScanColors.BgSurface.copy(alpha = 0.96f),
        tonalElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(SafeScanColors.BorderSubtle)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                BottomNavItem(
                    icon = Icons.Rounded.Home,
                    label = "Home",
                    selected = activeTab == NavTab.HOME,
                    onClick = onHome
                )
                BottomNavItem(
                    icon = Icons.Rounded.Badge,
                    label = if (hasSavedProfile) "My ID" else "Create",
                    selected = activeTab == NavTab.MY_ID,
                    onClick = onMyId
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset(y = (-6).dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onScan() }
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .shadow(10.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(SafeScanColors.CyanDark, SafeScanColors.Cyan))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "Scan QR Code",
                            tint = SafeScanColors.BgDeep,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Text(
                        text = "Scan",
                        color = SafeScanColors.Cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                BottomNavItem(
                    icon = Icons.Rounded.LocalHospital,
                    label = "Nearby",
                    selected = activeTab == NavTab.NEARBY,
                    onClick = onNearby
                )
                BottomNavItem(
                    icon = Icons.Rounded.Call,
                    label = "SOS 112",
                    selected = false,
                    tintOverride = SafeScanColors.Red,
                    onClick = onSos
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tintOverride: Color? = null,
    onClick: () -> Unit
) {
    val tint = tintOverride ?: if (selected) SafeScanColors.Cyan else SafeScanColors.TextMuted
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun dialPhoneNumber(context: Context, rawPhone: String) {
    val cleaned = rawPhone.replace(Regex("[^0-9+]"), "")
    if (cleaned.isEmpty()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")))
    }
}

fun openDirectionsInMaps(context: Context, lat: Double, lon: Double, label: String) {
    val geoUri = Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(label)})")
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
    val launched = runCatching {
        context.startActivity(mapIntent)
        true
    }.getOrDefault(false)
    if (!launched) {
        runCatching {
            val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lon")
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    }
}

fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

fun shareProfileLink(context: Context, profile: MedicalProfile) {
    val url = profile.buildShareUrl(compact = false)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${profile.name} — SafeScan Emergency Medical ID")
        putExtra(
            Intent.EXTRA_TEXT,
            "SafeScan Emergency Medical ID for ${profile.name} (Blood Type: ${profile.bloodType}):\n$url"
        )
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Share Emergency ID"))
    }
}
