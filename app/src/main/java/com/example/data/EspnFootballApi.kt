package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface EspnFootballApi {
    @GET("apis/site/v2/sports/soccer/{league}/scoreboard")
    suspend fun getScoreboard(@Path("league") league: String): EspnScoreboardResponse

    @GET("apis/site/v2/sports/soccer/{league}/news")
    suspend fun getNews(@Path("league") league: String): EspnNewsResponse

    @GET("apis/v2/sports/soccer/{league}/standings")
    suspend fun getStandings(@Path("league") league: String): EspnStandingsResponse

    @GET
    suspend fun getCoreLeagueMeta(@Url url: String): EspnLeagueHeader

    companion object {
        private const val BASE_URL = "https://site.api.espn.com/"

        fun create(): EspnFootballApi {
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(EspnFootballApi::class.java)
        }
    }
}

data class EspnScoreboardResponse(
    val events: List<EspnEvent>? = null,
    val leagues: List<EspnLeagueHeader>? = null,
)

data class EspnLeagueHeader(
    val id: String? = null,
    val name: String? = null,
    val abbreviation: String? = null,
    val logos: List<EspnLogo>? = null,
)

data class EspnLogo(
    val href: String? = null,
    val rel: List<String>? = null,
)

data class EspnEvent(
    val id: String? = null,
    val name: String? = null,
    val shortName: String? = null,
    val date: String? = null,
    val competitions: List<EspnCompetition>? = null,
    val status: EspnStatus? = null,
)

data class EspnCompetition(
    val id: String? = null,
    val venue: EspnVenue? = null,
    val competitors: List<EspnCompetitor>? = null,
    val status: EspnStatus? = null,
    val details: List<EspnDetail>? = null,
)

data class EspnVenue(
    val fullName: String? = null,
)

data class EspnCompetitor(
    val id: String? = null,
    val homeAway: String? = null,
    val score: String? = null,
    val team: EspnTeam? = null,
    val statistics: List<EspnStatistic>? = null,
)

data class EspnTeam(
    val id: String? = null,
    val name: String? = null,
    val displayName: String? = null,
    val shortDisplayName: String? = null,
    val abbreviation: String? = null,
    val color: String? = null,
    val alternateColor: String? = null,
    val logo: String? = null,
)

data class EspnStatistic(
    val name: String? = null,
    val displayValue: String? = null,
)

data class EspnDetail(
    val type: EspnDetailType? = null,
    val clock: EspnClock? = null,
    val team: EspnTeamRef? = null,
    val scoringPlay: Boolean? = null,
    val redCard: Boolean? = null,
    val yellowCard: Boolean? = null,
    val penaltyKick: Boolean? = null,
    val ownGoal: Boolean? = null,
    val athletesInvolved: List<EspnAthlete>? = null,
)

data class EspnDetailType(
    val text: String? = null,
)

data class EspnClock(
    val displayValue: String? = null,
)

data class EspnTeamRef(
    val id: String? = null,
)

data class EspnAthlete(
    val displayName: String? = null,
    val shortName: String? = null,
)

data class EspnStatus(
    val displayClock: String? = null,
    val type: EspnStatusType? = null,
)

data class EspnStatusType(
    val name: String? = null,
    val state: String? = null,
    val completed: Boolean? = null,
    val shortDetail: String? = null,
)

data class EspnNewsResponse(
    val articles: List<EspnArticle>? = null,
)

data class EspnArticle(
    val headline: String? = null,
    val description: String? = null,
    val published: String? = null,
    val type: String? = null,
    val images: List<EspnImage>? = null,
    val categories: List<EspnArticleCategory>? = null,
)

data class EspnImage(
    val url: String? = null,
)

data class EspnArticleCategory(
    val description: String? = null,
    val type: String? = null,
)

data class EspnStandingsResponse(
    val children: List<EspnStandingChild>? = null,
)

data class EspnStandingChild(
    val name: String? = null,
    val standings: EspnStandingsData? = null,
)

data class EspnStandingsData(
    val entries: List<EspnStandingEntry>? = null,
)

data class EspnStandingEntry(
    val team: EspnTeam? = null,
    val stats: List<EspnStandingStat>? = null,
    @Json(name = "note") val note: EspnStandingNote? = null,
)

data class EspnStandingStat(
    val name: String? = null,
    val value: Double? = null,
    val displayValue: String? = null,
)

data class EspnStandingNote(
    val color: String? = null,
    val description: String? = null,
)
