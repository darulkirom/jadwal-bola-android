package com.darulkirom.jadwalbola

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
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
    val homeScore: Int?,
    val awayScore: Int?,
    val channels: List<TvChannel>,
) {
    val isLive: Boolean get() = status == "live"
}

private fun JSONObject.str(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

private fun JSONObject.int(key: String): Int? =
    if (!has(key) || isNull(key)) null else optInt(key)

object BolaApi {
    private val base = BuildConfig.API_BASE.trimEnd('/')

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", "JadwalBola-Android")
            val code = conn.responseCode
            if (code !in 200..299) error("Server error ($code)")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Ambil pertandingan untuk satu tanggal LOKAL perangkat.
     * API memfilter per tanggal UTC (tz=0), jadi minta H-1..H+1 lalu saring di sini
     * supaya akurat untuk zona waktu apa pun (termasuk +5:30 dst).
     */
    suspend fun matches(date: LocalDate): List<Match> = withContext(Dispatchers.IO) {
        val zone = ZoneId.systemDefault()
        val url = "$base/matches?from=${date.minusDays(1)}&to=${date.plusDays(1)}&tz=0&limit=500"
        val arr = JSONObject(httpGet(url)).getJSONArray("data")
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
                    homeScore = o.int("home_score"),
                    awayScore = o.int("away_score"),
                    channels = chans,
                )
            )
        }
        out
    }
}
