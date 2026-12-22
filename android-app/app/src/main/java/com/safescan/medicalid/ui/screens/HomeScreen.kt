package com.safescan.medicalid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safescan.medicalid.data.MedicalProfile
import com.safescan.medicalid.data.SAFESCAN_BASE_URL
import com.safescan.medicalid.qr.QrEngine
import com.safescan.medicalid.ui.components.dialPhoneNumber
import com.safescan.medicalid.ui.components.openExternalUrl
import com.safescan.medicalid.ui.components.shareProfileLink
import com.safescan.medicalid.ui.theme.SafeScanColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    profiles: List<MedicalProfile>,
    activeProfileId: String?,
    onSelectProfile: (String) -> Unit,
    onCreateNew: () -> Unit,
    onViewProfile: (MedicalProfile) -> Unit,
    onOpenScanner: () -> Unit,
    onOpenNearby: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentProfile = remember(profiles, activeProfileId) {
        profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()
    }
    var showLockGuide by remember { mutableStateOf(false) }
    var showOfflineInfo by remember { mutableStateOf(false) }
    var applyingWallpaper by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        if (profiles.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                profiles.forEach { profile ->
                    val isSelected = profile.id == currentProfile?.id
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isSelected) SafeScanColors.Cyan.copy(alpha = 0.16f)
                                else Color.White.copy(alpha = 0.06f)
                            )
                            .border(
                                1.dp,
                                if (isSelected) SafeScanColors.Cyan else SafeScanColors.BorderSubtle,
                                CircleShape
                            )
                            .clickable { onSelectProfile(profile.id) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = if (isSelected) SafeScanColors.Cyan else SafeScanColors.TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = profile.name,
                                color = if (isSelected) SafeScanColors.Cyan else SafeScanColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, SafeScanColors.Cyan.copy(alpha = 0.45f), CircleShape)
                        .clickable { onCreateNew() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add New ID", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (currentProfile != null) {
            ActiveMedicalIdHeroCard(
                profile = currentProfile,
                applyingWallpaper = applyingWallpaper,
                onViewFullCard = { onViewProfile(currentProfile) },
                onAddNew = onCreateNew,
                onShare = { shareProfileLink(context, currentProfile) },
                onQuickSetLockScreen = {
                    if (applyingWallpaper) return@ActiveMedicalIdHeroCard
                    applyingWallpaper = true
                    scope.launch {
                        val (ok, msg) = withContext(Dispatchers.Default) {
                            val bmp = QrEngine.renderEmergencyCardBitmap(currentProfile)
                            QrEngine.setAsLockScreenWallpaper(context, bmp)
                        }
                        applyingWallpaper = false
                        onShowMessage(msg)
                        if (!ok) {
                            QrEngine.shareCardBitmap(
                                context,
                                withContext(Dispatchers.Default) { QrEngine.renderEmergencyCardBitmap(currentProfile) },
                                currentProfile.name
                            )
                        }
                    }
                }
            )
        } else {
            EmptySetupHeroCard(onCreateNew = onCreateNew)
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader("INSTANT EMERGENCY DISPATCH (24/7)")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DispatchChip(
                number = "108",
                label = "Ambulance",
                accent = SafeScanColors.Red,
                icon = Icons.Rounded.LocalHospital,
                modifier = Modifier.weight(1f),
                onClick = { dialPhoneNumber(context, "108") }
            )
            DispatchChip(
                number = "112",
                label = "SOS",
                accent = SafeScanColors.Amber,
                icon = Icons.Rounded.Warning,
                modifier = Modifier.weight(1f),
                onClick = { dialPhoneNumber(context, "112") }
            )
            DispatchChip(
                number = "100",
                label = "Police",
                accent = SafeScanColors.Blue,
                icon = Icons.Rounded.LocalPolice,
                modifier = Modifier.weight(1f),
                onClick = { dialPhoneNumber(context, "100") }
            )
            DispatchChip(
                number = "101",
                label = "Fire",
                accent = Color(0xFFF97316),
                icon = Icons.Rounded.MedicalServices,
                modifier = Modifier.weight(1f),
                onClick = { dialPhoneNumber(context, "101") }
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader("QUICK TOOLS")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickToolTile(
                title = "Scan QR Code",
                subtitle = "Camera & gallery offline decoder",
                tag = "INSTANT",
                accent = SafeScanColors.Cyan,
                icon = Icons.Rounded.QrCodeScanner,
                modifier = Modifier.weight(1f),
                onClick = onOpenScanner
            )
            QuickToolTile(
                title = "Nearby Care",
                subtitle = "Hospitals, trauma & pharmacies",
                tag = "LIVE GPS",
                accent = SafeScanColors.Red,
                icon = Icons.Rounded.LocalPharmacy,
                modifier = Modifier.weight(1f),
                onClick = onOpenNearby
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickToolTile(
                title = "Lock Screen ID",
                subtitle = "Put emergency QR on lockscreen",
                tag = "1-TAP SET",
                accent = SafeScanColors.Purple,
                icon = Icons.Rounded.Wallpaper,
                modifier = Modifier.weight(1f),
                onClick = { showLockGuide = true }
            )
            QuickToolTile(
                title = "Offline Ready",
                subtitle = "Works 100% without internet",
                tag = "PROTECTED",
                accent = SafeScanColors.Emerald,
                icon = Icons.Rounded.WifiOff,
                modifier = Modifier.weight(1f),
                onClick = { showOfflineInfo = true }
            )
        }

        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .border(1.dp, SafeScanColors.BorderSubtle, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Column {
                Text(
                    text = "For Emergency Reference Only",
                    color = SafeScanColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "SafeScan stores user-provided emergency contacts and ID cards to help bystanders & paramedics. It is not medical diagnosis software. Always call 112 / 108 in emergencies.",
                    color = SafeScanColors.TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Privacy Policy →",
                    color = SafeScanColors.Cyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { openExternalUrl(context, "$SAFESCAN_BASE_URL/privacy") }
                )
            }
        }

        Spacer(Modifier.height(20.dp))
    }

    if (showLockGuide) {
        AlertDialog(
            onDismissRequest = { showLockGuide = false },
            containerColor = SafeScanColors.BgSurface,
            title = { Text("Lock Screen QR Card", color = Color.White, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "1. Create or open your Medical ID to generate your privacy-safe Lock Screen QR wallpaper.",
                        color = SafeScanColors.TextSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        "2. Only the QR code appears on your lock screen — mobile numbers & medical details remain private until scanned by a responder.",
                        color = SafeScanColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLockGuide = false
                        if (currentProfile != null) onViewProfile(currentProfile) else onCreateNew()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SafeScanColors.Cyan)
                ) {
                    Text(
                        if (currentProfile != null) "Open My QR Card" else "Create My ID",
                        color = SafeScanColors.BgDeep,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLockGuide = false }) {
                    Text("Close", color = SafeScanColors.TextSecondary)
                }
            }
        )
    }

    if (showOfflineInfo) {
        AlertDialog(
            onDismissRequest = { showOfflineInfo = false },
            containerColor = SafeScanColors.BgSurface,
            title = { Text("100% Offline Emergency QR", color = Color.White, fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "SafeScan saves your family cards securely on your device AND embeds your blood group, allergies, and ICE phone numbers directly inside your QR code. Even with zero internet or SIM signal, scanning your QR reveals critical rescue details.",
                    color = SafeScanColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showOfflineInfo = false }) {
                    Text("Got it", color = SafeScanColors.Cyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ActiveMedicalIdHeroCard(
    profile: MedicalProfile,
    applyingWallpaper: Boolean,
    onViewFullCard: () -> Unit,
    onAddNew: () -> Unit,
    onShare: () -> Unit,
    onQuickSetLockScreen: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF1A263D), Color(0xFF0E1729)))
            )
            .border(1.2.dp, SafeScanColors.Cyan.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ACTIVE MEDICAL ID",
                color = SafeScanColors.Cyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(SafeScanColors.EmeraldSoft)
                    .border(1.dp, SafeScanColors.Emerald.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = SafeScanColors.Emerald, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (profile.syncedToCloud) "SYNCED + OFFLINE" else "OFFLINE READY",
                        color = SafeScanColors.Emerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = profile.name,
            color = Color.White,
            fontSize = 23.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SafeScanColors.RedSoft)
                    .border(1.4.dp, SafeScanColors.Red.copy(alpha = 0.7f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Blood: ${profile.bloodType}",
                    color = Color(0xFFFF8A8A),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            }

            val hasAllergy = profile.allergies.isNotEmpty()
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (hasAllergy) SafeScanColors.AmberSoft else SafeScanColors.EmeraldSoft)
                    .border(
                        1.dp,
                        if (hasAllergy) SafeScanColors.Amber.copy(alpha = 0.5f) else SafeScanColors.Emerald.copy(alpha = 0.4f),
                        CircleShape
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (hasAllergy) "Allergies: ${profile.allergies.joinToString(", ")}" else "No Allergies",
                    color = if (hasAllergy) Color(0xFFFCD34D) else Color(0xFF6EE7B7),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onViewFullCard,
            colors = ButtonDefaults.buttonColors(containerColor = SafeScanColors.Cyan),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "View Emergency QR & Card",
                    color = SafeScanColors.BgDeep,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = SafeScanColors.BgDeep,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onQuickSetLockScreen,
                enabled = !applyingWallpaper,
                shape = RoundedCornerShape(12.dp),
                border = ButtonDefaults.outlinedButtonBorder(true).copy(
                    brush = SolidColor(SafeScanColors.Purple.copy(alpha = 0.55f))
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.PhoneAndroid, null, tint = SafeScanColors.Purple, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (applyingWallpaper) "Setting..." else "Lock Screen",
                    color = SafeScanColors.Purple,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onShare,
                shape = RoundedCornerShape(12.dp),
                border = ButtonDefaults.outlinedButtonBorder(true).copy(
                    brush = SolidColor(SafeScanColors.Cyan.copy(alpha = 0.45f))
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Share, null, tint = SafeScanColors.Cyan, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("Share ID", color = SafeScanColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onAddNew,
                shape = RoundedCornerShape(12.dp),
                border = ButtonDefaults.outlinedButtonBorder(true).copy(
                    brush = SolidColor(Color.White.copy(alpha = 0.25f))
                )
            ) {
                Icon(Icons.Rounded.Add, "Add New ID", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun EmptySetupHeroCard(onCreateNew: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF2B1218), Color(0xFF0E1729)))
            )
            .border(1.2.dp, SafeScanColors.Red.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(SafeScanColors.RedSoft)
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = "NO EMERGENCY ID YET",
                color = Color(0xFFFF7A7A),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Protect Your Life in 60 Seconds",
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Create a free offline Medical QR card with your blood group, allergies & family ICE numbers—and put it straight on your Lock Screen.",
            color = SafeScanColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onCreateNew,
            colors = ButtonDefaults.buttonColors(containerColor = SafeScanColors.Red),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.Rounded.Add, null, tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Create My Emergency Medical ID",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "100% Free  •  No Sign-Up  •  Works Offline",
            color = SafeScanColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = SafeScanColors.TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
    )
}

@Composable
private fun DispatchChip(
    number: String,
    label: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.13f))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(6.dp))
        Text(text = number, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
        Text(text = label, color = SafeScanColors.TextSecondary, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun QuickToolTile(
    title: String,
    subtitle: String,
    tag: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SafeScanColors.BgCard.copy(alpha = 0.8f))
            .border(1.dp, SafeScanColors.BorderSubtle, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        Text(text = subtitle, color = SafeScanColors.TextMuted, fontSize = 11.sp, lineHeight = 15.sp, minLines = 2)
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(text = tag, color = SafeScanColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
