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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FootballCatalog
import com.example.data.MatchdaySnapshot
import com.example.model.Competition
import com.example.model.MatchStatus
import com.example.model.WorldRegion
import com.example.ui.components.ClubBadge
import com.example.ui.components.LeagueBadge
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.PitchlineHeader

@Composable
fun LeaguesScreen(
    snapshot: MatchdaySnapshot,
    onRefresh: () -> Unit,
    onLeagueClick: (String) -> Unit,
    onTournamentClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf(WorldRegion.ALL) }

    val filteredCompetitions = remember(searchQuery, selectedRegion) {
        val q = searchQuery.trim()
        FootballCatalog.competitions.filter { comp ->
            val regionOk = when (selectedRegion) {
                WorldRegion.ALL -> true
                WorldRegion.TOURNAMENTS -> comp.isTournament
                WorldRegion.TOP5_PYRAMIDS -> !comp.isTournament && comp.isTopFiveCountry
                else -> !comp.isTournament && comp.region == selectedRegion
            }
            val queryOk = q.isBlank() ||
                comp.name.contains(q, ignoreCase = true) ||
                comp.country.contains(q, ignoreCase = true) ||
                comp.shortName.contains(q, ignoreCase = true)
            regionOk && queryOk
        }
    }

    val topFiveOrder = remember { listOf("England", "Spain", "Italy", "Germany", "France") }
    val tournaments = filteredCompetitions.filter { it.isTournament }
    val topFiveByCountry = remember(filteredCompetitions, selectedRegion) {
        if (selectedRegion == WorldRegion.TOP5_PYRAMIDS) {
            filteredCompetitions
                .filter { !it.isTournament && it.isTopFiveCountry }
                .sortedWith(compareBy({ topFiveOrder.indexOf(it.country).let { i -> if (i < 0) 99 else i } }, { it.tier }))
                .groupBy { it.country }
        } else {
            emptyMap()
        }
    }
    val leaguesByRegion = filteredCompetitions
        .filter { !it.isTournament }
        .groupBy { it.region }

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
                    title = "WORLD LEAGUES & CUPS",
                    subtitle = "${FootballCatalog.competitions.size} competitions • Top 5 pyramids & tournaments",
                    syncSource = snapshot.syncSource,
                    isRefreshing = snapshot.isRefreshing,
                    onRefresh = onRefresh,
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search any league, country, or cup...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("leagues_search_input"),
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(WorldRegion.entries) { region ->
                        FilterChip(
                            selected = selectedRegion == region,
                            onClick = { selectedRegion = region },
                            label = {
                                Text(region.label, style = MaterialTheme.typography.labelLarge)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.testTag("region_chip_${region.name}"),
                        )
                    }
                }
            }

            if (tournaments.isNotEmpty()) {
                item {
                    Text(
                        text = "INTERNATIONAL & CONTINENTAL TOURNAMENTS",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                items(tournaments, key = { it.id }) { comp ->
                    val matches = snapshot.matches.filter { it.competitionId == comp.id }
                    val ties = snapshot.tournamentTies.filter { it.competitionId == comp.id }
                    val liveCount = matches.count {
                        it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME
                    }
                    val previewClubs = (ties.flatMap { listOf(it.homeClub, it.awayClub) } +
                        matches.flatMap { listOf(it.homeClub, it.awayClub) })
                        .distinctBy { it.id }
                        .take(5)

                    BrandedCompetitionCard(
                        competition = comp,
                        dynamicLogoPair = snapshot.competitionLogos[comp.id],
                        badgeLabel = if (ties.isNotEmpty()) "${ties.size} knockout ties" else comp.tagline,
                        liveCount = liveCount,
                        previewClubs = previewClubs,
                        ctaLabel = "Open Tournament",
                        onClick = { onTournamentClick(comp.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            if (selectedRegion == WorldRegion.TOP5_PYRAMIDS) {
                topFiveByCountry.forEach { (country, divisions) ->
                    item {
                        Text(
                            text = "${country.uppercase()} PYRAMID (${divisions.size} DIVISIONS)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }

                    items(divisions, key = { it.id }) { comp ->
                        val standings = snapshot.standingsByLeague[comp.id].orEmpty()
                        val matches = snapshot.matches.filter { it.competitionId == comp.id }
                        val liveCount = matches.count {
                            it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME
                        }
                        val leader = standings.firstOrNull()
                        val leagueClubs = snapshot.clubsByLeague[comp.id].orEmpty()
                        val previewClubs = (standings.map { it.club } +
                            leagueClubs +
                            matches.flatMap { listOf(it.homeClub, it.awayClub) })
                            .distinctBy { it.id }
                            .take(5)

                        BrandedCompetitionCard(
                            competition = comp,
                            dynamicLogoPair = snapshot.competitionLogos[comp.id],
                            badgeLabel = when {
                                leader != null -> "1st: ${leader.club.name} (${leader.points} pts)"
                                matches.isNotEmpty() -> "${matches.size} live/recent fixtures"
                                else -> comp.tagline.ifBlank { comp.country }
                            },
                            liveCount = liveCount,
                            previewClubs = previewClubs,
                            ctaLabel = "Open Table",
                            onClick = { onLeagueClick(comp.id) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            } else {
                leaguesByRegion.forEach { (region, regionLeagues) ->
                    item {
                        Text(
                            text = "${region.label.uppercase()} LEAGUES",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }

                    items(regionLeagues, key = { it.id }) { comp ->
                        val standings = snapshot.standingsByLeague[comp.id].orEmpty()
                        val matches = snapshot.matches.filter { it.competitionId == comp.id }
                        val liveCount = matches.count {
                            it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME
                        }
                        val leader = standings.firstOrNull()
                        val leagueClubs = snapshot.clubsByLeague[comp.id].orEmpty()
                        val previewClubs = (standings.map { it.club } +
                            leagueClubs +
                            matches.flatMap { listOf(it.homeClub, it.awayClub) })
                            .distinctBy { it.id }
                            .take(5)

                        BrandedCompetitionCard(
                            competition = comp,
                            dynamicLogoPair = snapshot.competitionLogos[comp.id],
                            badgeLabel = when {
                                leader != null -> "1st: ${leader.club.name} (${leader.points} pts)"
                                matches.isNotEmpty() -> "${matches.size} live/recent fixtures"
                                else -> comp.tagline.ifBlank { comp.country }
                            },
                            liveCount = liveCount,
                            previewClubs = previewClubs,
                            ctaLabel = "Open League",
                            onClick = { onLeagueClick(comp.id) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandedCompetitionCard(
    competition: Competition,
    dynamicLogoPair: Pair<String, String>?,
    badgeLabel: String,
    liveCount: Int,
    previewClubs: List<com.example.model.Club>,
    ctaLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = Color(competition.primaryHex)
    val heroTop = Color(competition.heroTopHex)
    val heroBottom = Color(competition.heroBottomHex)

    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.48f)),
        colors = CardDefaults.cardColors(containerColor = heroBottom),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("competition_card_${competition.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(heroTop, heroBottom)
                    )
                )
                .padding(16.dp),
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LeagueBadge(
                        competition = competition,
                        size = 54.dp,
                        dynamicLogoPair = dynamicLogoPair,
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = competition.country.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = primary,
                            )
                            if (competition.isTopFiveCountry && !competition.isTournament) {
                                Surface(
                                    color = primary.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(4.dp),
                                ) {
                                    Text(
                                        text = "TIER ${competition.tier}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primary,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            if (liveCount > 0) {
                                LivePulseBadge(label = "$liveCount LIVE")
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = competition.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD0DCE7),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = ctaLabel,
                        tint = primary,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        previewClubs.forEach { club ->
                            ClubBadge(club = club, size = 26.dp)
                        }
                    }
                    Surface(
                        color = primary.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = ctaLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
