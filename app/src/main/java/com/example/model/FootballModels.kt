package com.example.model

enum class MatchStatus {
    LIVE,
    HALFTIME,
    UPCOMING,
    FINISHED,
}

enum class MatchEventType {
    GOAL,
    OWN_GOAL,
    PENALTY,
    YELLOW_CARD,
    RED_CARD,
    SUBSTITUTION,
    VAR,
}

enum class TeamSide {
    HOME,
    AWAY,
}

enum class NewsCategory(val label: String) {
    ALL("All"),
    TRANSFERS("Transfers"),
    TACTICAL("Tactical"),
    CHAMPIONS_LEAGUE("Champions League"),
    CLUB_NEWS("Club News"),
    INJURIES("Injuries"),
}

enum class StandingZone {
    CHAMPIONS_LEAGUE,
    EUROPA_LEAGUE,
    CONFERENCE_LEAGUE,
    PROMOTION,
    PLAYOFF,
    MID_TABLE,
    RELEGATION,
}

enum class FormResult {
    WIN,
    DRAW,
    LOSS,
}

enum class TournamentStage(val label: String, val order: Int) {
    QUARTER_FINAL("Quarter-Finals", 1),
    SEMI_FINAL("Semi-Finals", 2),
    FINAL("Final", 3),
}

enum class PlayerStatFilter(val label: String) {
    GOALS("Top Scorers"),
    ASSISTS("Assists"),
    XG("Expected Goals"),
    KEY_PASSES("Key Passes"),
    RATING("Rating"),
}

enum class SyncSource {
    LIVE_API,
    MATCHDAY_FEED,
}

enum class ThemeMode(val label: String) {
    DARK("Floodlit Dark"),
    LIGHT("Daylight"),
    SYSTEM("System"),
}

enum class WorldRegion(val label: String) {
    ALL("All"),
    TOP5_PYRAMIDS("Top 5 Divisions"),
    TOURNAMENTS("Tournaments"),
    EUROPE("Europe"),
    AMERICAS("Americas"),
    ASIA_OCEANIA("Asia & Oceania"),
    AFRICA("Africa"),
}

data class Competition(
    val id: String,
    val name: String,
    val shortName: String,
    val country: String,
    val accentHex: Long,
    val isTournament: Boolean = false,
    val region: WorldRegion = WorldRegion.EUROPE,
    val tier: Int = 1,
    val isTopFiveCountry: Boolean = false,
    val logoUrl: String = "",
    val darkLogoUrl: String = "",
    val primaryHex: Long = accentHex,
    val secondaryHex: Long = 0xFFF5C451,
    val surfaceHex: Long = 0xFF131B24,
    val heroTopHex: Long = 0xFF1C2936,
    val heroBottomHex: Long = 0xFF0C1218,
    val tagline: String = "",
)

data class Club(
    val id: String,
    val name: String,
    val shortName: String,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val leagueId: String,
    val logoUrl: String? = null,
)

data class MatchEvent(
    val id: String,
    val minuteDisplay: String,
    val type: MatchEventType,
    val side: TeamSide,
    val playerName: String,
    val detail: String = "",
)

data class MatchStats(
    val homePossession: Int,
    val awayPossession: Int,
    val homeShots: Int,
    val awayShots: Int,
    val homeShotsOnTarget: Int,
    val awayShotsOnTarget: Int,
    val homeXg: Double,
    val awayXg: Double,
    val homeCorners: Int,
    val awayCorners: Int,
    val homePasses: Int,
    val awayPasses: Int,
)

data class PlayerMatchRating(
    val playerName: String,
    val number: Int,
    val position: String,
    val rating: Double,
    val goals: Int = 0,
    val assists: Int = 0,
    val yellowCard: Boolean = false,
)

data class FootballMatch(
    val id: String,
    val competitionId: String,
    val competitionName: String,
    val roundLabel: String,
    val homeClub: Club,
    val awayClub: Club,
    val homeScore: Int,
    val awayScore: Int,
    val status: MatchStatus,
    val minuteDisplay: String,
    val liveMinute: Int = 0,
    val kickoffDisplay: String,
    val venue: String,
    val events: List<MatchEvent> = emptyList(),
    val stats: MatchStats,
    val homeLineup: List<PlayerMatchRating> = emptyList(),
    val awayLineup: List<PlayerMatchRating> = emptyList(),
    val isFromLiveApi: Boolean = false,
)

data class NewsArticle(
    val id: String,
    val title: String,
    val summary: String,
    val bodyParagraphs: List<String>,
    val category: NewsCategory,
    val sourceName: String,
    val publishedAgo: String,
    val readMinutes: Int,
    val relatedClubId: String? = null,
    val relatedClubName: String? = null,
    val imageUrl: String? = null,
    val artStyle: NewsArtStyle = NewsArtStyle.STADIUM,
    val isBreaking: Boolean = false,
    val keyStatLabel: String? = null,
    val keyStatValue: String? = null,
)

enum class NewsArtStyle {
    STADIUM,
    PITCH,
    PLAYER,
}

data class StandingRow(
    val position: Int,
    val club: Club,
    val played: Int,
    val won: Int,
    val drawn: Int,
    val lost: Int,
    val goalsFor: Int,
    val goalsAgainst: Int,
    val points: Int,
    val form: List<FormResult>,
    val zone: StandingZone,
) {
    val goalDifference: Int get() = goalsFor - goalsAgainst
}

data class TournamentTie(
    val id: String,
    val competitionId: String,
    val competitionName: String,
    val stage: TournamentStage,
    val homeClub: Club,
    val awayClub: Club,
    val homeLeg1: Int?,
    val awayLeg1: Int?,
    val homeLeg2: Int?,
    val awayLeg2: Int?,
    val statusLabel: String,
    val linkedMatchId: String? = null,
)

data class PlayerStat(
    val id: String,
    val name: String,
    val club: Club,
    val position: String,
    val nationality: String,
    val age: Int,
    val shirtNumber: Int,
    val appearances: Int,
    val minutesPlayed: Int,
    val goals: Int,
    val assists: Int,
    val expectedGoals: Double,
    val keyPasses: Int,
    val shotsOnTarget: Int,
    val passAccuracy: Int,
    val tacklesWon: Int,
    val rating: Double,
    val shootingScore: Int,
    val passingScore: Int,
    val dribblingScore: Int,
    val defendingScore: Int,
    val physicalScore: Int,
    val formScore: Int,
)

data class TeamAlertPreference(
    val clubId: String,
    val goalsEnabled: Boolean = true,
    val kickoffFullTimeEnabled: Boolean = true,
    val redCardsEnabled: Boolean = true,
    val lineupsEnabled: Boolean = false,
    val breakingNewsEnabled: Boolean = true,
)

data class AlertFeedItem(
    val id: String,
    val clubId: String,
    val clubName: String,
    val clubColorHex: Long,
    val title: String,
    val message: String,
    val timestampLabel: String,
    val badge: String,
)
