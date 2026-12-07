package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FootballCatalog
import com.example.data.MatchdaySnapshot
import com.example.model.AlertFeedItem
import com.example.model.Club
import com.example.model.TeamAlertPreference
import com.example.model.ThemeMode
import com.example.ui.components.ClubBadge
import com.example.ui.components.PitchlineHeader

@Composable
fun AlertsScreen(
    snapshot: MatchdaySnapshot,
    followedClubIds: Set<String>,
    preferences: Map<String, TeamAlertPreference>,
    alertFeed: List<AlertFeedItem>,
    themeMode: ThemeMode,
    hasNotificationPermission: Boolean,
    onPermissionResult: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onToggleFollowClub: (String) -> Unit,
    onUpdatePreference: (TeamAlertPreference) -> Unit,
    onSendTestAlert: (Club) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var clubSearch by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onPermissionResult(granted)
    }

    val allClubs = remember(snapshot.clubsByLeague) {
        (snapshot.clubsByLeague.values.flatten() + FootballCatalog.allClubsList())
            .distinctBy { it.id }
            .sortedBy { it.name }
    }
    val availableToAdd = remember(allClubs, followedClubIds, clubSearch) {
        allClubs.filter { club ->
            val matchesQuery = clubSearch.isBlank() ||
                club.name.contains(clubSearch.trim(), ignoreCase = true) ||
                club.shortName.contains(clubSearch.trim(), ignoreCase = true)
            matchesQuery
        }
    }
    val followedClubs = remember(allClubs, followedClubIds) {
        allClubs.filter { followedClubIds.contains(it.id) }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            item {
                PitchlineHeader(
                    title = "TEAM ALERTS",
                    subtitle = "Customizable goals, lineups, cards & club notifications",
                    syncSource = snapshot.syncSource,
                    isRefreshing = snapshot.isRefreshing,
                    onRefresh = onRefresh,
                )
            }

            item {
                NotificationStatusCard(
                    hasPermission = hasNotificationPermission,
                    onRequestPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onPermissionResult(true)
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item {
                ThemeAppearanceCard(
                    selectedMode = themeMode,
                    onSelect = onThemeModeChange,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = "ADD OR FOLLOW CLUBS",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = clubSearch,
                        onValueChange = { clubSearch = it },
                        placeholder = { Text("Search clubs (Arsenal, Real Madrid, Bayern...)") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alerts_club_search"),
                    )
                }
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(availableToAdd, key = { it.id }) { club ->
                        val isFollowed = followedClubIds.contains(club.id)
                        FilterChip(
                            selected = isFollowed,
                            onClick = { onToggleFollowClub(club.id) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isFollowed) Icons.Filled.Check else Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(club.name, style = MaterialTheme.typography.labelLarge)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.testTag("club_pick_${club.id}"),
                        )
                    }
                }
            }

            item {
                Text(
                    text = "CUSTOMIZE FOLLOWED TEAM RULES (${followedClubs.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }

            if (followedClubs.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Text(
                            text = "Select any club above to customize goal, kick-off, red card, lineup, and breaking news alerts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(followedClubs, key = { it.id }) { club ->
                    val pref = preferences[club.id] ?: TeamAlertPreference(club.id)
                    TeamAlertCustomizerCard(
                        club = club,
                        pref = pref,
                        onUpdatePreference = onUpdatePreference,
                        onUnfollow = { onToggleFollowClub(club.id) },
                        onTestAlert = {
                            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onSendTestAlert(club)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            if (alertFeed.isNotEmpty()) {
                item {
                    Text(
                        text = "RECENT ALERT DISPATCHES",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    )
                }
                items(alertFeed, key = { it.id }) { item ->
                    AlertFeedCard(
                        item = item,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationStatusCard(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (hasPermission) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.NotificationsActive,
                contentDescription = null,
                tint = if (hasPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (hasPermission) R.string.notifications_active
                        else R.string.enable_notifications
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = if (hasPermission) {
                        "Instant score alerts are armed for your followed clubs."
                    } else {
                        "Allow notifications to receive real-time goals and match kick-offs."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!hasPermission) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("grant_notifications_button"),
                ) {
                    Text("Allow")
                }
            }
        }
    }
}

@Composable
private fun ThemeAppearanceCard(
    selectedMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = "DISPLAY THEME",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = selectedMode == mode,
                    onClick = { onSelect(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                    modifier = Modifier.testTag("theme_mode_${mode.name}"),
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamAlertCustomizerCard(
    club: Club,
    pref: TeamAlertPreference,
    onUpdatePreference: (TeamAlertPreference) -> Unit,
    onUnfollow: () -> Unit,
    onTestAlert: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("team_alert_card_${club.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ClubBadge(club = club, size = 36.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(club.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Custom notification triggers",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onUnfollow,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("unfollow_${club.id}"),
                ) {
                    Text("Unfollow")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(6.dp))

            AlertSwitchRow(
                label = "Goals & VAR Updates",
                checked = pref.goalsEnabled,
                onCheckedChange = { onUpdatePreference(pref.copy(goalsEnabled = it)) },
                tag = "switch_goals_${club.id}",
            )
            AlertSwitchRow(
                label = "Kick-Off & Full-Time",
                checked = pref.kickoffFullTimeEnabled,
                onCheckedChange = { onUpdatePreference(pref.copy(kickoffFullTimeEnabled = it)) },
                tag = "switch_ko_${club.id}",
            )
            AlertSwitchRow(
                label = "Red Cards & Penalties",
                checked = pref.redCardsEnabled,
                onCheckedChange = { onUpdatePreference(pref.copy(redCardsEnabled = it)) },
                tag = "switch_cards_${club.id}",
            )
            AlertSwitchRow(
                label = "Starting Lineups (60m prior)",
                checked = pref.lineupsEnabled,
                onCheckedChange = { onUpdatePreference(pref.copy(lineupsEnabled = it)) },
                tag = "switch_lineups_${club.id}",
            )
            AlertSwitchRow(
                label = "Breaking Club News",
                checked = pref.breakingNewsEnabled,
                onCheckedChange = { onUpdatePreference(pref.copy(breakingNewsEnabled = it)) },
                tag = "switch_news_${club.id}",
            )

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onTestAlert,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("test_alert_${club.id}"),
            ) {
                Text(stringResource(R.string.test_goal_alert))
            }
        }
    }
}

@Composable
private fun AlertSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun AlertFeedCard(
    item: AlertFeedItem,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(6.dp),
            ) {
                Text(
                    text = item.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = item.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = item.timestampLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
