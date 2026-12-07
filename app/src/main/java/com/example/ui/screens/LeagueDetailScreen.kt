package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FootballCatalog
import com.example.data.MatchdaySnapshot
import com.example.model.Club
import com.example.model.Competition
import com.example.model.FormResult
import com.example.model.MatchStatus
import com.example.model.StandingRow
import com.example.model.StandingZone
import com.example.ui.components.ClubBadge
import com.example.ui.components.FollowBellButton
import com.example.ui.components.LeagueBadge
import com.example.ui.components.LivePulseBadge
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.CompetitionTheme
import com.example.ui.theme.DrawAmberColor
import com.example.ui.theme.EuropaZoneColor
import com.example.ui.theme.RelegationZoneColor
import com.example.ui.theme.UclZoneColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeagueDetailScreen(
    competition: Competition,
    snapshot: MatchdaySnapshot,
    followedClubIds: Set<String>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLoadCompetition: (String) -> Unit,
    onMatchClick: (String) -> Unit,
    onArticleClick: (String) -> Unit,
    onToggleFollowClub: (String) -> Unit,
) {
    LaunchedEffect(competition.id) {
        onLoadCompetition(competition.id)
    }
    val dynamicLogos = snapshot.competitionLogos[competition.id]
    val isLoading = snapshot.loadingCompetitionId == competition.id

    CompetitionTheme(competition = competition) {
        var selectedTab by remember { mutableIntStateOf(0) }
        val tabs = listOf("Standings", "Matches", "Players", "News")

        val standings = snapshot.standingsByLeague[competition.id].orEmpty()
        val leagueMatches = remember(snapshot.matches, competition.id) {
            snapshot.matches.filter { it.competitionId == competition.id }
        }
        val leagueClubs = remember(standings, snapshot.clubsByLeague, competition.id) {
            val fromSnapshot = snapshot.clubsByLeague[competition.id].orEmpty()
            val fromTable = standings.map { it.club }
            val fromCatalog = FootballCatalog.clubs.values.filter { it.leagueId == competition.id }
            (fromSnapshot + fromTable + fromCatalog).distinctBy { it.id }
        }
        val leagueClubIds = remember(leagueClubs) {
            leagueClubs.map { it.id }.toSet()
        }
        val leaguePlayers = remember(snapshot.playerStats, leagueClubIds) {
            snapshot.playerStats
                .filter { leagueClubIds.contains(it.club.id) }
                .sortedByDescending { it.goals }
        }
        val leagueNews = remember(snapshot.news, leagueClubIds, competition.name) {
            snapshot.news.filter { article ->
                (article.relatedClubId != null && leagueClubIds.contains(article.relatedClubId)) ||
                    article.sourceName.contains(competition.name, ignoreCase = true)
            }.ifEmpty { snapshot.news.take(3) }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LeagueBadge(
                                competition = competition,
                                size = 30.dp,
                                dynamicLogoPair = dynamicLogos,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = competition.name,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("league_detail_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(competition.heroTopHex).copy(alpha = 0.45f),
                    ),
                )
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { innerPadding ->
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                ) {
                    item {
                        LeagueHeroBanner(
                            competition = competition,
                            dynamicLogoPair = dynamicLogos,
                            clubCount = leagueClubs.size.coerceAtLeast(standings.size),
                            liveCount = leagueMatches.count {
                                it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME
                            },
                        )
                    }

                    if (isLoading) {
                        item {
                            LinearProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    item {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            tabs.forEachIndexed { index, label ->
                                SegmentedButton(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                                    modifier = Modifier.testTag("league_detail_tab_$index"),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    when (selectedTab) {
                        0 -> {
                            if (leagueClubs.isNotEmpty()) {
                                item {
                                    LeagueClubsStrip(
                                        clubs = leagueClubs,
                                        followedClubIds = followedClubIds,
                                        onToggleFollowClub = onToggleFollowClub,
                                    )
                                }
                            }
                            if (standings.isEmpty()) {
                                item {
                                    EmptyCompetitionPanel("Live standings for ${competition.name} sync automatically when matchdays are active.")
                                }
                            } else {
                                item {
                                    LeagueStandingsCard(rows = standings)
                                }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        if (competition.tier > 1) {
                                            ZoneLegendChip(UclZoneColor, "Promotion")
                                            ZoneLegendChip(DrawAmberColor, "Playoffs")
                                            ZoneLegendChip(RelegationZoneColor, "Relegation")
                                        } else {
                                            ZoneLegendChip(UclZoneColor, "Champions League")
                                            ZoneLegendChip(EuropaZoneColor, "Europa")
                                            ZoneLegendChip(RelegationZoneColor, "Relegation")
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (leagueMatches.isEmpty()) {
                                item {
                                    EmptyCompetitionPanel("No scheduled fixtures right now for ${competition.name}.")
                                }
                            } else {
                                items(leagueMatches, key = { it.id }) { match ->
                                    LeagueMatchRowCard(
                                        match = match,
                                        isHomeFollowed = followedClubIds.contains(match.homeClub.id),
                                        isAwayFollowed = followedClubIds.contains(match.awayClub.id),
                                        onClick = { onMatchClick(match.id) },
                                        onToggleFollowHome = { onToggleFollowClub(match.homeClub.id) },
                                        onToggleFollowAway = { onToggleFollowClub(match.awayClub.id) },
                                    )
                                }
                            }
                        }

                        2 -> {
                            if (leaguePlayers.isEmpty()) {
                                item {
                                    EmptyCompetitionPanel("Player statistics for ${competition.name} will update on matchday.")
                                }
                            } else {
                                itemsIndexed(leaguePlayers, key = { _, p -> p.id }) { idx, player ->
                                    Card(
                                        shape = MaterialTheme.shapes.medium,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(14.dp),
                                        ) {
                                            Text(
                                                text = "#${idx + 1}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.width(34.dp),
                                            )
                                            ClubBadge(club = player.club, size = 34.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(player.name, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "${player.club.name} • ${player.position} • ${player.assists} Assists",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = "${player.goals} G",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(
                                                    text = "Avg ${"%.2f".format(player.rating)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            items(leagueNews, key = { it.id }) { article ->
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onArticleClick(article.id) },
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "${article.category.label.uppercase()} • ${article.publishedAgo}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = article.title,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = article.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeagueHeroBanner(
    competition: Competition,
    dynamicLogoPair: Pair<String, String>?,
    clubCount: Int,
    liveCount: Int,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, Color(competition.primaryHex).copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = Color(competition.heroBottomHex)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(competition.heroTopHex),
                            Color(competition.heroBottomHex),
                        )
                    )
                )
                .padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                LeagueBadge(
                    competition = competition,
                    size = 64.dp,
                    dynamicLogoPair = dynamicLogoPair,
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = competition.country.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(competition.primaryHex),
                        )
                        if (competition.isTopFiveCountry && !competition.isTournament) {
                            Surface(
                                color = Color(competition.primaryHex).copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, Color(competition.primaryHex).copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = "TIER ${competition.tier}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(competition.primaryHex),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = competition.name,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                    )
                    Text(
                        text = competition.tagline.ifBlank { "$clubCount clubs tracked" },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD0DCE7),
                    )
                    if (liveCount > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LivePulseBadge(label = "$liveCount LIVE NOW")
                    }
                }
            }
        }
    }
}

@Composable
private fun LeagueStandingsCard(rows: List<StandingRow>) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("#", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
                Text("CLUB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("P", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
                Text("GD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(34.dp))
                Text("PTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.End, modifier = Modifier.width(34.dp))
                Text("FORM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(64.dp))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            rows.forEachIndexed { idx, row ->
                val zoneColor = when (row.zone) {
                    StandingZone.CHAMPIONS_LEAGUE -> MaterialTheme.colorScheme.primary
                    StandingZone.EUROPA_LEAGUE -> MaterialTheme.colorScheme.secondary
                    StandingZone.CONFERENCE_LEAGUE -> DrawAmberColor
                    StandingZone.PROMOTION -> UclZoneColor
                    StandingZone.PLAYOFF -> DrawAmberColor
                    StandingZone.RELEGATION -> RelegationZoneColor
                    StandingZone.MID_TABLE -> Color.Transparent
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(zoneColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(row.position.toString(), style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(18.dp))
                    ClubBadge(club = row.club, size = 26.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = row.club.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(row.played.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
                    val gd = if (row.goalDifference > 0) "+${row.goalDifference}" else row.goalDifference.toString()
                    Text(gd, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.width(34.dp))
                    Text(
                        text = row.points.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(34.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.End),
                        modifier = Modifier.width(64.dp),
                    ) {
                        row.form.takeLast(5).forEach { res ->
                            val dot = when (res) {
                                FormResult.WIN -> UclZoneColor
                                FormResult.DRAW -> DrawAmberColor
                                FormResult.LOSS -> RelegationZoneColor
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dot)
                            )
                        }
                    }
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LeagueMatchRowCard(
    match: com.example.model.FootballMatch,
    isHomeFollowed: Boolean,
    isAwayFollowed: Boolean,
    onClick: () -> Unit,
    onToggleFollowHome: () -> Unit,
    onToggleFollowAway: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${match.roundLabel} • ${match.venue}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (match.status == MatchStatus.LIVE || match.status == MatchStatus.HALFTIME) {
                    LivePulseBadge(match.minuteDisplay, match.status == MatchStatus.HALFTIME)
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = match.kickoffDisplay,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                ClubBadge(club = match.homeClub, size = 28.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(match.homeClub.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                FollowBellButton(isHomeFollowed, match.homeClub.name, onToggleFollowHome)
                Text(
                    text = if (match.status == MatchStatus.UPCOMING) "-" else match.homeScore.toString(),
                    fontFamily = BarlowCondensedFamily,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                ClubBadge(club = match.awayClub, size = 28.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(match.awayClub.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                FollowBellButton(isAwayFollowed, match.awayClub.name, onToggleFollowAway)
                Text(
                    text = if (match.status == MatchStatus.UPCOMING) "-" else match.awayScore.toString(),
                    fontFamily = BarlowCondensedFamily,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun LeagueClubsStrip(
    clubs: List<Club>,
    followedClubIds: Set<String>,
    onToggleFollowClub: (String) -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Text(
                text = "CLUBS (${clubs.size}) • TAP FOR ALERTS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(clubs, key = { it.id }) { club ->
                    val isFollowed = followedClubIds.contains(club.id)
                    Surface(
                        color = if (isFollowed) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isFollowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .width(86.dp)
                            .minimumInteractiveComponentSize()
                            .clickable { onToggleFollowClub(club.id) }
                            .testTag("league_club_chip_${club.id}"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        ) {
                            ClubBadge(club = club, size = 36.dp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = club.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isFollowed) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoneLegendChip(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyCompetitionPanel(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp),
        )
    }
}
