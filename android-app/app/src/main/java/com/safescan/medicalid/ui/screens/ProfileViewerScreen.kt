package com.safescan.medicalid.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safescan.medicalid.data.ApiClient
import com.safescan.medicalid.data.MedicalProfile
import com.safescan.medicalid.qr.QrEngine
import com.safescan.medicalid.ui.components.dialPhoneNumber
import com.safescan.medicalid.ui.components.shareProfileLink
import com.safescan.medicalid.ui.theme.SafeScanColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileViewerScreen(
    initialProfile: MedicalProfile,
    isOwnSavedProfile: Boolean,
    isPrimary: Boolean,
    onBack: () -> Unit,
    onSetPrimary: (MedicalProfile) -> Unit,
    onEdit: (MedicalProfile) -> Unit,
    onDelete: (MedicalProfile) -> Unit,
    onOpenNearby: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profile by remember(initialProfile.id) { mutableStateOf(initialProfile) }
    var cardBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    // Fetch full details in background if profile has a cloud UUID
    LaunchedEffect(initialProfile.id) {
        val fresh = ApiClient.fetchCloudProfile(initialProfile.id)
        if (fresh != null) {
            profile = fresh.copy(
                name = fresh.name.ifBlank { profile.name },
                bloodType = fresh.bloodType.ifBlank { profile.bloodType },
                contacts = fresh.contacts.ifEmpty { profile.contacts }
            )
        }
    }

    // Render crisp high-resolution 1080x1920 lockscreen wallpaper card on background thread
    LaunchedEffect(profile) {
        cardBitmap = withContext(Dispatchers.Default) {
            QrEngine.renderEmergencyCardBitmap(profile)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (profile.syncedToCloud) SafeScanColors.EmeraldSoft else SafeScanColors.AmberSoft
                        )
                        .border(
                            1.dp,
                            if (profile.syncedToCloud) SafeScanColors.Emerald.copy(alpha = 0.5f) else SafeScanColors.Amber.copy(alpha = 0.5f),
                            CircleShape
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (profile.syncedToCloud) "ONLINE + OFFLINE READY" else "OFFLINE EMBEDDED DATA",
                        color = if (profile.syncedToCloud) SafeScanColors.Emerald else SafeScanColors.Amber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (isOwnSavedProfile) {
                Row {
                    IconButton(onClick = { onEdit(profile) }) {
                        Icon(Icons.Rounded.Edit, "Edit ID", tint = SafeScanColors.Cyan)
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Rounded.Delete, "Delete ID", tint = SafeScanColors.Red)
                    }
                }
            }
        }

        // Emergency Header Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF331116), Color(0xFF141E33)))
                )
                .border(1.5.dp, SafeScanColors.Red.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "EMERGENCY MEDICAL PROFILE",
                color = SafeScanColors.Red,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(SafeScanColors.Red, Color(0xFF7A0000))))
                    .border(2.dp, SafeScanColors.Red.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = profile.initials(), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(12.dp))
            Text(text = profile.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            val sub = buildList {
                profile.age?.let { add("Age $it") }
                if (profile.bloodType.isNotBlank()) add("${profile.bloodType} Blood Type")
                if (profile.organDonor) add("Organ Donor")
            }.joinToString(" • ")
            if (sub.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(text = sub, color = SafeScanColors.TextSecondary, fontSize = 13.sp)
            }
        }

        // Primary Action Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isPrimary) {
                OutlinedButton(
                    onClick = {
                        onSetPrimary(profile)
                        onShowMessage("Saved as your primary emergency ID!")
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = ButtonDefaults.outlinedButtonBorder(true).copy(brush = SolidColor(SafeScanColors.Cyan)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Star, null, tint = SafeScanColors.Cyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Set Primary ID", color = SafeScanColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = { shareProfileLink(context, profile) },
                shape = RoundedCornerShape(12.dp),
                border = ButtonDefaults.outlinedButtonBorder(true).copy(brush = SolidColor(Color.White.copy(alpha = 0.3f))),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Share, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Link", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Blood Type Mega Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(SafeScanColors.Red.copy(alpha = 0.14f))
                .border(2.dp, SafeScanColors.Red.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "BLOOD TYPE",
                color = SafeScanColors.Red,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(text = profile.bloodType, color = Color(0xFFFF6B6B), fontSize = 44.sp, fontWeight = FontWeight.Black)
        }

        // Allergies & Conditions
        if (profile.allergies.isNotEmpty() || profile.conditions.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SafeScanColors.Red.copy(alpha = 0.09f))
                    .border(1.2.dp, SafeScanColors.Red.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("CRITICAL ALERTS", color = Color(0xFFFF7A7A), fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                if (profile.allergies.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        profile.allergies.forEach { a ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SafeScanColors.RedSoft)
                                    .border(1.dp, SafeScanColors.Red.copy(alpha = 0.45f), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Allergy: $a", color = Color(0xFFFF9B9B), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (profile.conditions.isNotBlank()) {
                    Text(
                        text = "Conditions: ${profile.conditions}",
                        color = SafeScanColors.Amber,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (profile.medications.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SafeScanColors.AmberSoft)
                    .border(1.dp, SafeScanColors.Amber.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text("MEDICATIONS", color = SafeScanColors.Amber, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    profile.medications.forEach { m ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(m, color = Color(0xFFFCD34D), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ICE Emergency Contacts (1-Tap Call)
        if (profile.contacts.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SafeScanColors.BgCard)
                    .border(1.dp, SafeScanColors.Emerald.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("EMERGENCY CONTACTS (1-TAP CALL)", color = SafeScanColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                profile.contacts.forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SafeScanColors.BgInput)
                            .clickable { dialPhoneNumber(context, c.phone) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.name} (${c.relation})", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Text(c.phone, color = SafeScanColors.Cyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SafeScanColors.Emerald)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Call, "Call", tint = SafeScanColors.BgDeep, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("CALL", color = SafeScanColors.BgDeep, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }

        if (profile.insurance.isNotBlank() || profile.notes.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SafeScanColors.BgCard)
                    .border(1.dp, SafeScanColors.BorderSubtle, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("ADDITIONAL NOTES", color = SafeScanColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                if (profile.insurance.isNotBlank()) {
                    Text("Insurance: ${profile.insurance}", color = Color.White, fontSize = 13.sp)
                }
                if (profile.notes.isNotBlank()) {
                    Text("Responder Note: ${profile.notes}", color = SafeScanColors.TextSecondary, fontSize = 13.sp)
                }
            }
        }

        // Lockscreen Emergency QR Card Preview + 1-Tap Wallpaper Buttons
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SafeScanColors.BgCard)
                .border(1.2.dp, SafeScanColors.Cyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "LOCK SCREEN EMERGENCY QR",
                color = SafeScanColors.Cyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Privacy mode: Only the scannable QR appears on your lock screen — mobile numbers & details open on scan.",
                color = SafeScanColors.TextSecondary,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))

            val bmp = cardBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Emergency Lock Screen QR Wallpaper",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .aspectRatio(1080f / 1920f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, SafeScanColors.Cyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                )

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        scope.launch {
                            val (ok, msg) = withContext(Dispatchers.Default) {
                                QrEngine.setAsLockScreenWallpaper(context, bmp)
                            }
                            onShowMessage(msg)
                            if (!ok) QrEngine.shareCardBitmap(context, bmp, profile.name)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SafeScanColors.Cyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Wallpaper, null, tint = SafeScanColors.BgDeep)
                    Spacer(Modifier.width(8.dp))
                    Text("Set as Lock Screen Wallpaper", color = SafeScanColors.BgDeep, fontWeight = FontWeight.Black)
                }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) {
                                    QrEngine.saveCardToGallery(context, bmp, profile.name)
                                }
                                onShowMessage(if (saved) "Saved Lock Screen QR to Pictures/SafeScan!" else "Could not save image")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = ButtonDefaults.outlinedButtonBorder(true).copy(brush = SolidColor(SafeScanColors.Emerald)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = SafeScanColors.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save QR PNG", color = SafeScanColors.Emerald, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { QrEngine.shareCardBitmap(context, bmp, profile.name) },
                        shape = RoundedCornerShape(12.dp),
                        border = ButtonDefaults.outlinedButtonBorder(true).copy(brush = SolidColor(Color.White.copy(alpha = 0.35f))),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share QR", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Quick Nearby Hospitals shortcut for responders
        OutlinedButton(
            onClick = onOpenNearby,
            shape = RoundedCornerShape(14.dp),
            border = ButtonDefaults.outlinedButtonBorder(true).copy(brush = SolidColor(SafeScanColors.Red.copy(alpha = 0.5f))),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Rounded.LocalHospital, null, tint = SafeScanColors.Red)
            Spacer(Modifier.width(8.dp))
            Text("Find Nearest 24/7 Emergency Hospital", color = Color.White, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(22.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = SafeScanColors.BgSurface,
            title = { Text("Delete Emergency ID?", color = Color.White, fontWeight = FontWeight.Black) },
            text = { Text("Remove ${profile.name} from this device?", color = SafeScanColors.TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete(profile)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SafeScanColors.Red)
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = SafeScanColors.TextSecondary)
                }
            }
        )
    }
}
