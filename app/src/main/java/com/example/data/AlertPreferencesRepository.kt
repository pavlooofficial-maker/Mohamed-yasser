package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.TeamAlertPreference
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pitchlineDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pitchline_preferences"
)

class AlertPreferencesRepository(private val context: Context) {

    private object Keys {
        val INITIALIZED = booleanPreferencesKey("initialized_v1")
        val FOLLOWED_CLUBS = stringSetPreferencesKey("followed_clubs")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_OPTED_IN = booleanPreferencesKey("notifications_opted_in")
        fun clubRules(clubId: String) = stringPreferencesKey("club_rules_$clubId")
    }

    val followedClubIds: Flow<Set<String>> = context.pitchlineDataStore.data.map { prefs ->
        if (prefs[Keys.INITIALIZED] != true) {
            DEFAULT_FOLLOWED_CLUBS
        } else {
            prefs[Keys.FOLLOWED_CLUBS] ?: emptySet()
        }
    }

    val teamAlertPreferences: Flow<Map<String, TeamAlertPreference>> =
        context.pitchlineDataStore.data.map { prefs ->
            val clubs = if (prefs[Keys.INITIALIZED] != true) {
                DEFAULT_FOLLOWED_CLUBS
            } else {
                prefs[Keys.FOLLOWED_CLUBS] ?: emptySet()
            }
            clubs.associateWith { clubId ->
                decodePreference(clubId, prefs[Keys.clubRules(clubId)])
            }
        }

    val themeMode: Flow<ThemeMode> = context.pitchlineDataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.SYSTEM.name -> ThemeMode.SYSTEM
            else -> ThemeMode.DARK
        }
    }

    val notificationsOptedIn: Flow<Boolean> = context.pitchlineDataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATIONS_OPTED_IN] ?: false
    }

    suspend fun ensureInitialized() {
        context.pitchlineDataStore.edit { prefs ->
            if (prefs[Keys.INITIALIZED] != true) {
                prefs[Keys.INITIALIZED] = true
                prefs[Keys.FOLLOWED_CLUBS] = DEFAULT_FOLLOWED_CLUBS
                DEFAULT_FOLLOWED_CLUBS.forEach { clubId ->
                    prefs[Keys.clubRules(clubId)] = encodePreference(TeamAlertPreference(clubId))
                }
            }
        }
    }

    suspend fun toggleFollowClub(clubId: String) {
        context.pitchlineDataStore.edit { prefs ->
            val current = if (prefs[Keys.INITIALIZED] != true) {
                DEFAULT_FOLLOWED_CLUBS
            } else {
                prefs[Keys.FOLLOWED_CLUBS] ?: emptySet()
            }
            prefs[Keys.INITIALIZED] = true
            if (current.contains(clubId)) {
                prefs[Keys.FOLLOWED_CLUBS] = current - clubId
            } else {
                prefs[Keys.FOLLOWED_CLUBS] = current + clubId
                if (prefs[Keys.clubRules(clubId)] == null) {
                    prefs[Keys.clubRules(clubId)] = encodePreference(TeamAlertPreference(clubId))
                }
            }
        }
    }

    suspend fun updateClubPreference(pref: TeamAlertPreference) {
        context.pitchlineDataStore.edit { prefs ->
            prefs[Keys.INITIALIZED] = true
            val current = prefs[Keys.FOLLOWED_CLUBS] ?: DEFAULT_FOLLOWED_CLUBS
            if (!current.contains(pref.clubId)) {
                prefs[Keys.FOLLOWED_CLUBS] = current + pref.clubId
            }
            prefs[Keys.clubRules(pref.clubId)] = encodePreference(pref)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.pitchlineDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setNotificationsOptedIn(enabled: Boolean) {
        context.pitchlineDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_OPTED_IN] = enabled
        }
    }

    private fun encodePreference(pref: TeamAlertPreference): String {
        return listOf(
            pref.goalsEnabled,
            pref.kickoffFullTimeEnabled,
            pref.redCardsEnabled,
            pref.lineupsEnabled,
            pref.breakingNewsEnabled,
        ).joinToString(",") { if (it) "1" else "0" }
    }

    private fun decodePreference(clubId: String, encoded: String?): TeamAlertPreference {
        if (encoded.isNullOrBlank()) return TeamAlertPreference(clubId)
        val parts = encoded.split(",")
        if (parts.size < 5) return TeamAlertPreference(clubId)
        return TeamAlertPreference(
            clubId = clubId,
            goalsEnabled = parts[0] == "1",
            kickoffFullTimeEnabled = parts[1] == "1",
            redCardsEnabled = parts[2] == "1",
            lineupsEnabled = parts[3] == "1",
            breakingNewsEnabled = parts[4] == "1",
        )
    }

    companion object {
        val DEFAULT_FOLLOWED_CLUBS = setOf("arsenal", "real_madrid")
    }
}
