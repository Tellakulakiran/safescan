package com.safescan.medicalid.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID

const val SAFESCAN_BASE_URL = "https://safescan-79br.vercel.app"

data class EmergencyContact(
    val name: String,
    val phone: String,
    val relation: String = "Emergency Contact"
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("phone", phone)
        put("rel", relation)
    }

    companion object {
        fun fromJson(obj: JSONObject): EmergencyContact = EmergencyContact(
            name = obj.optString("name", "").trim(),
            phone = obj.optString("phone", "").trim(),
            relation = obj.optString("rel", obj.optString("relation", "Emergency Contact")).trim()
                .ifEmpty { "Emergency Contact" }
        )
    }
}

data class MedicalProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val bloodType: String,
    val age: Int? = null,
    val dob: String = "",
    val insurance: String = "",
    val organDonor: Boolean = false,
    val allergies: List<String> = emptyList(),
    val medications: List<String> = emptyList(),
    val conditions: String = "",
    val notes: String = "",
    val contacts: List<EmergencyContact> = emptyList(),
    val syncedToCloud: Boolean = false
) {
    fun initials(): String =
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "ID" }

    /**
     * Builds the exact web-compatible URL with embedded offline query payload
     * (`?n=...&b=...&a=...&c=...`) so paramedics can scan with any camera app offline or online.
     */
    fun buildShareUrl(compact: Boolean = false): String {
        val cleanBase = "$SAFESCAN_BASE_URL/p/$id"
        if (compact) return cleanBase

        val params = mutableListOf<String>()
        if (name.isNotBlank()) params.add("n=${encodeParam(name.take(60))}")
        if (bloodType.isNotBlank()) params.add("b=${encodeParam(bloodType)}")
        if (allergies.isNotEmpty()) {
            params.add("a=${encodeParam(allergies.take(3).joinToString(",").take(80))}")
        }
        if (contacts.isNotEmpty()) {
            val encodedContacts = contacts.take(3).joinToString(";") {
                "${it.name}:${it.phone}:${it.relation}"
            }.take(140)
            params.add("c=${encodeParam(encodedContacts)}")
        }
        return if (params.isEmpty()) cleanBase else "$cleanBase?${params.joinToString("&")}"
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("bloodType", bloodType)
        if (age != null) put("age", age)
        put("dob", dob)
        put("insurance", insurance)
        put("organDonor", organDonor)
        put("allergies", JSONArray(allergies))
        put("medications", JSONArray(medications))
        put("conditions", conditions)
        put("notes", notes)
        put("contacts", JSONArray().apply { contacts.forEach { put(it.toJson()) } })
        put("syncedToCloud", syncedToCloud)
    }

    fun toApiPayload(): JSONObject = JSONObject().apply {
        put("name", name)
        put("bloodType", bloodType)
        if (age != null) put("age", age)
        if (dob.isNotBlank()) put("dob", dob)
        if (insurance.isNotBlank()) put("insurance", insurance)
        put("organDonor", organDonor)
        put("allergies", JSONArray(allergies))
        put("medications", JSONArray(medications))
        if (conditions.isNotBlank()) put("conditions", conditions)
        if (notes.isNotBlank()) put("notes", notes)
        put("contacts", JSONArray().apply { contacts.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(obj: JSONObject): MedicalProfile {
            val allergies = mutableListOf<String>()
            obj.optJSONArray("allergies")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { allergies.add(it) }
                }
            }
            val meds = mutableListOf<String>()
            obj.optJSONArray("medications")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { meds.add(it) }
                }
            }
            val contacts = mutableListOf<EmergencyContact>()
            obj.optJSONArray("contacts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let {
                        val c = EmergencyContact.fromJson(it)
                        if (c.name.isNotEmpty() || c.phone.isNotEmpty()) contacts.add(c)
                    }
                }
            }
            val ageVal = if (obj.has("age") && !obj.isNull("age")) obj.optInt("age") else null
            return MedicalProfile(
                id = obj.optString("id", UUID.randomUUID().toString()),
                name = obj.optString("name", "Emergency Profile"),
                bloodType = obj.optString("bloodType", "Unknown").ifEmpty { "Unknown" },
                age = ageVal,
                dob = obj.optString("dob", ""),
                insurance = obj.optString("insurance", ""),
                organDonor = obj.optBoolean("organDonor", false),
                allergies = allergies,
                medications = meds,
                conditions = obj.optString("conditions", ""),
                notes = obj.optString("notes", ""),
                contacts = contacts,
                syncedToCloud = obj.optBoolean("syncedToCloud", false)
            )
        }

        /**
         * Decodes any scanned SafeScan URL or raw offline query parameters (?n=&b=&a=&c=).
         */
        fun parseFromScannedPayload(rawText: String): MedicalProfile? {
            val trimmed = rawText.trim()
            val parsedUri = runCatching { URI(trimmed) }.getOrNull() ?: return null
            val pathSegments = parsedUri.path.orEmpty().split("/").filter { it.isNotEmpty() }
            val pIdx = pathSegments.indexOf("p")
            val extractedId = if (pIdx >= 0 && pIdx + 1 < pathSegments.size) {
                pathSegments[pIdx + 1]
            } else {
                val uuidRegex = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
                uuidRegex.find(trimmed)?.value ?: return null
            }

            val queryMap = parsedUri.rawQuery.orEmpty()
                .split("&")
                .mapNotNull { pair ->
                    val eqIdx = pair.indexOf('=')
                    if (eqIdx <= 0) null
                    else decodeParam(pair.substring(0, eqIdx)) to decodeParam(pair.substring(eqIdx + 1))
                }
                .toMap()

            val qName = queryMap["n"]?.trim().orEmpty()
            val qBlood = queryMap["b"]?.trim().orEmpty()
            val qAllergies = queryMap["a"]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
            val qContacts = queryMap["c"]
                ?.split(";")
                ?.mapNotNull { entry ->
                    val parts = entry.split(":")
                    val cName = parts.getOrNull(0)?.trim().orEmpty()
                    val cPhone = parts.getOrNull(1)?.trim().orEmpty()
                    val cRel = parts.getOrNull(2)?.trim().orEmpty().ifEmpty { "Emergency Contact" }
                    if (cName.isNotEmpty() || cPhone.isNotEmpty()) EmergencyContact(cName, cPhone, cRel) else null
                }
                ?: emptyList()

            return MedicalProfile(
                id = extractedId,
                name = qName.ifEmpty { "SafeScan Emergency ID" },
                bloodType = qBlood.ifEmpty { "Unknown" },
                allergies = qAllergies,
                contacts = qContacts,
                syncedToCloud = !extractedId.startsWith("offline-")
            )
        }

        private fun encodeParam(value: String): String =
            URLEncoder.encode(value, Charsets.UTF_8.name())

        private fun decodeParam(value: String): String =
            runCatching { URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrDefault(value)
    }
}

enum class NearbyCategory(val apiValue: String, val label: String) {
    HOSPITAL("hospital", "Hospitals"),
    PHARMACY("pharmacy", "Medical Stores"),
    POLICE("police", "Police")
}

data class NearbyPlace(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val distanceMeters: Double,
    val phone: String?,
    val address: String?
)
