package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.Club
import com.example.model.Competition
import com.example.model.SyncSource
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.LiveCrimson

@Composable
fun ClubBadge(
    club: Club,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val primary = Color(club.primaryColorHex)
    val accent = Color(club.accentColorHex)
    val context = LocalContext.current

    if (!club.logoUrl.isNullOrBlank()) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(club.logoUrl)
                .crossfade(true)
                .build(),
            contentDescription = "${club.name} crest",
            contentScale = ContentScale.Fit,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.92f))
                .border(1.dp, primary.copy(alpha = 0.45f), CircleShape)
                .padding((size.value * 0.1f).dp),
            loading = {
                FallbackClubCrest(club.shortName, primary, accent, size)
            },
            error = {
                FallbackClubCrest(club.shortName, primary, accent, size)
            },
        )
    } else {
        FallbackClubCrest(club.shortName, primary, accent, size, modifier)
    }
}

@Composable
fun LeagueBadge(
    competition: Competition,
    size: Dp = 36.dp,
    onLightPlate: Boolean = true,
    dynamicLogoPair: Pair<String, String>? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val logo = if (onLightPlate) {
        dynamicLogoPair?.first?.ifBlank { null }
            ?: competition.logoUrl.ifBlank { competition.darkLogoUrl }
    } else {
        dynamicLogoPair?.second?.ifBlank { null }
            ?: competition.darkLogoUrl.ifBlank { competition.logoUrl }
    }
    val plateColor = if (onLightPlate) {
        Color.White.copy(alpha = 0.94f)
    } else {
        Color(competition.heroTopHex).copy(alpha = 0.85f)
    }
    val brandPrimary = Color(competition.primaryHex)

    if (logo.isNotBlank()) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(logo)
                .crossfade(true)
                .build(),
            contentDescription = "${competition.name} logo",
            contentScale = ContentScale.Fit,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape((size.value * 0.26f).dp))
                .background(plateColor)
                .border(1.dp, brandPrimary.copy(alpha = 0.55f), RoundedCornerShape((size.value * 0.26f).dp))
                .padding((size.value * 0.12f).dp),
            loading = {
                FallbackLeagueMonogram(competition, size)
            },
            error = {
                FallbackLeagueMonogram(competition, size)
            },
        )
    } else {
        FallbackLeagueMonogram(competition, size, modifier)
    }
}

@Composable
private fun FallbackLeagueMonogram(
    competition: Competition,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val bg = Color(competition.heroTopHex)
    val fg = Color(competition.primaryHex)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape((size.value * 0.26f).dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.6f), RoundedCornerShape((size.value * 0.26f).dp)),
    ) {
        Text(
            text = competition.shortName.take(3),
            fontFamily = BarlowCondensedFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.30f).sp,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
private fun FallbackClubCrest(
    shortName: String,
    primary: Color,
    accent: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.92f),
                        primary.copy(alpha = 0.65f),
                    )
                )
            )
            .border(1.5.dp, accent.copy(alpha = 0.7f), CircleShape),
    ) {
        Text(
            text = shortName.take(3),
            fontFamily = BarlowCondensedFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.34f).sp,
            color = if (primary.luminance() > 0.65f) Color(0xFF111820) else Color.White,
            maxLines = 1,
        )
    }
}

@Composable
fun LivePulseBadge(
    label: String,
    isHalftime: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val badgeColor = if (isHalftime) {
        MaterialTheme.colorScheme.secondary
    } else {
        LiveCrimson
    }

    Surface(
        color = badgeColor.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            if (!isHalftime) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = badgeColor,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun PitchlineHeader(
    title: String,
    subtitle: String,
    syncSource: SyncSource,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    color = if (syncSource == SyncSource.LIVE_API) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (syncSource == SyncSource.LIVE_API) R.string.sync_live
                            else R.string.sync_cached
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (syncSource == SyncSource.LIVE_API) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(
            onClick = onRefresh,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("refresh_button"),
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun CompetitionFilterRow(
    competitions: List<Competition>,
    selectedCompetitionId: String?,
    onSelect: (String?) -> Unit,
    competitionLogos: Map<String, Pair<String, String>> = emptyMap(),
    modifier: Modifier = Modifier,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        item {
            FilterChip(
                selected = selectedCompetitionId == null,
                onClick = { onSelect(null) },
                label = {
                    Text(
                        text = stringResource(R.string.all_competitions),
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("comp_chip_all"),
            )
        }
        items(competitions, key = { it.id }) { comp ->
            val compPrimary = Color(comp.primaryHex)
            val compLabelColor = if (compPrimary.luminance() > 0.45f) Color(0xFF0A0F14) else Color.White
            FilterChip(
                selected = selectedCompetitionId == comp.id,
                onClick = { onSelect(if (selectedCompetitionId == comp.id) null else comp.id) },
                leadingIcon = {
                    LeagueBadge(
                        competition = comp,
                        size = 20.dp,
                        dynamicLogoPair = competitionLogos[comp.id],
                    )
                },
                label = {
                    Text(
                        text = comp.shortName,
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = compPrimary,
                    selectedLabelColor = compLabelColor,
                ),
                modifier = Modifier.testTag("comp_chip_${comp.id}"),
            )
        }
    }
}

@Composable
fun FollowBellButton(
    isFollowed: Boolean,
    clubName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("follow_bell_${clubName.lowercase().replace(" ", "_")}"),
    ) {
        Icon(
            imageVector = if (isFollowed) {
                Icons.Filled.NotificationsActive
            } else {
                Icons.Outlined.NotificationsNone
            },
            contentDescription = "${stringResource(R.string.cd_follow_team)} $clubName",
            tint = if (isFollowed) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
