package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface TheSportsDbApi {
    @GET("search_all_leagues.php")
    suspend fun searchLeaguesByCountry(
        @Query("c") country: String,
        @Query("s") sport: String = "Soccer",
    ): SportsDbLeaguesResponse

    @GET("lookupleague.php")
    suspend fun lookupLeague(
        @Query("id") leagueId: String,
    ): SportsDbLeagueLookupResponse

    @GET("lookup_all_teams.php")
    suspend fun lookupAllTeams(
        @Query("id") leagueId: String,
    ): SportsDbTeamsResponse

    @GET("search_all_teams.php")
    suspend fun searchTeamsByCountry(
        @Query("c") country: String,
        @Query("s") sport: String = "Soccer",
    ): SportsDbTeamsResponse

    @GET("lookuptable.php")
    suspend fun lookupTable(
        @Query("l") leagueId: String,
        @Query("s") season: String,
    ): SportsDbTableResponse

    @GET("eventspastleague.php")
    suspend fun getPastEvents(
        @Query("id") leagueId: String,
    ): SportsDbEventsResponse

    @GET("eventsnextleague.php")
    suspend fun getNextEvents(
        @Query("id") leagueId: String,
    ): SportsDbEventsResponse

    companion object {
        private const val BASE_URL = "https://www.thesportsdb.com/api/v1/json/3/"

        fun create(): TheSportsDbApi {
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(7, TimeUnit.SECONDS)
                .readTimeout(9, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(TheSportsDbApi::class.java)
        }
    }
}

data class SportsDbLeaguesResponse(
    val countrys: List<SportsDbLeague>? = null,
)

data class SportsDbLeagueLookupResponse(
    val leagues: List<SportsDbLeague>? = null,
)

data class SportsDbLeague(
    val idLeague: String? = null,
    val strLeague: String? = null,
    val strLeagueAlternate: String? = null,
    val strCountry: String? = null,
    val strCurrentSeason: String? = null,
    val strBadge: String? = null,
    val strLogo: String? = null,
)

data class SportsDbTeamsResponse(
    val teams: List<SportsDbTeam>? = null,
)

data class SportsDbTeam(
    val idTeam: String? = null,
    val strTeam: String? = null,
    val strTeamShort: String? = null,
    val strAlternate: String? = null,
    val idLeague: String? = null,
    val strLeague: String? = null,
    val strTeamBadge: String? = null,
    val strBadge: String? = null,
    val strLogo: String? = null,
    val strColour1: String? = null,
    val strColour2: String? = null,
)

data class SportsDbTableResponse(
    val table: List<SportsDbTableRow>? = null,
)

data class SportsDbTableRow(
    val idStanding: String? = null,
    val intRank: String? = null,
    val idTeam: String? = null,
    val strTeam: String? = null,
    val strBadge: String? = null,
    val strTeamBadge: String? = null,
    val intPlayed: String? = null,
    val intWin: String? = null,
    val intDraw: String? = null,
    val intLoss: String? = null,
    val intGoalsFor: String? = null,
    val intGoalsAgainst: String? = null,
    val intPoints: String? = null,
    val strForm: String? = null,
    val strDescription: String? = null,
)

data class SportsDbEventsResponse(
    val events: List<SportsDbEvent>? = null,
)

data class SportsDbEvent(
    val idEvent: String? = null,
    val strEvent: String? = null,
    val strLeague: String? = null,
    val strHomeTeam: String? = null,
    val strAwayTeam: String? = null,
    val idHomeTeam: String? = null,
    val idAwayTeam: String? = null,
    val intHomeScore: String? = null,
    val intAwayScore: String? = null,
    val strHomeTeamBadge: String? = null,
    val strAwayTeamBadge: String? = null,
    val dateEvent: String? = null,
    val strTime: String? = null,
    val strVenue: String? = null,
    val strStatus: String? = null,
)
