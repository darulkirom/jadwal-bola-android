package com.darulkirom.jadwalbola

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class TvChannel(val name: String, val logo: String?)

data class Match(
    val id: Long,
    val league: String,
    val leagueName: String,
    val leagueLogo: String?,
    val home: String,
    val away: String,
    val homeLogo: String?,
    val awayLogo: String?,
    val kickoff: Instant,
    val status: String,
    val minute: String?,
    val homeScore: Int?,
    val awayScore: Int?,
    val channels: List<TvChannel>,
) {
    val isLive: Boolean get() = status == "live"
}

data class StandingRow(
    val rank: Int,
    val team: String,
    val logo: String?,
    val played: Int,
    val won: Int,
    val draw: Int,
    val lost: Int,
    val gd: Int,
    val points: Int,
    val note: String?,
)

data class StandingGroup(val name: String?, val rows: List<StandingRow>)

private fun JSONObject.str(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

private fun JSONObject.int(key: String): Int? =
    if (!has(key) || isNull(key)) null else optInt(key)

object BolaApi {
    private val base = BuildConfig.API_BASE.trimEnd('/')

    /**
     * Ambil pertandingan untuk satu tanggal LOKAL perangkat.
     * API memfilter per tanggal UTC (tz=0), jadi minta H-1..H+1 lalu saring di sini
     * supaya akurat untuk zona waktu apa pun (termasuk +5:30 dst).
     */
    suspend fun matches(date: LocalDate): List<Match> = withContext(Dispatchers.IO) {
        val zone = ZoneId.systemDefault()
        val url = "$base/matches?from=${date.minusDays(1)}&to=${date.plusDays(1)}&tz=0&limit=500"
        val arr = JSONObject(Http.get(url)).getJSONArray("data")
        val out = ArrayList<Match>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val ko = runCatching { Instant.parse(o.getString("kickoff_utc")) }.getOrNull() ?: continue
            if (ko.atZone(zone).toLocalDate() != date) continue

            val chans = ArrayList<TvChannel>()
            val ca = o.optJSONArray("channels")
            if (ca != null) {
                for (j in 0 until ca.length()) {
                    val c = ca.getJSONObject(j)
                    val name = c.str("name") ?: continue
                    chans.add(TvChannel(name, c.str("logo")))
                }
            }
            out.add(
                Match(
                    id = o.getLong("id"),
                    league = o.getString("league"),
                    leagueName = o.str("league_name") ?: o.getString("league"),
                    leagueLogo = o.str("league_logo"),
                    home = o.getString("home_team"),
                    away = o.getString("away_team"),
                    homeLogo = o.str("home_logo"),
                    awayLogo = o.str("away_logo"),
                    kickoff = ko,
                    status = o.str("status") ?: "scheduled",
                    minute = o.str("minute"),
                    homeScore = o.int("home_score"),
                    awayScore = o.int("away_score"),
                    channels = chans,
                )
            )
        }
        out
    }

    /** Klasemen satu liga (grup bila ada, mis. fase grup). */
    suspend fun standings(league: String): List<StandingGroup> = withContext(Dispatchers.IO) {
        val root = JSONObject(Http.get("$base/standings?league=$league"))
        val ga = root.getJSONArray("groups")
        val out = ArrayList<StandingGroup>()
        for (i in 0 until ga.length()) {
            val g = ga.getJSONObject(i)
            val ra = g.getJSONArray("rows")
            val rows = ArrayList<StandingRow>()
            for (j in 0 until ra.length()) {
                val r = ra.getJSONObject(j)
                rows.add(
                    StandingRow(
                        rank = r.optInt("rank", j + 1),
                        team = r.optString("team"),
                        logo = r.str("logo"),
                        played = r.optInt("played"),
                        won = r.optInt("won"),
                        draw = r.optInt("draw"),
                        lost = r.optInt("lost"),
                        gd = r.optInt("gd"),
                        points = r.optInt("points"),
                        note = r.str("note"),
                    )
                )
            }
            out.add(StandingGroup(g.str("name"), rows))
        }
        out
    }
}
