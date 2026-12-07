package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.FootballCatalog
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.ArticleDetailScreen
import com.example.ui.screens.LeagueDetailScreen
import com.example.ui.screens.LeaguesScreen
import com.example.ui.screens.MatchDetailScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.PlayersScreen
import com.example.ui.screens.TournamentDetailScreen

object PitchlineRoutes {
    const val MATCHES = "matches"
    const val NEWS = "news"
    const val LEAGUES = "leagues"
    const val PLAYERS = "players"
    const val ALERTS = "alerts"
    const val MATCH_DETAIL = "match_detail/{matchId}"
    const val ARTICLE_DETAIL = "article_detail/{articleId}"
    const val LEAGUE_DETAIL = "league_detail/{competitionId}"
    const val TOURNAMENT_DETAIL = "tournament_detail/{competitionId}"

    fun matchDetail(matchId: String) = "match_detail/$matchId"
    fun articleDetail(articleId: String) = "article_detail/$articleId"
    fun leagueDetail(competitionId: String) = "league_detail/$competitionId"
    fun tournamentDetail(competitionId: String) = "tournament_detail/$competitionId"
}

private data class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val topDestinations = listOf(
    TopDestination(
        route = PitchlineRoutes.MATCHES,
        labelRes = R.string.nav_matches,
        selectedIcon = Icons.Filled.SportsSoccer,
        unselectedIcon = Icons.Outlined.SportsSoccer,
        testTag = "nav_matches",
    ),
    TopDestination(
        route = PitchlineRoutes.NEWS,
        labelRes = R.string.nav_news,
        selectedIcon = Icons.Filled.Newspaper,
        unselectedIcon = Icons.Outlined.Newspaper,
        testTag = "nav_news",
    ),
    TopDestination(
        route = PitchlineRoutes.LEAGUES,
        labelRes = R.string.nav_leagues,
        selectedIcon = Icons.Filled.EmojiEvents,
        unselectedIcon = Icons.Outlined.EmojiEvents,
        testTag = "nav_leagues",
    ),
    TopDestination(
        route = PitchlineRoutes.PLAYERS,
        labelRes = R.string.nav_players,
        selectedIcon = Icons.Filled.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_players",
    ),
    TopDestination(
        route = PitchlineRoutes.ALERTS,
        labelRes = R.string.nav_alerts,
        selectedIcon = Icons.Filled.Notifications,
        unselectedIcon = Icons.Outlined.Notifications,
        testTag = "nav_alerts",
    ),
)

@Composable
fun PitchlineApp(
    viewModel: PitchlineViewModel,
    uiState: PitchlineUiState,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopChrome = topDestinations.any { it.route == currentRoute }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = if (showTopChrome) {
                WindowInsets.statusBars
            } else {
                WindowInsets.safeDrawing
            },
            bottomBar = {
                if (showTopChrome && !useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        followedCount = uiState.followedClubIds.size,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopChrome && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        followedCount = uiState.followedClubIds.size,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = PitchlineRoutes.MATCHES,
                    ) {
                        composable(PitchlineRoutes.MATCHES) {
                            MatchesScreen(
                                snapshot = uiState.snapshot,
                                followedClubIds = uiState.followedClubIds,
                                onRefresh = viewModel::refreshScoresAndNews,
                                onMatchClick = { matchId ->
                                    navController.navigate(PitchlineRoutes.matchDetail(matchId))
                                },
                                onOpenCompetition = { comp ->
                                    if (comp.isTournament) {
                                        navController.navigate(PitchlineRoutes.tournamentDetail(comp.id))
                                    } else {
                                        navController.navigate(PitchlineRoutes.leagueDetail(comp.id))
                                    }
                                },
                                onToggleFollowClub = viewModel::toggleFollowClub,
                            )
                        }

                        composable(PitchlineRoutes.NEWS) {
                            NewsScreen(
                                snapshot = uiState.snapshot,
                                followedClubIds = uiState.followedClubIds,
                                onRefresh = viewModel::refreshScoresAndNews,
                                onArticleClick = { articleId ->
                                    navController.navigate(PitchlineRoutes.articleDetail(articleId))
                                },
                            )
                        }

                        composable(PitchlineRoutes.LEAGUES) {
                            LeaguesScreen(
                                snapshot = uiState.snapshot,
                                onRefresh = viewModel::refreshScoresAndNews,
                                onLeagueClick = { leagueId ->
                                    navController.navigate(PitchlineRoutes.leagueDetail(leagueId))
                                },
                                onTournamentClick = { tournamentId ->
                                    navController.navigate(PitchlineRoutes.tournamentDetail(tournamentId))
                                },
                            )
                        }

                        composable(PitchlineRoutes.PLAYERS) {
                            PlayersScreen(
                                snapshot = uiState.snapshot,
                                onRefresh = viewModel::refreshScoresAndNews,
                            )
                        }

                        composable(PitchlineRoutes.ALERTS) {
                            AlertsScreen(
                                snapshot = uiState.snapshot,
                                followedClubIds = uiState.followedClubIds,
                                preferences = uiState.teamPreferences,
                                alertFeed = uiState.alertFeed,
                                themeMode = uiState.themeMode,
                                hasNotificationPermission = uiState.hasNotificationPermission,
                                onPermissionResult = viewModel::onNotificationPermissionUpdated,
                                onRefresh = viewModel::refreshScoresAndNews,
                                onToggleFollowClub = viewModel::toggleFollowClub,
                                onUpdatePreference = viewModel::updateTeamPreference,
                                onSendTestAlert = viewModel::sendTestAlert,
                                onThemeModeChange = viewModel::setThemeMode,
                            )
                        }

                        composable(
                            route = PitchlineRoutes.MATCH_DETAIL,
                            arguments = listOf(navArgument("matchId") { type = NavType.StringType }),
                        ) { entry ->
                            val matchId = entry.arguments?.getString("matchId")
                            val match = uiState.snapshot.matches.find { it.id == matchId }
                            MatchDetailScreen(
                                match = match,
                                followedClubIds = uiState.followedClubIds,
                                onBack = { navController.popBackStack() },
                                onToggleFollowClub = viewModel::toggleFollowClub,
                            )
                        }

                        composable(
                            route = PitchlineRoutes.ARTICLE_DETAIL,
                            arguments = listOf(navArgument("articleId") { type = NavType.StringType }),
                        ) { entry ->
                            val articleId = entry.arguments?.getString("articleId")
                            val article = uiState.snapshot.news.find { it.id == articleId }
                            val isFollowed = article?.relatedClubId?.let {
                                uiState.followedClubIds.contains(it)
                            } ?: false
                            ArticleDetailScreen(
                                article = article,
                                isClubFollowed = isFollowed,
                                onBack = { navController.popBackStack() },
                                onToggleFollowClub = viewModel::toggleFollowClub,
                            )
                        }

                        composable(
                            route = PitchlineRoutes.LEAGUE_DETAIL,
                            arguments = listOf(navArgument("competitionId") { type = NavType.StringType }),
                        ) { entry ->
                            val compId = entry.arguments?.getString("competitionId").orEmpty()
                            val comp = FootballCatalog.competition(compId) ?: FootballCatalog.competitions.first()
                            LeagueDetailScreen(
                                competition = comp,
                                snapshot = uiState.snapshot,
                                followedClubIds = uiState.followedClubIds,
                                onBack = { navController.popBackStack() },
                                onRefresh = viewModel::refreshScoresAndNews,
                                onLoadCompetition = viewModel::loadCompetitionDetails,
                                onMatchClick = { matchId ->
                                    navController.navigate(PitchlineRoutes.matchDetail(matchId))
                                },
                                onArticleClick = { articleId ->
                                    navController.navigate(PitchlineRoutes.articleDetail(articleId))
                                },
                                onToggleFollowClub = viewModel::toggleFollowClub,
                            )
                        }

                        composable(
                            route = PitchlineRoutes.TOURNAMENT_DETAIL,
                            arguments = listOf(navArgument("competitionId") { type = NavType.StringType }),
                        ) { entry ->
                            val compId = entry.arguments?.getString("competitionId").orEmpty()
                            val comp = FootballCatalog.competition(compId) ?: FootballCatalog.competitions.first()
                            TournamentDetailScreen(
                                competition = comp,
                                snapshot = uiState.snapshot,
                                followedClubIds = uiState.followedClubIds,
                                onBack = { navController.popBackStack() },
                                onRefresh = viewModel::refreshScoresAndNews,
                                onLoadCompetition = viewModel::loadCompetitionDetails,
                                onMatchClick = { matchId ->
                                    navController.navigate(PitchlineRoutes.matchDetail(matchId))
                                },
                                onArticleClick = { articleId ->
                                    navController.navigate(PitchlineRoutes.articleDetail(articleId))
                                },
                                onToggleFollowClub = viewModel::toggleFollowClub,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationIcon(
    dest: TopDestination,
    selected: Boolean,
    followedCount: Int,
) {
    val iconVector = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest.route == PitchlineRoutes.ALERTS && followedCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ) {
                    Text(followedCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = stringResource(dest.labelRes),
            )
        }
    } else {
        Icon(
            imageVector = iconVector,
            contentDescription = stringResource(dest.labelRes),
        )
    }
}
