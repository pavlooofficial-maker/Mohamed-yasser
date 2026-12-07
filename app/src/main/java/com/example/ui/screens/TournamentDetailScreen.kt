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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.alpha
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
import com.example.data.MatchdaySnapshot
import com.example.model.Club
import com.example.model.Competition
import com.example.model.MatchStatus
import com.example.model.TournamentStage
import com.example.model.TournamentTie
import com.example.ui.components.ClubBadge
import com.example.ui.components.FollowBellButton
import com.example.ui.components.LeagueBadge
import com.example.ui.components.LivePulseBadge
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.CompetitionTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentDetailScreen(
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
        val tabs = listOf("Bracket", "Matches", "Stars", "News")

        val ties = remember(snapshot.tournamentTies, competition.id) {
            snapshot.tournamentTies.filter { it.competitionId == competition.id }
        }
        val tournamentMatches = remember(snapshot.matches, competition.id) {
            snapshot.matches.filter { it.competitionId == competition.id }
        }
        val tournamentClubIds = remember(ties, tournamentMatches) {
            (ties.flatMap { listOf(it.homeClub.id, it.awayClub.id) } +
                tournamentMatches.flatMap { listOf(it.homeClub.id, it.awayClub.id) }).toSet()
        }
        val tournamentStars = remember(snapshot.playerStats, tournamentClubIds) {
            snapshot.playerStats
                .filter { tournamentClubIds.contains(it.club.id) }
                .sortedByDescending { it.rating }
        }
        val tournamentNews = remember(snapshot.news, tournamentClubIds, competition.id) {
            snapshot.news.filter { article ->
                (article.relatedClubId != null && tournamentClubIds.contains(article.relatedClubId)) ||
                    (competition.id == "uefa.champions" && article.category.name == "CHAMPIONS_LEAGUE")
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
                                .testTag("tournament_detail_back"),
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
                        containerColor = Color(competition.heroTopHex).copy(alpha = 0.5f),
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
                        TournamentHeroBanner(
                            competition = competition,
                            dynamicLogoPair = dynamicLogos,
                            liveTiesCount = tournamentMatches.count {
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
                                    modifier = Modifier.testTag("tournament_detail_tab_$index"),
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
                            if (ties.isEmpty() && tournamentMatches.isEmpty()) {
                                item {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "Knockout bracket ties and live tournament fixtures for ${competition.name} update when rounds are underway.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(18.dp),
                                        )
                                    }
                                }
                            } else {
                                TournamentStage.entries.sortedBy { it.order }.forEach { stage ->
                                    val stageTies = ties.filter { it.stage == stage }
                                    if (stageTies.isNotEmpty()) {
                                        item {
                                            Text(
                                                text = stage.label.uppercase(),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(top = 4.dp),
                                            )
                                        }
                                        items(stageTies, key = { it.id }) { tie ->
                                            BrandedTournamentTieCard(
                                                tie = tie,
                                                onClick = { tie.linkedMatchId?.let(onMatchClick) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            items(tournamentMatches, key = { it.id }) { match ->
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onMatchClick(match.id) },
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
                                            )
                                            if (match.status == MatchStatus.LIVE || match.status == MatchStatus.HALFTIME) {
                                                LivePulseBadge(match.minuteDisplay, match.status == MatchStatus.HALFTIME)
                                            } else {
                                                Text(
                                                    text = match.kickoffDisplay,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        TournamentMatchTeamLine(
                                            club = match.homeClub,
                                            score = if (match.status == MatchStatus.UPCOMING) "-" else match.homeScore.toString(),
                                            isFollowed = followedClubIds.contains(match.homeClub.id),
                                            onToggleFollow = { onToggleFollowClub(match.homeClub.id) },
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        TournamentMatchTeamLine(
                                            club = match.awayClub,
                                            score = if (match.status == MatchStatus.UPCOMING) "-" else match.awayScore.toString(),
                                            isFollowed = followedClubIds.contains(match.awayClub.id),
                                            onToggleFollow = { onToggleFollowClub(match.awayClub.id) },
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            itemsIndexed(tournamentStars, key = { _, p -> p.id }) { idx, player ->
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
                                                text = "${player.club.name} • ${player.goals}G ${player.assists}A",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Text(
                                                text = "%.2f".format(player.rating),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            items(tournamentNews, key = { it.id }) { article ->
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
                                            text = "${article.sourceName.uppercase()} • ${article.publishedAgo}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(article.title, style = MaterialTheme.typography.titleMedium)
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
private fun TournamentHeroBanner(
    competition: Competition,
    dynamicLogoPair: Pair<String, String>?,
    liveTiesCount: Int,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, Color(competition.primaryHex).copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = Color(competition.heroBottomHex)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_tactical_pitch_1796647012584),
                contentDescription = stringResource(R.string.cd_tactical_pitch),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.24f),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(competition.heroTopHex).copy(alpha = 0.92f),
                                Color(competition.heroBottomHex).copy(alpha = 0.88f),
                            )
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(18.dp),
            ) {
                LeagueBadge(
                    competition = competition,
                    size = 64.dp,
                    dynamicLogoPair = dynamicLogoPair,
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KNOCKOUT TOURNAMENT",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(competition.primaryHex),
                    )
                    Text(
                        text = competition.name,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                    )
                    Text(
                        text = competition.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD0DCE7),
                    )
                    if (liveTiesCount > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LivePulseBadge(label = "$liveTiesCount LIVE TIES")
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandedTournamentTieCard(
    tie: TournamentTie,
    onClick: () -> Unit,
) {
    val homeAgg = (tie.homeLeg1 ?: 0) + (tie.homeLeg2 ?: 0)
    val awayAgg = (tie.awayLeg1 ?: 0) + (tie.awayLeg2 ?: 0)
    val hasScores = tie.homeLeg1 != null && tie.awayLeg1 != null

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (tie.linkedMatchId != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag("tournament_tie_${tie.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(tie.stage.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = tie.statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            TieLine(tie.homeClub, tie.homeLeg1, tie.homeLeg2, if (hasScores) homeAgg else null, hasScores && homeAgg > awayAgg)
            Spacer(modifier = Modifier.height(6.dp))
            TieLine(tie.awayClub, tie.awayLeg1, tie.awayLeg2, if (hasScores) awayAgg else null, hasScores && awayAgg > homeAgg)
        }
    }
}

@Composable
private fun TieLine(
    club: Club,
    leg1: Int?,
    leg2: Int?,
    aggregate: Int?,
    isLeading: Boolean,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        ClubBadge(club = club, size = 28.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = club.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (isLeading) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        if (leg1 != null) {
            Text(leg1.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
        }
        if (leg2 != null) {
            Text(leg2.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
        }
        Surface(
            color = if (isLeading) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(6.dp),
        ) {
            Text(
                text = aggregate?.toString() ?: "-",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isLeading) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .width(30.dp)
                    .padding(vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun TournamentMatchTeamLine(
    club: Club,
    score: String,
    isFollowed: Boolean,
    onToggleFollow: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        ClubBadge(club = club, size = 28.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(club.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        FollowBellButton(isFollowed, club.name, onToggleFollow)
        Text(
            text = score,
            fontFamily = BarlowCondensedFamily,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
