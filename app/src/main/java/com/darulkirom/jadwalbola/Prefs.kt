package com.darulkirom.jadwalbola

import android.content.Context

/** Penyimpanan ringan: tim favorit, pengingat aktif, pengingat yang dimatikan manual, status update. */
class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("bola_prefs", Context.MODE_PRIVATE)

    private fun readSet(key: String): Set<String> =
        HashSet(sp.getStringSet(key, emptySet()) ?: emptySet())

    private fun writeSet(key: String, value: Set<String>) {
        sp.edit().putStringSet(key, HashSet(value)).apply()
    }

    /** Nama tim favorit. */
    var favorites: Set<String>
        get() = readSet("fav")
        set(v) = writeSet("fav", v)

    /** ID pertandingan yang pengingatnya sedang aktif. */
    var reminders: Set<String>
        get() = readSet("reminders")
        set(v) = writeSet("reminders", v)

    /** ID pertandingan yang pengingatnya dimatikan manual (jangan dipasang otomatis lagi). */
    var muted: Set<String>
        get() = readSet("muted")
        set(v) = writeSet("muted", v)

    /** versionCode APK update yang sudah selesai diunduh. */
    var readyUpdate: Int
        get() = sp.getInt("ready_update", 0)
        set(v) = sp.edit().putInt("ready_update", v).apply()
}
