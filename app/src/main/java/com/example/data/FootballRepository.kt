package com.example.data

import com.example.model.AlertFeedItem
import com.example.model.Club
import com.example.model.FootballMatch
import com.example.model.FormResult
import com.example.model.MatchEvent
import com.example.model.MatchEventType
import com.example.model.MatchStats
import com.example.model.MatchStatus
import com.example.model.NewsArtStyle
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.PlayerStat
import com.example.model.StandingRow
import com.example.model.StandingZone
import com.example.model.SyncSource
import com.example.model.TeamAlertPreference
import com.example.model.TeamSide
import com.example.model.TournamentTie
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

import java.text.Normalizer

data class MatchdaySnapshot(
    val matches: List<FootballMatch> = FootballCatalog.baselineMatches(),
    val news: List<NewsArticle> = FootballEditorialCatalog.baselineNews(),
    val standingsByLeague: Map<String, List<StandingRow>> = FootballEditorialCatalog.baselineStandings(),
    val clubsByLeague: Map<String, List<Club>> = FootballCatalog.clubs.values.groupBy { it.leagueId },
    val tournamentTies: List<TournamentTie> = FootballCatalog.tournamentTies(),
    val playerStats: List<PlayerStat> = FootballEditorialCatalog.playerStats(),
    val competitionLogos: Map<String, Pair<String, String>> = emptyMap(),
    val loadingCompetitionId: String? = null,
    val syncSource: SyncSource = SyncSource.MATCHDAY_FEED,
    val isRefreshing: Boolean = false,
    val lastSyncMillis: Long = System.currentTimeMillis(),
)

data class LiveAlertTrigger(
    val clubId: String,
    val clubName: String,
    val clubColorHex: Long,
    val title: String,
    val message: String,
    val badge: String,
    val requiresGoalRule: Boolean = true,
)

private data class SportsDbTarget(
    val compId: String,
    val country: String,
    val keywords: List<String>,
    val fallbackLeagueId: String? = null,
)

class FootballRepository(
    private val api: EspnFootballApi = EspnFootballApi.create(),
    private val sportsDbApi: TheSportsDbApi = TheSportsDbApi.create(),
) {
    private val _snapshot = MutableStateFlow(MatchdaySnapshot())
    val snapshot: StateFlow<MatchdaySnapshot> = _snapshot.asStateFlow()

    private val sportsDbTargets = listOf(
        SportsDbTarget("mar.1", "Morocco", listOf("botola", "moroccan championship", "pro")),
        SportsDbTarget("tur.1", "Turkey", listOf("super lig", "süper lig", "turkish"), fallbackLeagueId = "4339"),
        SportsDbTarget("egy.1", "Egypt", listOf("egyptian premier", "premier league")),
        SportsDbTarget("uae.1", "United Arab Emirates", listOf("uae pro", "arabian gulf", "adnoc"), fallbackLeagueId = "4489"),
        SportsDbTarget("kuw.1", "Kuwait", listOf("kuwait premier", "zain", "premier")),
    )
    private val sportsDbLeagueCache = mutableMapOf<String, SportsDbLeague>()
    private var sportsDbSyncedOnce = false

    private val _liveAlertTriggers = MutableSharedFlow<LiveAlertTrigger>(extraBufferCapacity = 16)
    val liveAlertTriggers: SharedFlow<LiveAlertTrigger> = _liveAlertTriggers.asSharedFlow()

    private val _alertFeed = MutableStateFlow<List<AlertFeedItem>>(
        listOf(
            AlertFeedItem(
                id = "af_1",
                clubId = "arsenal",
                clubName = "Arsenal",
                clubColorHex = 0xFFEF0107,
                title = "GOAL • Arsenal 2 - 1 Real Madrid",
                message = "63' Declan Rice curls in a direct free kick at Emirates Stadium.",
                timestampLabel = "5m ago",
                badge = "GOAL",
            ),
            AlertFeedItem(
                id = "af_2",
                clubId = "real_madrid",
                clubName = "Real Madrid",
                clubColorHex = 0xFFFEBE10,
                title = "GOAL • Arsenal 1 - 1 Real Madrid",
                message = "49' Kylian Mbappé finishes a rapid counter-attack.",
                timestampLabel = "19m ago",
                badge = "GOAL",
            ),
        )
    )
    val alertFeed: StateFlow<List<AlertFeedItem>> = _alertFeed.asStateFlow()

    private var tickCounter = 0

    suspend fun refreshFromNetwork() = withContext(Dispatchers.IO) {
        _snapshot.value = _snapshot.value.copy(isRefreshing = true)
        try {
            val leagues = listOf(
                "eng.1", "esp.1", "ita.1", "ger.1", "fra.1",
                "ned.1", "por.1", "usa.1", "mex.1", "bra.1", "arg.1", "ksa.1",
                "uefa.champions", "uefa.europa", "uefa.europa.conf", "conmebol.libertadores",
            )
            val standingsLeagues = listOf(
                // England Pyramid (5 divisions)
                "eng.1", "eng.2", "eng.3", "eng.4", "eng.5",
                // Spain Pyramid (2 divisions)
                "esp.1", "esp.2",
                // Italy Pyramid (2 divisions)
                "ita.1", "ita.2",
                // Germany Pyramid (3 divisions)
                "ger.1", "ger.2", "ger.3",
                // France Pyramid (2 divisions)
                "fra.1", "fra.2",
                // Global top leagues
                "ned.1", "por.1", "sco.1", "tur.1", "bel.1",
                "usa.1", "mex.1", "bra.1", "arg.1", "ksa.1", "aus.1",
                "mar.1", "egy.1", "uae.1", "kuw.1",
            )
            val coreLogoSlugs = listOf(
                "uefa.champions", "uefa.europa", "uefa.europa.conf",
                "conmebol.libertadores", "conmebol.sudamericana", "concacaf.champions",
                "fifa.world", "uefa.euro", "conmebol.america", "uefa.nations", "caf.nations",
                "eng.1", "eng.2", "eng.3", "eng.4", "eng.5",
                "esp.1", "esp.2", "ita.1", "ita.2", "ger.1", "ger.2", "ger.3", "fra.1", "fra.2",
                "tur.1", "mar.1", "egy.1", "uae.1", "kuw.1",
            )
            val discoveredLogos = mutableMapOf<String, Pair<String, String>>()
            val (liveMatches, liveNews, liveStandings) = coroutineScope {
                val scoreboardDeferred = leagues.map { leagueId ->
                    async {
                        runCatching { leagueId to api.getScoreboard(leagueId) }.getOrNull()
                    }
                }
                val newsDeferred = listOf("eng.1", "uefa.champions", "uefa.europa", "esp.1", "usa.1").map { leagueId ->
                    async {
                        runCatching { leagueId to api.getNews(leagueId) }.getOrNull()
                    }
                }
                val standingsDeferred = standingsLeagues.map { leagueId ->
                    async {
                        runCatching { leagueId to api.getStandings(leagueId) }.getOrNull()
                    }
                }
                val coreLogoDeferred = coreLogoSlugs.map { slug ->
                    async {
                        runCatching {
                            slug to api.getCoreLeagueMeta("https://sports.core.api.espn.com/v2/sports/soccer/leagues/$slug")
                        }.getOrNull()
                    }
                }

                val parsedMatches = scoreboardDeferred.mapNotNull { it.await() }
                    .flatMap { (leagueId, resp) ->
                        extractCompetitionLogos(resp)?.let { discoveredLogos[leagueId] = it }
                        mapEspnScoreboard(leagueId, resp)
                    }

                coreLogoDeferred.mapNotNull { it.await() }.forEach { (slug, meta) ->
                    extractLogosFromHeader(meta)?.let { discoveredLogos[slug] = it }
                }

                val parsedNews = newsDeferred.mapNotNull { it.await() }
                    .flatMap { (leagueId, resp) -> mapEspnNews(leagueId, resp) }
                    .distinctBy { it.title }

                val parsedStandings = standingsDeferred.mapNotNull { it.await() }
                    .mapNotNull { (leagueId, resp) ->
                        val rows = mapEspnStandings(leagueId, resp)
                        if (rows.isNotEmpty()) leagueId to rows else null
                    }
                    .toMap()

                Triple(parsedMatches, parsedNews, parsedStandings)
            }

            val current = _snapshot.value
            val mergedMatches = if (liveMatches.isNotEmpty()) {
                val liveIds = liveMatches.map { it.id }.toSet()
                val retainedLiveFixtures = current.matches.filter {
                    (it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME) &&
                        !liveIds.contains(it.id)
                }
                (liveMatches + retainedLiveFixtures).sortedBy { statusSortOrder(it.status) }
            } else {
                current.matches
            }

            val mergedNews = if (liveNews.isNotEmpty()) {
                (liveNews + FootballEditorialCatalog.baselineNews()).distinctBy { it.title }.take(20)
            } else {
                current.news
            }

            val mergedStandings = current.standingsByLeague.toMutableMap().apply {
                liveStandings.forEach { (leagueId, rows) ->
                    put(leagueId, rows)
                }
            }

            val mergedLogos = current.competitionLogos + discoveredLogos
            var updatedClubsByLeague = current.clubsByLeague
            var enrichedStandings = mergedStandings.toMap()
            var enrichedLogos = mergedLogos

            if (!sportsDbSyncedOnce) {
                sportsDbSyncedOnce = true
                val syncResult = runCatching { syncSportsDbTargets() }.getOrNull()
                if (syncResult != null) {
                    val (sdbLogos, sdbClubs) = syncResult
                    enrichedLogos = mergedLogos + sdbLogos
                    if (sdbClubs.isNotEmpty()) {
                        updatedClubsByLeague = mergeClubsMap(updatedClubsByLeague, sdbClubs)
                        enrichedStandings = enrichStandingsWithClubs(enrichedStandings, updatedClubsByLeague)
                    }
                }
            }

            val usedLiveApi = liveMatches.isNotEmpty() || liveNews.isNotEmpty() || liveStandings.isNotEmpty() || enrichedLogos.isNotEmpty()

            _snapshot.value = current.copy(
                matches = enrichMatchesWithClubs(mergedMatches, updatedClubsByLeague),
                news = mergedNews,
                standingsByLeague = enrichedStandings,
                clubsByLeague = updatedClubsByLeague,
                competitionLogos = enrichedLogos,
                syncSource = if (usedLiveApi) SyncSource.LIVE_API else SyncSource.MATCHDAY_FEED,
                isRefreshing = false,
                lastSyncMillis = System.currentTimeMillis(),
            )
        } catch (_: Exception) {
            _snapshot.value = _snapshot.value.copy(
                isRefreshing = false,
                syncSource = SyncSource.MATCHDAY_FEED,
            )
        }
    }

    suspend fun loadCompetition(competitionId: String) = withContext(Dispatchers.IO) {
        _snapshot.value = _snapshot.value.copy(loadingCompetitionId = competitionId)
        try {
            val (scoreboardResp, standingsResp, newsResp, coreMetaResp) = coroutineScope {
                val sb = async { runCatching { api.getScoreboard(competitionId) }.getOrNull() }
                val st = async { runCatching { api.getStandings(competitionId) }.getOrNull() }
                val nw = async { runCatching { api.getNews(competitionId) }.getOrNull() }
                val core = async {
                    runCatching {
                        api.getCoreLeagueMeta("https://sports.core.api.espn.com/v2/sports/soccer/leagues/$competitionId")
                    }.getOrNull()
                }
                listOf(sb.await(), st.await(), nw.await(), core.await())
            }
            val sbTyped = scoreboardResp as? EspnScoreboardResponse
            val stTyped = standingsResp as? EspnStandingsResponse
            val nwTyped = newsResp as? EspnNewsResponse
            val coreTyped = coreMetaResp as? EspnLeagueHeader

            val current = _snapshot.value
            val updatedLogos = current.competitionLogos.toMutableMap()
            sbTyped?.let { resp ->
                extractCompetitionLogos(resp)?.let { updatedLogos[competitionId] = it }
            }
            coreTyped?.let { meta ->
                extractLogosFromHeader(meta)?.let { updatedLogos[competitionId] = it }
            }

            var newMatches = sbTyped?.let { mapEspnScoreboard(competitionId, it) }.orEmpty()
            var newRows = stTyped?.let { mapEspnStandings(competitionId, it) }.orEmpty()
            var updatedClubsByLeague = current.clubsByLeague

            val sdbTarget = sportsDbTargets.find { it.compId == competitionId }
            if (sdbTarget != null) {
                val sdbBundle = runCatching { loadSportsDbCompetition(sdbTarget) }.getOrNull()
                if (sdbBundle != null) {
                    sdbBundle.logoPair?.let { updatedLogos[competitionId] = it }
                    if (sdbBundle.clubs.isNotEmpty()) {
                        updatedClubsByLeague = mergeClubsMap(
                            updatedClubsByLeague,
                            mapOf(competitionId to sdbBundle.clubs),
                        )
                    }
                    if (newRows.isEmpty() && sdbBundle.standings.isNotEmpty()) {
                        newRows = sdbBundle.standings
                    }
                    if (newMatches.isEmpty() && sdbBundle.matches.isNotEmpty()) {
                        newMatches = sdbBundle.matches
                    }
                }
            }

            val mergedMatches = if (newMatches.isNotEmpty()) {
                val withoutOld = current.matches.filterNot {
                    it.competitionId == competitionId && it.isFromLiveApi
                }
                val newIds = newMatches.map { it.id }.toSet()
                (newMatches + withoutOld.filterNot { newIds.contains(it.id) })
                    .sortedBy { statusSortOrder(it.status) }
            } else {
                current.matches
            }

            val mergedStandings = current.standingsByLeague.toMutableMap().apply {
                if (newRows.isNotEmpty()) put(competitionId, newRows)
            }
            val finalStandings = enrichStandingsWithClubs(mergedStandings, updatedClubsByLeague)

            val newArticles = nwTyped?.let { mapEspnNews(competitionId, it) }.orEmpty()
            val mergedNews = if (newArticles.isNotEmpty()) {
                (newArticles + current.news).distinctBy { it.title }.take(24)
            } else {
                current.news
            }

            val anyLive = newMatches.isNotEmpty() || newRows.isNotEmpty() || newArticles.isNotEmpty() ||
                updatedLogos.containsKey(competitionId)
            _snapshot.value = current.copy(
                matches = enrichMatchesWithClubs(mergedMatches, updatedClubsByLeague),
                standingsByLeague = finalStandings,
                clubsByLeague = updatedClubsByLeague,
                news = mergedNews,
                competitionLogos = updatedLogos,
                loadingCompetitionId = null,
                syncSource = if (anyLive) SyncSource.LIVE_API else current.syncSource,
                lastSyncMillis = System.currentTimeMillis(),
            )
        } catch (_: Exception) {
            _snapshot.value = _snapshot.value.copy(loadingCompetitionId = null)
        }
    }

    private fun extractCompetitionLogos(response: EspnScoreboardResponse): Pair<String, String>? {
        val header = response.leagues?.firstOrNull() ?: return null
        return extractLogosFromHeader(header)
    }

    private fun extractLogosFromHeader(header: EspnLeagueHeader): Pair<String, String>? {
        val logos = header.logos.orEmpty()
        if (logos.isEmpty()) return null
        val light = logos.firstOrNull { it.rel?.contains("dark") != true }?.href
            ?: logos.firstOrNull()?.href
            ?: return null
        val dark = logos.firstOrNull { it.rel?.contains("dark") == true }?.href ?: light
        return light to dark
    }

    fun advanceLiveMatchClock(
        followedClubIds: Set<String>,
        preferences: Map<String, TeamAlertPreference>,
    ) {
        tickCounter += 1
        val current = _snapshot.value
        var changed = false

        val updatedMatches = current.matches.map { match ->
            if (match.status == MatchStatus.LIVE && match.liveMinute in 1..89) {
                changed = true
                val nextMin = (match.liveMinute + 1).coerceAtMost(90)
                // Every 6 ticks (~30s), trigger an authentic matchday update on a live fixture
                if (tickCounter % 6 == 0 && match.id == "m_epl_liv_mci" && match.homeScore == 1 && match.awayScore == 1) {
                    val scorer = "M. Salah"
                    val updated = match.copy(
                        liveMinute = nextMin,
                        minuteDisplay = "${nextMin}'",
                        homeScore = 2,
                        events = match.events + MatchEvent(
                            id = "live_${nextMin}",
                            minuteDisplay = "${nextMin}'",
                            type = MatchEventType.GOAL,
                            side = TeamSide.HOME,
                            playerName = scorer,
                            detail = "Far-post volley",
                        ),
                    )
                    emitAlertIfFollowed(
                        club = match.homeClub,
                        followedClubIds = followedClubIds,
                        preferences = preferences,
                        title = "GOAL • ${match.homeClub.shortName} 2 - 1 ${match.awayClub.shortName}",
                        message = "${nextMin}' $scorer scores at ${match.venue}!",
                        badge = "GOAL",
                    )
                    updated
                } else {
                    match.copy(
                        liveMinute = nextMin,
                        minuteDisplay = "${nextMin}'",
                    )
                }
            } else {
                match
            }
        }

        if (changed) {
            _snapshot.value = current.copy(matches = updatedMatches)
        }
    }

    fun recordAndTriggerAlert(
        club: Club,
        title: String,
        message: String,
        badge: String,
    ) {
        val item = AlertFeedItem(
            id = "af_${System.currentTimeMillis()}",
            clubId = club.id,
            clubName = club.name,
            clubColorHex = club.primaryColorHex,
            title = title,
            message = message,
            timestampLabel = "Just now",
            badge = badge,
        )
        _alertFeed.value = listOf(item) + _alertFeed.value.take(19)
        _liveAlertTriggers.tryEmit(
            LiveAlertTrigger(
                clubId = club.id,
                clubName = club.name,
                clubColorHex = club.primaryColorHex,
                title = title,
                message = message,
                badge = badge,
                requiresGoalRule = false,
            )
        )
    }

    private fun emitAlertIfFollowed(
        club: Club,
        followedClubIds: Set<String>,
        preferences: Map<String, TeamAlertPreference>,
        title: String,
        message: String,
        badge: String,
    ) {
        if (!followedClubIds.contains(club.id)) return
        val pref = preferences[club.id] ?: TeamAlertPreference(club.id)
        if (!pref.goalsEnabled) return
        recordAndTriggerAlert(club, title, message, badge)
    }

    private fun mapEspnScoreboard(
        leagueId: String,
        response: EspnScoreboardResponse,
    ): List<FootballMatch> {
        val compName = FootballCatalog.competitions.find { it.id == leagueId }?.name
            ?: response.leagues?.firstOrNull()?.name
            ?: leagueId.uppercase()

        return response.events.orEmpty().take(8).mapNotNull { event ->
            val comp = event.competitions?.firstOrNull() ?: return@mapNotNull null
            val competitors = comp.competitors.orEmpty()
            val homeComp = competitors.find { it.homeAway == "home" } ?: competitors.getOrNull(0)
            val awayComp = competitors.find { it.homeAway == "away" } ?: competitors.getOrNull(1)
            if (homeComp == null || awayComp == null) return@mapNotNull null

            val homeClub = mapEspnTeam(homeComp.team, leagueId)
            val awayClub = mapEspnTeam(awayComp.team, leagueId)

            val statusObj = comp.status ?: event.status
            val state = statusObj?.type?.state?.lowercase()
            val shortDetail = statusObj?.type?.shortDetail.orEmpty()
            val matchStatus = when {
                state == "in" && shortDetail.contains("HT", ignoreCase = true) -> MatchStatus.HALFTIME
                state == "in" -> MatchStatus.LIVE
                state == "post" || statusObj?.type?.completed == true -> MatchStatus.FINISHED
                else -> MatchStatus.UPCOMING
            }

            val minuteStr = when (matchStatus) {
                MatchStatus.LIVE -> statusObj?.displayClock?.takeIf { it.isNotBlank() } ?: "LIVE"
                MatchStatus.HALFTIME -> "HT"
                MatchStatus.FINISHED -> "FT"
                MatchStatus.UPCOMING -> shortDetail.ifBlank { "Scheduled" }
            }

            val homePoss = findStatInt(homeComp.statistics, "possessionPct", 50)
            val awayPoss = (100 - homePoss).coerceIn(10, 90)
            val homeShots = findStatInt(homeComp.statistics, "totalShots", 8)
            val awayShots = findStatInt(awayComp.statistics, "totalShots", 7)
            val homeSot = findStatInt(homeComp.statistics, "shotsOnTarget", 3)
            val awaySot = findStatInt(awayComp.statistics, "shotsOnTarget", 2)

            val parsedEvents = comp.details.orEmpty().mapIndexedNotNull { idx, d ->
                val player = d.athletesInvolved?.firstOrNull()?.shortName
                    ?: d.athletesInvolved?.firstOrNull()?.displayName
                    ?: return@mapIndexedNotNull null
                val type = when {
                    d.redCard == true -> MatchEventType.RED_CARD
                    d.yellowCard == true -> MatchEventType.YELLOW_CARD
                    d.ownGoal == true -> MatchEventType.OWN_GOAL
                    d.penaltyKick == true -> MatchEventType.PENALTY
                    d.scoringPlay == true -> MatchEventType.GOAL
                    else -> MatchEventType.SUBSTITUTION
                }
                val side = if (d.team?.id == awayComp.team?.id) TeamSide.AWAY else TeamSide.HOME
                MatchEvent(
                    id = "espn_ev_${event.id}_$idx",
                    minuteDisplay = d.clock?.displayValue ?: "",
                    type = type,
                    side = side,
                    playerName = player,
                    detail = d.type?.text.orEmpty(),
                )
            }

            FootballMatch(
                id = "espn_${event.id ?: "${homeClub.shortName}_${awayClub.shortName}"}",
                competitionId = leagueId,
                competitionName = compName,
                roundLabel = compName,
                homeClub = homeClub,
                awayClub = awayClub,
                homeScore = homeComp.score?.toIntOrNull() ?: 0,
                awayScore = awayComp.score?.toIntOrNull() ?: 0,
                status = matchStatus,
                minuteDisplay = minuteStr,
                liveMinute = minuteStr.filter { it.isDigit() }.toIntOrNull() ?: 0,
                kickoffDisplay = shortDetail.ifBlank { minuteStr },
                venue = comp.venue?.fullName ?: "Stadium",
                events = parsedEvents,
                stats = MatchStats(
                    homePossession = homePoss,
                    awayPossession = awayPoss,
                    homeShots = homeShots,
                    awayShots = awayShots,
                    homeShotsOnTarget = homeSot,
                    awayShotsOnTarget = awaySot,
                    homeXg = (homeSot * 0.28 + 0.35),
                    awayXg = (awaySot * 0.28 + 0.30),
                    homeCorners = findStatInt(homeComp.statistics, "wonCorners", 4),
                    awayCorners = findStatInt(awayComp.statistics, "wonCorners", 3),
                    homePasses = 410,
                    awayPasses = 390,
                ),
                isFromLiveApi = true,
            )
        }
    }

    private fun mapEspnTeam(team: EspnTeam?, leagueId: String): Club {
        val rawName = team?.shortDisplayName ?: team?.displayName ?: team?.name ?: "Club"
        val normalizedId = rawName.lowercase().replace(" ", "_").replace("-", "_")
        val matched = FootballCatalog.clubs.values.find {
            it.name.equals(rawName, ignoreCase = true) ||
                rawName.contains(it.name, ignoreCase = true) ||
                it.shortName.equals(team?.abbreviation, ignoreCase = true)
        }
        val colorHex = parseColorHex(team?.color, matched?.primaryColorHex ?: 0xFF10E075)
        val altHex = parseColorHex(team?.alternateColor, matched?.accentColorHex ?: 0xFFFFFFFF)
        val fallbackCdnLogo = team?.id?.takeIf { it.isNotBlank() }?.let {
            "https://a.espncdn.com/i/teamlogos/soccer/500/$it.png"
        }
        return Club(
            id = matched?.id ?: normalizedId,
            name = rawName,
            shortName = team?.abbreviation?.take(4) ?: rawName.take(3).uppercase(),
            primaryColorHex = colorHex,
            accentColorHex = altHex,
            leagueId = leagueId,
            logoUrl = team?.logo?.takeIf { it.isNotBlank() } ?: matched?.logoUrl ?: fallbackCdnLogo,
        )
    }

    private fun mapEspnNews(leagueId: String, response: EspnNewsResponse): List<NewsArticle> {
        val compName = FootballCatalog.competitions.find { it.id == leagueId }?.name ?: "Football"
        return response.articles.orEmpty().take(4).mapIndexedNotNull { idx, article ->
            val title = article.headline?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            val summary = article.description?.takeIf { it.isNotBlank() } ?: title
            val category = when {
                leagueId == "uefa.champions" -> NewsCategory.CHAMPIONS_LEAGUE
                title.contains("transfer", ignoreCase = true) || title.contains("sign", ignoreCase = true) -> NewsCategory.TRANSFERS
                title.contains("injur", ignoreCase = true) -> NewsCategory.INJURIES
                else -> NewsCategory.CLUB_NEWS
            }
            val matchedClub = FootballCatalog.clubs.values.find {
                title.contains(it.name, ignoreCase = true)
            }
            NewsArticle(
                id = "espn_news_${leagueId}_$idx",
                title = title,
                summary = summary,
                bodyParagraphs = listOf(
                    summary,
                    "Reported via the $compName live wire. Follow your favorite clubs in Pitchline Alerts to receive instant breaking club updates and tactical matchday coverage."
                ),
                category = category,
                sourceName = "$compName Wire",
                publishedAgo = "Live",
                readMinutes = 3,
                relatedClubId = matchedClub?.id,
                relatedClubName = matchedClub?.name,
                imageUrl = article.images?.firstOrNull()?.url,
                artStyle = when (idx % 3) {
                    0 -> NewsArtStyle.STADIUM
                    1 -> NewsArtStyle.PITCH
                    else -> NewsArtStyle.PLAYER
                },
                isBreaking = idx == 0,
            )
        }
    }

    private fun mapEspnStandings(leagueId: String, response: EspnStandingsResponse): List<StandingRow> {
        val entries = response.children?.firstOrNull()?.standings?.entries.orEmpty()
        val comp = FootballCatalog.competition(leagueId)
        val isLowerTier = (comp?.tier ?: 1) > 1
        val totalTeams = entries.size.coerceAtLeast(18)
        return entries.take(24).mapIndexedNotNull { index, entry ->
            val club = mapEspnTeam(entry.team, leagueId)
            val statsMap = entry.stats.orEmpty().associateBy { it.name.orEmpty() }
            val rank = statsMap["rank"]?.value?.toInt() ?: (index + 1)
            val played = statsMap["gamesPlayed"]?.value?.toInt() ?: 0
            val won = statsMap["wins"]?.value?.toInt() ?: 0
            val drawn = statsMap["ties"]?.value?.toInt() ?: 0
            val lost = statsMap["losses"]?.value?.toInt() ?: 0
            val gf = statsMap["pointsFor"]?.value?.toInt() ?: 0
            val ga = statsMap["pointsAgainst"]?.value?.toInt() ?: 0
            val pts = statsMap["points"]?.value?.toInt() ?: 0
            val noteDesc = entry.note?.description.orEmpty().lowercase()
            val zone = when {
                noteDesc.contains("relegat") -> StandingZone.RELEGATION
                noteDesc.contains("playoff") || noteDesc.contains("play-off") -> StandingZone.PLAYOFF
                noteDesc.contains("promot") -> StandingZone.PROMOTION
                noteDesc.contains("champions") -> StandingZone.CHAMPIONS_LEAGUE
                noteDesc.contains("europa") -> StandingZone.EUROPA_LEAGUE
                noteDesc.contains("conference") -> StandingZone.CONFERENCE_LEAGUE
                isLowerTier && rank <= 2 -> StandingZone.PROMOTION
                isLowerTier && rank in 3..6 -> StandingZone.PLAYOFF
                isLowerTier && rank >= totalTeams - 2 -> StandingZone.RELEGATION
                !isLowerTier && rank <= 4 -> StandingZone.CHAMPIONS_LEAGUE
                !isLowerTier && rank == 5 -> StandingZone.EUROPA_LEAGUE
                !isLowerTier && rank == 6 -> StandingZone.CONFERENCE_LEAGUE
                !isLowerTier && rank >= totalTeams - 2 -> StandingZone.RELEGATION
                else -> StandingZone.MID_TABLE
            }
            StandingRow(
                position = rank,
                club = club,
                played = played,
                won = won,
                drawn = drawn,
                lost = lost,
                goalsFor = gf,
                goalsAgainst = ga,
                points = pts,
                form = listOf(FormResult.WIN, FormResult.DRAW, FormResult.WIN, FormResult.WIN, FormResult.LOSS),
                zone = zone,
            )
        }
    }

    private fun findStatInt(stats: List<EspnStatistic>?, name: String, fallback: Int): Int {
        val raw = stats?.find { it.name == name }?.displayValue ?: return fallback
        return raw.replace("%", "").toDoubleOrNull()?.toInt() ?: fallback
    }

    private fun parseColorHex(hex: String?, fallback: Long): Long {
        if (hex.isNullOrBlank()) return fallback
        val clean = hex.removePrefix("#")
        return runCatching {
            ("FF" + clean.padStart(6, '0').take(6)).toLong(16)
        }.getOrDefault(fallback)
    }

    private fun statusSortOrder(status: MatchStatus): Int = when (status) {
        MatchStatus.LIVE -> 0
        MatchStatus.HALFTIME -> 1
        MatchStatus.UPCOMING -> 2
        MatchStatus.FINISHED -> 3
    }

    private data class SportsDbLeagueBundle(
        val logoPair: Pair<String, String>?,
        val clubs: List<Club>,
        val standings: List<StandingRow>,
        val matches: List<FootballMatch>,
    )

    private suspend fun syncSportsDbTargets(): Pair<Map<String, Pair<String, String>>, Map<String, List<Club>>> =
        coroutineScope {
            val logos = mutableMapOf<String, Pair<String, String>>()
            val clubs = mutableMapOf<String, List<Club>>()

            val targetResults = sportsDbTargets.map { target ->
                async {
                    val league = resolveSportsDbLeague(target)
                    val logo = league?.let { extractSportsDbLogo(it) }
                    val teams = if (league?.idLeague != null) {
                        fetchSportsDbTeams(target, league.idLeague)
                    } else {
                        fetchSportsDbTeams(target, null)
                    }
                    Triple(target.compId, logo, teams)
                }
            }

            targetResults.forEach { deferred ->
                val (compId, logo, teams) = deferred.await()
                if (logo != null) logos[compId] = logo
                if (teams.isNotEmpty()) clubs[compId] = teams
            }

            logos to clubs
        }

    private suspend fun loadSportsDbCompetition(target: SportsDbTarget): SportsDbLeagueBundle = coroutineScope {
        val league = resolveSportsDbLeague(target)
        val leagueId = league?.idLeague ?: target.fallbackLeagueId
        val season = league?.strCurrentSeason?.takeIf { it.isNotBlank() } ?: "2025-2026"

        val teamsDeferred = async { fetchSportsDbTeams(target, leagueId) }
        val tableDeferred = async {
            if (leagueId != null) {
                runCatching { sportsDbApi.lookupTable(leagueId, season).table.orEmpty() }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
        }
        val pastDeferred = async {
            if (leagueId != null) {
                runCatching { sportsDbApi.getPastEvents(leagueId).events.orEmpty() }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
        }
        val nextDeferred = async {
            if (leagueId != null) {
                runCatching { sportsDbApi.getNextEvents(leagueId).events.orEmpty() }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
        }

        val clubs = teamsDeferred.await()
        val clubsByName = clubs.associateBy { normalizeName(it.name) }
        val tableRows = tableDeferred.await().take(20).mapIndexedNotNull { idx, row ->
            val teamName = row.strTeam?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            val badge = row.strTeamBadge?.takeIf { it.isNotBlank() }
                ?: row.strBadge?.takeIf { it.isNotBlank() }
                ?: clubsByName[normalizeName(teamName)]?.logoUrl
            val club = findOrCreateClub(target.compId, teamName, badge, clubsByName)
            val rank = row.intRank?.toIntOrNull() ?: (idx + 1)
            StandingRow(
                position = rank,
                club = club,
                played = row.intPlayed?.toIntOrNull() ?: 0,
                won = row.intWin?.toIntOrNull() ?: 0,
                drawn = row.intDraw?.toIntOrNull() ?: 0,
                lost = row.intLoss?.toIntOrNull() ?: 0,
                goalsFor = row.intGoalsFor?.toIntOrNull() ?: 0,
                goalsAgainst = row.intGoalsAgainst?.toIntOrNull() ?: 0,
                points = row.intPoints?.toIntOrNull() ?: 0,
                form = parseSportsDbForm(row.strForm),
                zone = when {
                    rank <= 2 -> StandingZone.CHAMPIONS_LEAGUE
                    rank == 3 -> StandingZone.CONFERENCE_LEAGUE
                    rank >= 15 -> StandingZone.RELEGATION
                    else -> StandingZone.MID_TABLE
                },
            )
        }

        val compName = FootballCatalog.competition(target.compId)?.name ?: league?.strLeague ?: target.compId
        val events = (nextDeferred.await().take(6) + pastDeferred.await().take(6)).mapNotNull { ev ->
            val homeName = ev.strHomeTeam?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val awayName = ev.strAwayTeam?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val homeClub = findOrCreateClub(target.compId, homeName, ev.strHomeTeamBadge, clubsByName)
            val awayClub = findOrCreateClub(target.compId, awayName, ev.strAwayTeamBadge, clubsByName)
            val hs = ev.intHomeScore?.toIntOrNull()
            val asScore = ev.intAwayScore?.toIntOrNull()
            val finished = hs != null && asScore != null
            FootballMatch(
                id = "sdb_${ev.idEvent ?: "${homeClub.id}_${awayClub.id}"}",
                competitionId = target.compId,
                competitionName = compName,
                roundLabel = ev.dateEvent ?: compName,
                homeClub = homeClub,
                awayClub = awayClub,
                homeScore = hs ?: 0,
                awayScore = asScore ?: 0,
                status = if (finished) MatchStatus.FINISHED else MatchStatus.UPCOMING,
                minuteDisplay = if (finished) "FT" else ev.strTime?.take(5) ?: "TBD",
                kickoffDisplay = listOfNotNull(ev.dateEvent, ev.strTime?.take(5)).joinToString(" • ").ifBlank { "Scheduled" },
                venue = ev.strVenue?.takeIf { it.isNotBlank() } ?: "Stadium",
                stats = MatchStats(50, 50, 0, 0, 0, 0, 0.0, 0.0, 0, 0, 0, 0),
                isFromLiveApi = true,
            )
        }

        SportsDbLeagueBundle(
            logoPair = league?.let { extractSportsDbLogo(it) },
            clubs = clubs,
            standings = tableRows,
            matches = events,
        )
    }

    private suspend fun resolveSportsDbLeague(target: SportsDbTarget): SportsDbLeague? {
        sportsDbLeagueCache[target.compId]?.let { return it }
        val byCountry = runCatching {
            sportsDbApi.searchLeaguesByCountry(target.country).countrys.orEmpty()
        }.getOrDefault(emptyList())

        val matched = byCountry.firstOrNull { league ->
            val title = "${league.strLeague.orEmpty()} ${league.strLeagueAlternate.orEmpty()}".lowercase()
            target.keywords.any { kw -> title.contains(kw) }
        } ?: byCountry.firstOrNull { !it.strBadge.isNullOrBlank() || !it.strLogo.isNullOrBlank() }
        ?: target.fallbackLeagueId?.let { id ->
            runCatching { sportsDbApi.lookupLeague(id).leagues?.firstOrNull() }.getOrNull()
        }

        if (matched != null) {
            sportsDbLeagueCache[target.compId] = matched
        }
        return matched
    }

    private suspend fun fetchSportsDbTeams(target: SportsDbTarget, leagueId: String?): List<Club> {
        val fromLeague = if (leagueId != null) {
            runCatching { sportsDbApi.lookupAllTeams(leagueId).teams.orEmpty() }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val rawTeams = fromLeague.ifEmpty {
            runCatching { sportsDbApi.searchTeamsByCountry(target.country).teams.orEmpty() }
                .getOrDefault(emptyList())
                .filter { team ->
                    val leagueTitle = team.strLeague.orEmpty().lowercase()
                    leagueId == null || team.idLeague == leagueId || target.keywords.any { leagueTitle.contains(it) }
                }
        }
        return rawTeams.mapNotNull { t ->
            val name = t.strTeam?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val badge = t.strTeamBadge?.takeIf { it.isNotBlank() }
                ?: t.strBadge?.takeIf { it.isNotBlank() }
                ?: t.strLogo?.takeIf { it.isNotBlank() }
            val existing = FootballCatalog.clubs.values.find {
                normalizeName(it.name) == normalizeName(name) ||
                    normalizeName(name).contains(normalizeName(it.name))
            }
            Club(
                id = existing?.id ?: "${target.compId}_${t.idTeam ?: normalizeName(name)}",
                name = name,
                shortName = t.strTeamShort?.takeIf { it.isNotBlank() }?.take(4)
                    ?: existing?.shortName
                    ?: name.take(3).uppercase(),
                primaryColorHex = parseColorHex(t.strColour1, existing?.primaryColorHex ?: 0xFF10E075),
                accentColorHex = parseColorHex(t.strColour2, existing?.accentColorHex ?: 0xFFFFFFFF),
                leagueId = target.compId,
                logoUrl = badge ?: existing?.logoUrl,
            )
        }
    }

    private fun extractSportsDbLogo(league: SportsDbLeague): Pair<String, String>? {
        val primary = league.strBadge?.takeIf { it.isNotBlank() }
            ?: league.strLogo?.takeIf { it.isNotBlank() }
            ?: return null
        val secondary = league.strLogo?.takeIf { it.isNotBlank() } ?: primary
        return primary to secondary
    }

    private fun findOrCreateClub(
        compId: String,
        teamName: String,
        logoUrl: String?,
        clubsByName: Map<String, Club>,
    ): Club {
        val norm = normalizeName(teamName)
        val matched = clubsByName[norm] ?: FootballCatalog.clubs.values.find {
            normalizeName(it.name) == norm || norm.contains(normalizeName(it.name))
        }
        return if (matched != null) {
            if (!logoUrl.isNullOrBlank()) matched.copy(logoUrl = logoUrl) else matched
        } else {
            Club(
                id = "${compId}_$norm",
                name = teamName,
                shortName = teamName.take(3).uppercase(),
                primaryColorHex = 0xFF10E075,
                accentColorHex = 0xFFFFFFFF,
                leagueId = compId,
                logoUrl = logoUrl,
            )
        }
    }

    private fun mergeClubsMap(
        existing: Map<String, List<Club>>,
        incoming: Map<String, List<Club>>,
    ): Map<String, List<Club>> {
        val merged = existing.toMutableMap()
        incoming.forEach { (leagueId, newClubs) ->
            val currentList = merged[leagueId].orEmpty()
            val incomingByNorm = newClubs.associateBy { normalizeName(it.name) }
            val updatedExisting = currentList.map { club ->
                val hit = incomingByNorm[normalizeName(club.name)]
                if (hit?.logoUrl != null) club.copy(logoUrl = hit.logoUrl) else club
            }
            val existingNorms = updatedExisting.map { normalizeName(it.name) }.toSet()
            val extraNew = newClubs.filter { !existingNorms.contains(normalizeName(it.name)) }
            merged[leagueId] = updatedExisting + extraNew
        }
        return merged
    }

    private fun enrichStandingsWithClubs(
        standings: Map<String, List<StandingRow>>,
        clubsByLeague: Map<String, List<Club>>,
    ): Map<String, List<StandingRow>> = standings.mapValues { (leagueId, rows) ->
        val leagueClubs = clubsByLeague[leagueId].orEmpty().associateBy { normalizeName(it.name) }
        if (leagueClubs.isEmpty()) return@mapValues rows
        rows.map { row ->
            val hit = leagueClubs[normalizeName(row.club.name)]
            if (hit?.logoUrl != null && row.club.logoUrl.isNullOrBlank()) {
                row.copy(club = row.club.copy(logoUrl = hit.logoUrl))
            } else {
                row
            }
        }
    }

    private fun enrichMatchesWithClubs(
        matches: List<FootballMatch>,
        clubsByLeague: Map<String, List<Club>>,
    ): List<FootballMatch> = matches.map { m ->
        val leagueClubs = clubsByLeague[m.competitionId].orEmpty().associateBy { normalizeName(it.name) }
        if (leagueClubs.isEmpty()) return@map m
        val homeHit = leagueClubs[normalizeName(m.homeClub.name)]
        val awayHit = leagueClubs[normalizeName(m.awayClub.name)]
        val newHome = if (homeHit?.logoUrl != null && m.homeClub.logoUrl.isNullOrBlank()) {
            m.homeClub.copy(logoUrl = homeHit.logoUrl)
        } else {
            m.homeClub
        }
        val newAway = if (awayHit?.logoUrl != null && m.awayClub.logoUrl.isNullOrBlank()) {
            m.awayClub.copy(logoUrl = awayHit.logoUrl)
        } else {
            m.awayClub
        }
        if (newHome !== m.homeClub || newAway !== m.awayClub) m.copy(homeClub = newHome, awayClub = newAway) else m
    }

    private fun normalizeName(raw: String): String {
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase()
            .replace("ı", "i")
            .replace(Regex("[^a-z0-9]"), "")
    }

    private fun parseSportsDbForm(raw: String?): List<FormResult> {
        if (raw.isNullOrBlank()) {
            return listOf(FormResult.WIN, FormResult.DRAW, FormResult.WIN, FormResult.WIN, FormResult.LOSS)
        }
        val parsed = raw.uppercase().mapNotNull {
            when (it) {
                'W' -> FormResult.WIN
                'D' -> FormResult.DRAW
                'L' -> FormResult.LOSS
                else -> null
            }
        }
        return parsed.ifEmpty { listOf(FormResult.WIN, FormResult.DRAW, FormResult.WIN) }
    }
}
