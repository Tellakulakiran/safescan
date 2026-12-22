package com.safescan.medicalid.data

import android.content.Context
import org.json.JSONArray

class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadAllProfiles(): List<MedicalProfile> {
        val raw = prefs.getString(KEY_PROFILES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(MedicalProfile.fromJson(it)) }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveAllProfiles(profiles: List<MedicalProfile>) {
        val arr = JSONArray()
        profiles.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_PROFILES, arr.toString()).apply()
    }

    fun getPrimaryProfileId(): String? = prefs.getString(KEY_PRIMARY_ID, null)

    fun setPrimaryProfileId(id: String?) {
        prefs.edit().putString(KEY_PRIMARY_ID, id).apply()
    }

    fun upsertProfile(profile: MedicalProfile, makePrimary: Boolean = true): List<MedicalProfile> {
        val current = loadAllProfiles().toMutableList()
        val existingIdx = current.indexOfFirst { it.id == profile.id }
        if (existingIdx >= 0) {
            current[existingIdx] = profile
        } else {
            current.add(0, profile)
        }
        saveAllProfiles(current)
        if (makePrimary || getPrimaryProfileId().isNullOrBlank()) {
            setPrimaryProfileId(profile.id)
        }
        return current
    }

    fun replaceTemporaryId(tempId: String, syncedProfile: MedicalProfile): List<MedicalProfile> {
        val current = loadAllProfiles().toMutableList()
        current.removeAll { it.id == tempId || it.id == syncedProfile.id }
        current.add(0, syncedProfile)
        saveAllProfiles(current)
        if (getPrimaryProfileId() == tempId || getPrimaryProfileId().isNullOrBlank()) {
            setPrimaryProfileId(syncedProfile.id)
        }
        return current
    }

    fun deleteProfile(id: String): List<MedicalProfile> {
        val current = loadAllProfiles().filterNot { it.id == id }
        saveAllProfiles(current)
        if (getPrimaryProfileId() == id) {
            setPrimaryProfileId(current.firstOrNull()?.id)
        }
        return current
    }

    companion object {
        private const val PREFS_NAME = "safescan_native_prefs"
        private const val KEY_PROFILES = "profiles_json_v1"
        private const val KEY_PRIMARY_ID = "primary_profile_id"
    }
}
