package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlertPreferencesRepository
import com.example.data.FootballRepository
import com.example.data.MatchdaySnapshot
import com.example.model.AlertFeedItem
import com.example.model.Club
import com.example.model.TeamAlertPreference
import com.example.model.ThemeMode
import com.example.notifications.TeamAlertNotifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PitchlineUiState(
    val snapshot: MatchdaySnapshot = MatchdaySnapshot(),
    val followedClubIds: Set<String> = AlertPreferencesRepository.DEFAULT_FOLLOWED_CLUBS,
    val teamPreferences: Map<String, TeamAlertPreference> = emptyMap(),
    val alertFeed: List<AlertFeedItem> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.DARK,
    val hasNotificationPermission: Boolean = true,
)

class PitchlineViewModel(application: Application) : AndroidViewModel(application) {

    private val footballRepository = FootballRepository()
    private val preferencesRepository = AlertPreferencesRepository(application)
    private val notifier = TeamAlertNotifier(application)

    private val _hasPermission = MutableStateFlow(notifier.hasNotificationPermission())
    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val uiState: StateFlow<PitchlineUiState> = combine(
        footballRepository.snapshot,
        preferencesRepository.followedClubIds,
        preferencesRepository.teamAlertPreferences,
        footballRepository.alertFeed,
        preferencesRepository.themeMode,
        _hasPermission,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        PitchlineUiState(
            snapshot = values[0] as MatchdaySnapshot,
            followedClubIds = values[1] as Set<String>,
            teamPreferences = values[2] as Map<String, TeamAlertPreference>,
            alertFeed = values[3] as List<AlertFeedItem>,
            themeMode = values[4] as ThemeMode,
            hasNotificationPermission = values[5] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PitchlineUiState(hasNotificationPermission = notifier.hasNotificationPermission()),
    )

    init {
        notifier.ensureChannel()

        viewModelScope.launch {
            preferencesRepository.ensureInitialized()
            footballRepository.refreshFromNetwork()
        }

        viewModelScope.launch {
            var cycle = 0
            while (isActive) {
                delay(5_000L)
                cycle += 1
                val current = uiState.value
                footballRepository.advanceLiveMatchClock(
                    followedClubIds = current.followedClubIds,
                    preferences = current.teamPreferences,
                )
                if (cycle % 5 == 0) {
                    footballRepository.refreshFromNetwork()
                }
            }
        }

        viewModelScope.launch {
            footballRepository.liveAlertTriggers.collect { trigger ->
                notifier.sendTeamAlert(
                    notificationId = trigger.clubId.hashCode() + (System.currentTimeMillis() % 1000).toInt(),
                    title = trigger.title,
                    body = trigger.message,
                )
                _snackbarEvents.tryEmit(trigger.title)
            }
        }
    }

    fun refreshScoresAndNews() {
        viewModelScope.launch {
            footballRepository.refreshFromNetwork()
        }
    }

    fun loadCompetitionDetails(competitionId: String) {
        viewModelScope.launch {
            footballRepository.loadCompetition(competitionId)
        }
    }

    fun toggleFollowClub(clubId: String) {
        viewModelScope.launch {
            val wasFollowed = uiState.value.followedClubIds.contains(clubId)
            preferencesRepository.toggleFollowClub(clubId)
            _snackbarEvents.tryEmit(
                if (wasFollowed) "Removed team alerts" else "Team alerts enabled"
            )
        }
    }

    fun updateTeamPreference(pref: TeamAlertPreference) {
        viewModelScope.launch {
            preferencesRepository.updateClubPreference(pref)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun onNotificationPermissionUpdated(granted: Boolean) {
        _hasPermission.value = granted || notifier.hasNotificationPermission()
        viewModelScope.launch {
            preferencesRepository.setNotificationsOptedIn(_hasPermission.value)
        }
        if (_hasPermission.value) {
            _snackbarEvents.tryEmit("Matchday push alerts enabled")
        }
    }

    fun sendTestAlert(club: Club) {
        val pref = uiState.value.teamPreferences[club.id] ?: TeamAlertPreference(club.id)
        val (badge, title, body) = when {
            pref.goalsEnabled -> Triple(
                "GOAL",
                "GOAL • ${club.name} Strike!",
                "74' ${club.name} find the bottom corner in a live matchday update.",
            )
            pref.kickoffFullTimeEnabled -> Triple(
                "KICK-OFF",
                "KICK-OFF • ${club.name}",
                "${club.name} match is underway. Live score updates active.",
            )
            pref.redCardsEnabled -> Triple(
                "CARD",
                "DISCIPLINE • ${club.name}",
                "Key booking alert triggered for ${club.name}.",
            )
            pref.lineupsEnabled -> Triple(
                "XI",
                "STARTING XI • ${club.name}",
                "Confirmed matchday starting lineup released for ${club.name}.",
            )
            else -> Triple(
                "NEWS",
                "CLUB WIRE • ${club.name}",
                "Breaking team update from ${club.name} training ground.",
            )
        }
        footballRepository.recordAndTriggerAlert(
            club = club,
            title = title,
            message = body,
            badge = badge,
        )
    }
}
