package com.darulkirom.jadwalbola

import java.net.HttpURLConnection
import java.net.URL

object Http {
    /** GET sederhana (blocking, panggil dari Dispatchers.IO). Lempar exception kalau bukan 2xx. */
    fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", "JadwalBola-Android")
            for ((k, v) in headers) conn.setRequestProperty(k, v)
            val code = conn.responseCode
            if (code !in 200..299) error("Server error ($code)")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
