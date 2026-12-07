package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.FootballMatch
import com.example.model.MatchEvent
import com.example.model.MatchEventType
import com.example.model.MatchStatus
import com.example.model.PlayerMatchRating
import com.example.model.TeamSide
import com.example.ui.components.ClubBadge
import com.example.ui.components.FollowBellButton
import com.example.ui.components.LivePulseBadge
import com.example.ui.theme.DrawAmberColor
import com.example.ui.theme.LiveCrimson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailScreen(
    match: FootballMatch?,
    followedClubIds: Set<String>,
    onBack: () -> Unit,
    onToggleFollowClub: (String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Timeline", "Stats", "Lineups")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = match?.competitionName ?: "Match Center",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("match_detail_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        if (match == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Text("Match details unavailable", style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
            ) {
                item {
                    MatchDetailHero(
                        match = match,
                        isHomeFollowed = followedClubIds.contains(match.homeClub.id),
                        isAwayFollowed = followedClubIds.contains(match.awayClub.id),
                        onToggleFollowHome = { onToggleFollowClub(match.homeClub.id) },
                        onToggleFollowAway = { onToggleFollowClub(match.awayClub.id) },
                    )
                }

                item {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        tabs.forEachIndexed { index, label ->
                            SegmentedButton(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                                modifier = Modifier.testTag("match_tab_$index"),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        if (match.events.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "Key match events (goals, bookings, substitutions) will appear live as play unfolds.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(18.dp),
                                    )
                                }
                            }
                        } else {
                            items(match.events, key = { it.id }) { event ->
                                MatchEventRow(event = event, match = match)
                            }
                        }
                    }

                    1 -> {
                        item {
                            MatchStatsPanel(match = match)
                        }
                    }

                    2 -> {
                        item {
                            LineupsPanel(match = match)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchDetailHero(
    match: FootballMatch,
    isHomeFollowed: Boolean,
    isAwayFollowed: Boolean,
    onToggleFollowHome: () -> Unit,
    onToggleFollowAway: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_stadium_1796647011328),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.24f),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0A1218).copy(alpha = 0.6f),
                                Color(0xFF0C151D).copy(alpha = 0.94f),
                            )
                        )
                    )
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = match.roundLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (match.status == MatchStatus.LIVE || match.status == MatchStatus.HALFTIME) {
                        LivePulseBadge(
                            label = match.minuteDisplay,
                            isHalftime = match.status == MatchStatus.HALFTIME,
                        )
                    } else {
                        Text(
                            text = match.kickoffDisplay,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFB7C5D2),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                    ) {
                        ClubBadge(club = match.homeClub, size = 54.dp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = match.homeClub.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        FollowBellButton(
                            isFollowed = isHomeFollowed,
                            clubName = match.homeClub.name,
                            onClick = onToggleFollowHome,
                        )
                    }

                    Text(
                        text = if (match.status == MatchStatus.UPCOMING) "VS"
                        else "${match.homeScore}  -  ${match.awayScore}",
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                    ) {
                        ClubBadge(club = match.awayClub, size = 54.dp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = match.awayClub.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        FollowBellButton(
                            isFollowed = isAwayFollowed,
                            clubName = match.awayClub.name,
                            onClick = onToggleFollowAway,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = match.venue,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA0B1C0),
                )
            }
        }
    }
}

@Composable
private fun MatchEventRow(
    event: MatchEvent,
    match: FootballMatch,
) {
    val isHome = event.side == TeamSide.HOME
    val teamName = if (isHome) match.homeClub.shortName else match.awayClub.shortName
    val iconColor = when (event.type) {
        MatchEventType.GOAL, MatchEventType.PENALTY, MatchEventType.OWN_GOAL -> MaterialTheme.colorScheme.primary
        MatchEventType.YELLOW_CARD -> DrawAmberColor
        MatchEventType.RED_CARD -> LiveCrimson
        else -> MaterialTheme.colorScheme.tertiary
    }

    Card(
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            Surface(
                color = iconColor.copy(alpha = 0.18f),
                shape = CircleShape,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (event.type) {
                            MatchEventType.SUBSTITUTION -> Icons.Filled.SwapHoriz
                            MatchEventType.YELLOW_CARD, MatchEventType.RED_CARD -> Icons.Filled.Warning
                            else -> Icons.Filled.SportsSoccer
                        },
                        contentDescription = event.type.name,
                        tint = iconColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${event.playerName} ($teamName)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (event.detail.isNotBlank()) {
                    Text(
                        text = event.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(6.dp),
            ) {
                Text(
                    text = event.minuteDisplay,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun MatchStatsPanel(match: FootballMatch) {
    val stats = match.stats
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            StatComparisonRow("Possession", "${stats.homePossession}%", "${stats.awayPossession}%", stats.homePossession.toFloat(), stats.awayPossession.toFloat())
            StatComparisonRow("Expected Goals (xG)", "%.2f".format(stats.homeXg), "%.2f".format(stats.awayXg), stats.homeXg.toFloat(), stats.awayXg.toFloat())
            StatComparisonRow("Total Shots", stats.homeShots.toString(), stats.awayShots.toString(), stats.homeShots.toFloat(), stats.awayShots.toFloat())
            StatComparisonRow("Shots on Target", stats.homeShotsOnTarget.toString(), stats.awayShotsOnTarget.toString(), stats.homeShotsOnTarget.toFloat(), stats.awayShotsOnTarget.toFloat())
            StatComparisonRow("Corners", stats.homeCorners.toString(), stats.awayCorners.toString(), stats.homeCorners.toFloat(), stats.awayCorners.toFloat())
            StatComparisonRow("Passes", stats.homePasses.toString(), stats.awayPasses.toString(), stats.homePasses.toFloat(), stats.awayPasses.toFloat())
        }
    }
}

@Composable
private fun StatComparisonRow(
    label: String,
    homeValue: String,
    awayValue: String,
    homeNum: Float,
    awayNum: Float,
) {
    val total = (homeNum + awayNum).coerceAtLeast(1f)
    val homeRatio = (homeNum / total).coerceIn(0.08f, 0.92f)
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(homeValue, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(awayValue, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(homeRatio)
                    .height(7.dp)
                    .clip(RoundedCornerShape(topStart = 999.dp, bottomStart = 999.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Box(
                modifier = Modifier
                    .weight(1f - homeRatio)
                    .height(7.dp)
                    .clip(RoundedCornerShape(topEnd = 999.dp, bottomEnd = 999.dp))
                    .background(MaterialTheme.colorScheme.secondary)
            )
        }
    }
}

@Composable
private fun LineupsPanel(match: FootballMatch) {
    if (match.homeLineup.isEmpty() && match.awayLineup.isEmpty()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Confirmed starting XIs and live player ratings are released 60 minutes prior to kick-off.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(18.dp),
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (match.homeLineup.isNotEmpty()) {
            LineupCard(clubName = match.homeClub.name, players = match.homeLineup)
        }
        if (match.awayLineup.isNotEmpty()) {
            LineupCard(clubName = match.awayClub.name, players = match.awayLineup)
        }
    }
}

@Composable
private fun LineupCard(
    clubName: String,
    players: List<PlayerMatchRating>,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Text(
                text = clubName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            players.forEach { player ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "#${player.number}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(34.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.playerName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        val meta = buildString {
                            append(player.position)
                            if (player.goals > 0) append(" • ${player.goals}G")
                            if (player.assists > 0) append(" • ${player.assists}A")
                            if (player.yellowCard) append(" • YC")
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val ratingBg = when {
                        player.rating >= 8.2 -> MaterialTheme.colorScheme.primaryContainer
                        player.rating >= 7.6 -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val ratingFg = when {
                        player.rating >= 8.2 -> MaterialTheme.colorScheme.onPrimaryContainer
                        player.rating >= 7.6 -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Surface(
                        color = ratingBg,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "%.1f".format(player.rating),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ratingFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
