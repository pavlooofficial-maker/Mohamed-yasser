package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MatchdaySnapshot
import com.example.model.PlayerStat
import com.example.model.PlayerStatFilter
import com.example.ui.components.ClubBadge
import com.example.ui.components.PitchlineHeader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayersScreen(
    snapshot: MatchdaySnapshot,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(PlayerStatFilter.GOALS) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPlayer by remember { mutableStateOf<PlayerStat?>(null) }

    val rankedPlayers = remember(snapshot.playerStats, selectedFilter, searchQuery) {
        val filtered = if (searchQuery.isBlank()) {
            snapshot.playerStats
        } else {
            val q = searchQuery.trim()
            snapshot.playerStats.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.club.name.contains(q, ignoreCase = true) ||
                    it.position.contains(q, ignoreCase = true)
            }
        }
        when (selectedFilter) {
            PlayerStatFilter.GOALS -> filtered.sortedByDescending { it.goals }
            PlayerStatFilter.ASSISTS -> filtered.sortedByDescending { it.assists }
            PlayerStatFilter.XG -> filtered.sortedByDescending { it.expectedGoals }
            PlayerStatFilter.KEY_PASSES -> filtered.sortedByDescending { it.keyPasses }
            PlayerStatFilter.RATING -> filtered.sortedByDescending { it.rating }
        }
    }

    val topPlayer = rankedPlayers.firstOrNull()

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
                    title = "PLAYER ANALYTICS",
                    subtitle = "Season leaders, xG efficiency & performance radars",
                    syncSource = snapshot.syncSource,
                    isRefreshing = snapshot.isRefreshing,
                    onRefresh = onRefresh,
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search player, club, or position") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("player_search_input"),
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(PlayerStatFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = {
                                Text(filter.label, style = MaterialTheme.typography.labelLarge)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.testTag("stat_filter_${filter.name}"),
                        )
                    }
                }
            }

            if (topPlayer != null) {
                item {
                    LeaderSpotlightCard(
                        player = topPlayer,
                        filter = selectedFilter,
                        onClick = { selectedPlayer = topPlayer },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            itemsIndexed(rankedPlayers, key = { _, p -> p.id }) { index, player ->
                PlayerStatRowCard(
                    rank = index + 1,
                    player = player,
                    filter = selectedFilter,
                    onClick = { selectedPlayer = player },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }

    if (selectedPlayer != null) {
        val player = selectedPlayer!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedPlayer = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            PlayerProfileSheetContent(player = player)
        }
    }
}

@Composable
private fun LeaderSpotlightCard(
    player: PlayerStat,
    filter: PlayerStatFilter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("player_leader_spotlight"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_player_spotlight_1796647012955),
                contentDescription = stringResource(R.string.cd_player_spotlight),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.32f),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF0B1117).copy(alpha = 0.94f),
                                Color(0xFF0B1117).copy(alpha = 0.58f),
                            )
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(18.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "#1 ${filter.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ClubBadge(club = player.club, size = 22.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${player.club.name} • ${player.position} • ${player.appearances} apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB7C6D4),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = statDisplayValue(player, filter),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Avg ${"%.2f".format(player.rating)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerStatRowCard(
    rank: Int,
    player: PlayerStat,
    filter: PlayerStatFilter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("player_row_${player.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                text = rank.toString().padStart(2, '0'),
                style = MaterialTheme.typography.titleMedium,
                color = if (rank <= 3) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(30.dp),
            )
            ClubBadge(club = player.club, size = 34.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${player.club.shortName} • ${player.position} • ${player.goals}G ${player.assists}A",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = statDisplayValue(player, filter),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "xG ${"%.1f".format(player.expectedGoals)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlayerProfileSheetContent(player: PlayerStat) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            ClubBadge(club = player.club, size = 48.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${player.name} #${player.shirtNumber}",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "${player.club.name} • ${player.position} • ${player.nationality} (${player.age})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = "%.2f".format(player.rating),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        // 6-axis custom Canvas Radar Chart
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp),
            ) {
                Text(
                    text = "ATTRIBUTE RADAR",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                val axes = listOf(
                    "SHO ${player.shootingScore}" to player.shootingScore / 100f,
                    "PAS ${player.passingScore}" to player.passingScore / 100f,
                    "DRI ${player.dribblingScore}" to player.dribblingScore / 100f,
                    "FRM ${player.formScore}" to player.formScore / 100f,
                    "PHY ${player.physicalScore}" to player.physicalScore / 100f,
                    "DEF ${player.defendingScore}" to player.defendingScore / 100f,
                )
                PlayerRadarCanvas(
                    values = axes.map { it.second },
                    primaryColor = MaterialTheme.colorScheme.primary,
                    gridColor = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(180.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    axes.take(3).forEach { (label, _) ->
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    axes.drop(3).forEach { (label, _) ->
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        // Season Metric Grid
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            MetricTile("Goals", player.goals.toString(), Modifier.weight(1f))
            MetricTile("Assists", player.assists.toString(), Modifier.weight(1f))
            MetricTile("xG", "%.1f".format(player.expectedGoals), Modifier.weight(1f))
            MetricTile("Apps", player.appearances.toString(), Modifier.weight(1f))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            MetricTile("Key Pass", player.keyPasses.toString(), Modifier.weight(1f))
            MetricTile("On Target", player.shotsOnTarget.toString(), Modifier.weight(1f))
            MetricTile("Pass %", "${player.passAccuracy}%", Modifier.weight(1f))
            MetricTile("Minutes", player.minutesPlayed.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun PlayerRadarCanvas(
    values: List<Float>,
    primaryColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val count = values.size
        if (count < 3) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.44f
        val angleStep = (2.0 * PI) / count

        // Draw 3 concentric hexagonal rings
        listOf(0.35f, 0.68f, 1.0f).forEach { scale ->
            val ringPath = Path()
            for (i in 0 until count) {
                val angle = -PI / 2.0 + i * angleStep
                val x = center.x + (radius * scale * cos(angle)).toFloat()
                val y = center.y + (radius * scale * sin(angle)).toFloat()
                if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
            }
            ringPath.close()
            drawPath(ringPath, color = gridColor.copy(alpha = 0.5f), style = Stroke(width = 1.5f))
        }

        // Axes spokes
        for (i in 0 until count) {
            val angle = -PI / 2.0 + i * angleStep
            val end = Offset(
                center.x + (radius * cos(angle)).toFloat(),
                center.y + (radius * sin(angle)).toFloat(),
            )
            drawLine(color = gridColor.copy(alpha = 0.4f), start = center, end = end, strokeWidth = 1.5f)
        }

        // Data polygon
        val dataPath = Path()
        values.forEachIndexed { i, v ->
            val clamped = v.coerceIn(0.15f, 1f)
            val angle = -PI / 2.0 + i * angleStep
            val x = center.x + (radius * clamped * cos(angle)).toFloat()
            val y = center.y + (radius * clamped * sin(angle)).toFloat()
            if (i == 0) dataPath.moveTo(x, y) else dataPath.lineTo(x, y)
        }
        dataPath.close()
        drawPath(dataPath, color = primaryColor.copy(alpha = 0.28f))
        drawPath(dataPath, color = primaryColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small,
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun statDisplayValue(player: PlayerStat, filter: PlayerStatFilter): String = when (filter) {
    PlayerStatFilter.GOALS -> player.goals.toString()
    PlayerStatFilter.ASSISTS -> player.assists.toString()
    PlayerStatFilter.XG -> "%.1f".format(player.expectedGoals)
    PlayerStatFilter.KEY_PASSES -> player.keyPasses.toString()
    PlayerStatFilter.RATING -> "%.2f".format(player.rating)
}
