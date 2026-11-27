package com.goodlife.broadcaster.data.profile

import android.content.Context
import android.content.SharedPreferences
import com.goodlife.broadcaster.model.StationProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class StationProfileRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("station_profiles_store", Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val _profiles = MutableStateFlow<List<StationProfile>>(emptyList())
    val profiles: StateFlow<List<StationProfile>> = _profiles.asStateFlow()

    private val _activeProfile = MutableStateFlow<StationProfile>(StationProfile.GOODLIFE_DEFAULT)
    val activeProfile: StateFlow<StationProfile> = _activeProfile.asStateFlow()

    init {
        loadProfiles()
    }

    private fun loadProfiles() {
        val rawJson = prefs.getString(KEY_PROFILES, null)
        val list = if (rawJson.isNullOrBlank()) {
            listOf(StationProfile.GOODLIFE_DEFAULT)
        } else {
            try {
                json.decodeFromString<List<StationProfile>>(rawJson).ifEmpty {
                    listOf(StationProfile.GOODLIFE_DEFAULT)
                }
            } catch (e: Exception) {
                listOf(StationProfile.GOODLIFE_DEFAULT)
            }
        }
        _profiles.value = list

        val activeId = prefs.getString(KEY_ACTIVE_ID, list.first().id)
        _activeProfile.value = list.find { it.id == activeId } ?: list.first()
    }

    fun saveProfile(profile: StationProfile) {
        val current = _profiles.value.toMutableList()
        val index = current.indexOfFirst { it.id == profile.id }
        if (index != -1) {
            current[index] = profile
        } else {
            current.add(profile)
        }
        persistProfiles(current)

        if (_activeProfile.value.id == profile.id) {
            _activeProfile.value = profile
        }
    }

    fun setActiveProfile(profileId: String) {
        val found = _profiles.value.find { it.id == profileId } ?: return
        _activeProfile.value = found
        prefs.edit().putString(KEY_ACTIVE_ID, profileId).apply()
    }

    fun deleteProfile(profileId: String) {
        if (_profiles.value.size <= 1) return // Keep at least one profile
        val filtered = _profiles.value.filterNot { it.id == profileId }
        persistProfiles(filtered)

        if (_activeProfile.value.id == profileId) {
            _activeProfile.value = filtered.first()
            prefs.edit().putString(KEY_ACTIVE_ID, filtered.first().id).apply()
        }
    }

    fun exportProfileJson(profile: StationProfile): String {
        return json.encodeToString(profile)
    }

    fun importProfileJson(rawJson: String): Result<StationProfile> {
        return try {
            val imported = json.decodeFromString<StationProfile>(rawJson)
            val clean = imported.copy(id = java.util.UUID.randomUUID().toString())
            saveProfile(clean)
            setActiveProfile(clean.id)
            Result.success(clean)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun persistProfiles(list: List<StationProfile>) {
        _profiles.value = list
        val encoded = json.encodeToString(list)
        prefs.edit().putString(KEY_PROFILES, encoded).apply()
    }

    companion object {
        private const val KEY_PROFILES = "profiles_json"
        private const val KEY_ACTIVE_ID = "active_profile_id"
    }
}
