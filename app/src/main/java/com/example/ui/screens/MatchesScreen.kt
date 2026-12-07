package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FootballCatalog
import com.example.data.MatchdaySnapshot
import com.example.model.FootballMatch
import com.example.model.MatchEventType
import com.example.model.MatchStatus
import com.example.ui.components.ClubBadge
import com.example.ui.components.CompetitionFilterRow
import com.example.ui.components.FollowBellButton
import com.example.ui.components.LeagueBadge
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.PitchlineHeader
import com.example.ui.theme.BarlowCondensedFamily

@Composable
fun MatchesScreen(
    snapshot: MatchdaySnapshot,
    followedClubIds: Set<String>,
    onRefresh: () -> Unit,
    onMatchClick: (String) -> Unit,
    onOpenCompetition: (com.example.model.Competition) -> Unit,
    onToggleFollowClub: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCompetitionId by remember { mutableStateOf<String?>(null) }
    var followedOnly by remember { mutableStateOf(false) }

    val filteredMatches = remember(snapshot.matches, selectedCompetitionId, followedOnly, followedClubIds) {
        snapshot.matches.filter { match ->
            val compOk = selectedCompetitionId == null || match.competitionId == selectedCompetitionId
            val followOk = !followedOnly ||
                followedClubIds.contains(match.homeClub.id) ||
                followedClubIds.contains(match.awayClub.id)
            compOk && followOk
        }
    }

    val liveMatches = filteredMatches.filter {
        it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME
    }
    val upcomingMatches = filteredMatches.filter { it.status == MatchStatus.UPCOMING }
    val finishedMatches = filteredMatches.filter { it.status == MatchStatus.FINISHED }

    val featuredMatch = liveMatches.firstOrNull() ?: filteredMatches.firstOrNull()

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            item {
                PitchlineHeader(
                    title = "MATCHDAY CENTER",
                    subtitle = "${liveMatches.size} live • Real-time scores & match ticker",
                    syncSource = snapshot.syncSource,
                    isRefreshing = snapshot.isRefreshing,
                    onRefresh = onRefresh,
                )
            }

            if (featuredMatch != null && selectedCompetitionId == null && !followedOnly) {
                item {
                    FeaturedMatchHeroCard(
                        match = featuredMatch,
                        onClick = { onMatchClick(featuredMatch.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompetitionFilterRow(
                        competitions = FootballCatalog.competitions,
                        selectedCompetitionId = selectedCompetitionId,
                        onSelect = { selectedCompetitionId = it },
                        competitionLogos = snapshot.competitionLogos,
                    )
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = followedOnly,
                            onClick = { followedOnly = !followedOnly },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = "My Teams (${followedClubIds.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier.testTag("filter_followed_matches"),
                        )
                    }
                    val selectedComp = selectedCompetitionId?.let { FootballCatalog.competition(it) }
                    if (selectedComp != null) {
                        val compPrimary = Color(selectedComp.primaryHex)
                        Surface(
                            color = Color(selectedComp.heroTopHex).copy(alpha = 0.72f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, compPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { onOpenCompetition(selectedComp) }
                                .testTag("open_selected_comp_hub"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    LeagueBadge(
                                        competition = selectedComp,
                                        size = 30.dp,
                                        dynamicLogoPair = snapshot.competitionLogos[selectedComp.id],
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = selectedComp.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = if (selectedComp.isTournament) "Open Tournament Bracket & Hub" else "Open League Table & Hub",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = compPrimary,
                                        )
                                    }
                                }
                                Text(
                                    text = "OPEN →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = compPrimary,
                                )
                            }
                        }
                    }
                }
            }

            if (filteredMatches.isEmpty()) {
                item {
                    EmptyMatchesState(
                        onResetFilters = {
                            selectedCompetitionId = null
                            followedOnly = false
                        },
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }

            if (liveMatches.isNotEmpty()) {
                item {
                    SectionLabel(
                        title = stringResource(R.string.live_now),
                        accentColor = MaterialTheme.colorScheme.error,
                    )
                }
                items(liveMatches, key = { it.id }) { match ->
                    MatchScoreCard(
                        match = match,
                        dynamicLogoPair = snapshot.competitionLogos[match.competitionId],
                        isHomeFollowed = followedClubIds.contains(match.homeClub.id),
                        isAwayFollowed = followedClubIds.contains(match.awayClub.id),
                        onClick = { onMatchClick(match.id) },
                        onToggleFollowHome = { onToggleFollowClub(match.homeClub.id) },
                        onToggleFollowAway = { onToggleFollowClub(match.awayClub.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            if (upcomingMatches.isNotEmpty()) {
                item {
                    SectionLabel(
                        title = stringResource(R.string.upcoming_fixtures),
                        accentColor = MaterialTheme.colorScheme.tertiary,
                    )
                }
                items(upcomingMatches, key = { it.id }) { match ->
                    MatchScoreCard(
                        match = match,
                        dynamicLogoPair = snapshot.competitionLogos[match.competitionId],
                        isHomeFollowed = followedClubIds.contains(match.homeClub.id),
                        isAwayFollowed = followedClubIds.contains(match.awayClub.id),
                        onClick = { onMatchClick(match.id) },
                        onToggleFollowHome = { onToggleFollowClub(match.homeClub.id) },
                        onToggleFollowAway = { onToggleFollowClub(match.awayClub.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            if (finishedMatches.isNotEmpty()) {
                item {
                    SectionLabel(
                        title = stringResource(R.string.completed_fixtures),
                        accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(finishedMatches, key = { it.id }) { match ->
                    MatchScoreCard(
                        match = match,
                        dynamicLogoPair = snapshot.competitionLogos[match.competitionId],
                        isHomeFollowed = followedClubIds.contains(match.homeClub.id),
                        isAwayFollowed = followedClubIds.contains(match.awayClub.id),
                        onClick = { onMatchClick(match.id) },
                        onToggleFollowHome = { onToggleFollowClub(match.homeClub.id) },
                        onToggleFollowAway = { onToggleFollowClub(match.awayClub.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedMatchHeroCard(
    match: FootballMatch,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("featured_match_card"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_stadium_1796647011328),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.28f),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0A1218).copy(alpha = 0.55f),
                                Color(0xFF0B141B).copy(alpha = 0.92f),
                            )
                        )
                    )
            )
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "${match.competitionName.uppercase()} • ${match.roundLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (match.status == MatchStatus.LIVE || match.status == MatchStatus.HALFTIME) {
                        LivePulseBadge(
                            label = match.minuteDisplay,
                            isHalftime = match.status == MatchStatus.HALFTIME,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                    ) {
                        ClubBadge(club = match.homeClub, size = 48.dp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = match.homeClub.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Text(
                            text = "${match.homeScore}  :  ${match.awayScore}",
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                        )
                        Text(
                            text = match.venue,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB5C4D1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                    ) {
                        ClubBadge(club = match.awayClub, size = 48.dp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = match.awayClub.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (match.stats.homeShots + match.stats.awayShots > 0) {
                    Spacer(modifier = Modifier.height(14.dp))
                    val possFraction = (match.stats.homePossession / 100f).coerceIn(0.15f, 0.85f)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Possession ${match.stats.homePossession}% • ${"%.2f".format(match.stats.homeXg)} xG",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${"%.2f".format(match.stats.awayXg)} xG • ${match.stats.awayPossession}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { possFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchScoreCard(
    match: FootballMatch,
    dynamicLogoPair: Pair<String, String>?,
    isHomeFollowed: Boolean,
    isAwayFollowed: Boolean,
    onClick: () -> Unit,
    onToggleFollowHome: () -> Unit,
    onToggleFollowAway: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLive = match.status == MatchStatus.LIVE || match.status == MatchStatus.HALFTIME
    val goalEvents = match.events.filter {
        it.type == MatchEventType.GOAL || it.type == MatchEventType.PENALTY || it.type == MatchEventType.OWN_GOAL
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isLive) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("match_card_${match.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val matchComp = FootballCatalog.competition(match.competitionId)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (matchComp != null) {
                        LeagueBadge(
                            competition = matchComp,
                            size = 20.dp,
                            dynamicLogoPair = dynamicLogoPair,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = "${match.competitionName} • ${match.roundLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                when (match.status) {
                    MatchStatus.LIVE -> LivePulseBadge(label = match.minuteDisplay)
                    MatchStatus.HALFTIME -> LivePulseBadge(label = "HT", isHalftime = true)
                    MatchStatus.UPCOMING -> Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = match.kickoffDisplay,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    MatchStatus.FINISHED -> Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "FT",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Home row
            TeamScoreRow(
                club = match.homeClub,
                score = if (match.status == MatchStatus.UPCOMING) "-" else match.homeScore.toString(),
                isFollowed = isHomeFollowed,
                isWinner = match.status == MatchStatus.FINISHED && match.homeScore > match.awayScore,
                onToggleFollow = onToggleFollowHome,
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Away row
            TeamScoreRow(
                club = match.awayClub,
                score = if (match.status == MatchStatus.UPCOMING) "-" else match.awayScore.toString(),
                isFollowed = isAwayFollowed,
                isWinner = match.status == MatchStatus.FINISHED && match.awayScore > match.homeScore,
                onToggleFollow = onToggleFollowAway,
            )

            if (goalEvents.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                val goalSummary = goalEvents.joinToString("  •  ") {
                    "${it.playerName} ${it.minuteDisplay}"
                }
                Text(
                    text = goalSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TeamScoreRow(
    club: com.example.model.Club,
    score: String,
    isFollowed: Boolean,
    isWinner: Boolean,
    onToggleFollow: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        ClubBadge(club = club, size = 30.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = club.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        FollowBellButton(
            isFollowed = isFollowed,
            clubName = club.name,
            onClick = onToggleFollow,
        )
        Text(
            text = score,
            fontFamily = BarlowCondensedFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.headlineMedium,
            color = if (isWinner) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.width(34.dp),
        )
    }
}

@Composable
private fun SectionLabel(
    title: String,
    accentColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EmptyMatchesState(
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        Icon(
            imageVector = Icons.Filled.SportsSoccer,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "No fixtures match this filter",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Follow more clubs or switch competitions to see live scores and upcoming kick-offs.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(onClick = onResetFilters) {
            Text("Show All Matches")
        }
    }
}
