package com.safescan.medicalid.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safescan.medicalid.data.ApiClient
import com.safescan.medicalid.data.EmergencyContact
import com.safescan.medicalid.data.MedicalProfile
import com.safescan.medicalid.ui.theme.SafeScanColors
import kotlinx.coroutines.launch
import java.util.UUID

private val BLOOD_TYPES = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-", "Unknown")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateEditProfileScreen(
    existingProfile: MedicalProfile? = null,
    onBack: () -> Unit,
    onSaved: (MedicalProfile) -> Unit,
    onShowError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(existingProfile?.name.orEmpty()) }
    var bloodType by remember { mutableStateOf(existingProfile?.bloodType?.ifEmpty { "" }.orEmpty()) }
    var ageText by remember { mutableStateOf(existingProfile?.age?.toString().orEmpty()) }
    var insurance by remember { mutableStateOf(existingProfile?.insurance.orEmpty()) }
    var organDonor by remember { mutableStateOf(existingProfile?.organDonor ?: false) }
    var conditions by remember { mutableStateOf(existingProfile?.conditions.orEmpty()) }
    var notes by remember { mutableStateOf(existingProfile?.notes.orEmpty()) }

    val allergies = remember { mutableStateListOf<String>().apply { addAll(existingProfile?.allergies.orEmpty()) } }
    var allergyInput by remember { mutableStateOf("") }

    val medications = remember { mutableStateListOf<String>().apply { addAll(existingProfile?.medications.orEmpty()) } }
    var medInput by remember { mutableStateOf("") }

    val contacts = remember { mutableStateListOf<EmergencyContact>().apply { addAll(existingProfile?.contacts.orEmpty()) } }
    var showContactDialog by remember { mutableStateOf(false) }
    var cName by remember { mutableStateOf("") }
    var cPhone by remember { mutableStateOf("") }
    var cRel by remember { mutableStateOf("") }

    var isSaving by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
            }
            Column {
                Text(
                    text = if (existingProfile == null) "Create Emergency ID" else "Edit Emergency ID",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Works offline + syncs scannable QR to cloud",
                    color = SafeScanColors.TextMuted,
                    fontSize = 12.sp
                )
            }
        }

        FormCard(title = "Basic Information") {
            SafeField(
                value = name,
                onValueChange = { name = it },
                label = "Full Name *",
                placeholder = "e.g. Kiran"
            )

            Spacer(Modifier.height(12.dp))
            Text("Blood Group *", color = SafeScanColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BLOOD_TYPES.forEach { bt ->
                    val selected = bloodType == bt
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) SafeScanColors.Red else SafeScanColors.BgInput)
                            .border(
                                1.dp,
                                if (selected) SafeScanColors.Red else SafeScanColors.BorderSubtle,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { bloodType = bt }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = bt,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SafeField(
                    value = ageText,
                    onValueChange = { ageText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = "Age",
                    placeholder = "e.g. 24",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(0.42f)
                )
                SafeField(
                    value = insurance,
                    onValueChange = { insurance = it },
                    label = "Insurance",
                    placeholder = "Provider / ID",
                    modifier = Modifier.weight(0.58f)
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Organ Donor", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = organDonor,
                    onCheckedChange = { organDonor = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SafeScanColors.Red)
                )
            }
        }

        FormCard(title = "Allergies & Medical Conditions") {
            TagInputRow(
                value = allergyInput,
                onValueChange = { allergyInput = it },
                label = "Add Allergy (Optional)",
                placeholder = "e.g. Penicillin, Peanuts",
                items = allergies,
                accentColor = SafeScanColors.Red,
                onAdd = {
                    val trimmed = allergyInput.trim()
                    if (trimmed.isNotEmpty() && !allergies.contains(trimmed)) {
                        allergies.add(trimmed)
                        allergyInput = ""
                    }
                },
                onRemove = { allergies.remove(it) }
            )

            Spacer(Modifier.height(12.dp))
            TagInputRow(
                value = medInput,
                onValueChange = { medInput = it },
                label = "Current Medications",
                placeholder = "e.g. Metformin, Inhaler",
                items = medications,
                accentColor = SafeScanColors.Amber,
                onAdd = {
                    val trimmed = medInput.trim()
                    if (trimmed.isNotEmpty() && !medications.contains(trimmed)) {
                        medications.add(trimmed)
                        medInput = ""
                    }
                },
                onRemove = { medications.remove(it) }
            )

            Spacer(Modifier.height(12.dp))
            SafeField(
                value = conditions,
                onValueChange = { conditions = it },
                label = "Existing Conditions",
                placeholder = "e.g. Asthma, Diabetes Type 2"
            )
            Spacer(Modifier.height(12.dp))
            SafeField(
                value = notes,
                onValueChange = { notes = it },
                label = "Paramedic Instructions",
                placeholder = "e.g. Call father immediately before surgery"
            )
        }

        FormCard(title = "Emergency Contacts (ICE) *") {
            if (contacts.isEmpty()) {
                Text(
                    text = "Add at least one family member or friend who should be called in an emergency.",
                    color = SafeScanColors.TextMuted,
                    fontSize = 12.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    contacts.forEachIndexed { idx, contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SafeScanColors.BgInput)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "${contact.relation} • ${contact.phone}",
                                    color = SafeScanColors.Cyan,
                                    fontSize = 12.sp
                                )
                            }
                            IconButton(onClick = { contacts.removeAt(idx) }) {
                                Icon(Icons.Rounded.Delete, "Remove Contact", tint = SafeScanColors.Red)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showContactDialog = true },
                border = ButtonDefaults.outlinedButtonBorder(true).copy(
                    brush = SolidColor(SafeScanColors.Cyan.copy(alpha = 0.55f))
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PersonAdd, null, tint = SafeScanColors.Cyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add Emergency Contact", color = SafeScanColors.Cyan, fontWeight = FontWeight.Bold)
            }
        }

        Button(
            onClick = {
                val cleanName = name.trim()
                if (cleanName.isEmpty()) {
                    onShowError("Full Name is required")
                    return@Button
                }
                if (bloodType.isEmpty()) {
                    onShowError("Please select a Blood Group")
                    return@Button
                }
                if (contacts.isEmpty()) {
                    onShowError("Add at least 1 Emergency Contact (ICE)")
                    return@Button
                }
                isSaving = true
                scope.launch {
                    val tempId = existingProfile?.id ?: "offline-${UUID.randomUUID()}"
                    val draft = MedicalProfile(
                        id = tempId,
                        name = cleanName,
                        bloodType = bloodType,
                        age = ageText.toIntOrNull(),
                        insurance = insurance.trim(),
                        organDonor = organDonor,
                        allergies = allergies.toList(),
                        medications = medications.toList(),
                        conditions = conditions.trim(),
                        notes = notes.trim(),
                        contacts = contacts.toList(),
                        syncedToCloud = existingProfile?.syncedToCloud == true && !tempId.startsWith("offline-")
                    )
                    val cloudId = ApiClient.syncProfileToCloud(draft)
                    val finalProfile = if (!cloudId.isNullOrBlank()) {
                        draft.copy(id = cloudId, syncedToCloud = true)
                    } else {
                        draft
                    }
                    isSaving = false
                    onSaved(finalProfile)
                }
            },
            enabled = !isSaving,
            colors = ButtonDefaults.buttonColors(containerColor = SafeScanColors.Red),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            if (isSaving) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                Spacer(Modifier.width(10.dp))
                Text("Generating Emergency QR Card...", color = Color.White, fontWeight = FontWeight.ExtraBold)
            } else {
                Icon(Icons.Rounded.QrCode2, null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Save & Generate Emergency QR", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        Spacer(Modifier.height(22.dp))
    }

    if (showContactDialog) {
        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            containerColor = SafeScanColors.BgSurface,
            title = { Text("Add Emergency Contact", color = Color.White, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SafeField(value = cName, onValueChange = { cName = it }, label = "Contact Name *", placeholder = "e.g. Ram")
                    SafeField(
                        value = cPhone,
                        onValueChange = { cPhone = it },
                        label = "Phone Number *",
                        placeholder = "e.g. +91 98765 43210",
                        keyboardType = KeyboardType.Phone
                    )
                    SafeField(value = cRel, onValueChange = { cRel = it }, label = "Relationship", placeholder = "e.g. Father / Mother / Spouse")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (cName.trim().isEmpty() || cPhone.trim().isEmpty()) {
                            onShowError("Contact name and phone number are required")
                            return@Button
                        }
                        contacts.add(
                            EmergencyContact(
                                name = cName.trim(),
                                phone = cPhone.trim(),
                                relation = cRel.trim().ifEmpty { "Emergency Contact" }
                            )
                        )
                        cName = ""
                        cPhone = ""
                        cRel = ""
                        showContactDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SafeScanColors.Red)
                ) {
                    Text("Save Contact", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showContactDialog = false }) {
                    Text("Cancel", color = SafeScanColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun FormCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SafeScanColors.BgCard)
            .border(1.dp, SafeScanColors.BorderSubtle, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SafeField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(text = label, color = SafeScanColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = SafeScanColors.TextMuted, fontSize = 14.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SafeScanColors.Cyan,
                unfocusedBorderColor = SafeScanColors.BorderSubtle,
                focusedContainerColor = SafeScanColors.BgInput,
                unfocusedContainerColor = SafeScanColors.BgInput,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    items: List<String>,
    accentColor: Color,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit
) {
    Column {
        Text(text = label, color = SafeScanColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(placeholder, color = SafeScanColors.TextMuted, fontSize = 14.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SafeScanColors.Cyan,
                    unfocusedBorderColor = SafeScanColors.BorderSubtle,
                    focusedContainerColor = SafeScanColors.BgInput,
                    unfocusedContainerColor = SafeScanColors.BgInput,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SafeScanColors.Cyan.copy(alpha = 0.2f))
                    .border(1.dp, SafeScanColors.Cyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .clickable { onAdd() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, "Add", tint = SafeScanColors.Cyan)
            }
        }
        if (items.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.16f))
                            .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = item, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove",
                            tint = SafeScanColors.TextSecondary,
                            modifier = Modifier.size(14.dp).clickable { onRemove(item) }
                        )
                    }
                }
            }
        }
    }
}
