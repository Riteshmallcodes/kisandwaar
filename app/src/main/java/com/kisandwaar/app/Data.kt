package com.kisandwaar.app

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** KisanDwaar data layer — no server, GitHub JSON feed + on-phone cache. */
object Config {
    // Data feed: GitHub repo (Pawan ka account). Roz ke bhav + sarkari kaam yahin update hote hain.
    const val FEED_BASE = "https://raw.githubusercontent.com/Riteshmallcodes/kisandwaar/main/data/"
    const val BHAV_FEED = FEED_BASE + "bhav.json"
    const val SARKARI_FEED = FEED_BASE + "sarkari.json"
    const val MILLS_FEED = FEED_BASE + "mills.json"

    // Bhav ab keyless public Mandi Price API se feed me aata hai (data/fetch_bhav.py).
    // API key app me KABHI mat daalo — public repo/APK se leak ho jayegi.
    const val DATA_GOV_API_KEY = ""
    const val DATA_GOV_RESOURCE = "9ef84268-d588-465a-a308-a864a43d0070"
}

data class Crop(
    val name: String, val en: String, val icon: String,
    val modal: Int, val min: Int, val max: Int, val prev: Int,
    val history: List<Int>
)

data class Mandi(
    val id: String, val name: String, val district: String,
    val lat: Double, val lng: Double, val crops: List<Crop>
)

data class BhavData(val date: String, val source: String, val sample: Boolean, val mandis: List<Mandi>)

data class SarkariItem(
    val title: String, val summary: String, val category: String,
    val link: String, val date: String
)

data class Mill(val name: String, val district: String, val lat: Double, val lng: Double)

fun parseBhav(json: String): BhavData {
    val root = JSONObject(json)
    val mandis = mutableListOf<Mandi>()
    val arr = root.optJSONArray("mandis") ?: return BhavData("", "", true, emptyList())
    for (i in 0 until arr.length()) {
        val m = arr.getJSONObject(i)
        val crops = mutableListOf<Crop>()
        val carr = m.optJSONArray("crops")
        if (carr != null) for (j in 0 until carr.length()) {
            val c = carr.getJSONObject(j)
            val hist = mutableListOf<Int>()
            val h = c.optJSONArray("history")
            if (h != null) for (k in 0 until h.length()) hist.add(h.optInt(k))
            crops.add(
                Crop(
                    c.optString("name"), c.optString("en"), c.optString("icon", "🌾"),
                    c.optInt("modal"), c.optInt("min"), c.optInt("max"), c.optInt("prev"), hist
                )
            )
        }
        mandis.add(
            Mandi(
                m.optString("id"), m.optString("name"), m.optString("district"),
                m.optDouble("lat"), m.optDouble("lng"), crops
            )
        )
    }
    return BhavData(root.optString("date"), root.optString("source"), root.optBoolean("sample", false), mandis)
}

fun parseSarkari(json: String): Pair<String, List<SarkariItem>> {
    val root = JSONObject(json)
    val items = mutableListOf<SarkariItem>()
    val arr = root.optJSONArray("items") ?: return root.optString("updated") to items
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        items.add(
            SarkariItem(
                o.optString("title"), o.optString("summary"), o.optString("category"),
                o.optString("link"), o.optString("date")
            )
        )
    }
    return root.optString("updated") to items
}

fun parseMills(json: String): List<Mill> {
    val root = JSONObject(json)
    val mills = mutableListOf<Mill>()
    val arr = root.optJSONArray("mills") ?: return mills
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        mills.add(Mill(o.optString("name"), o.optString("district"), o.optDouble("lat"), o.optDouble("lng")))
    }
    return mills
}

/** HTTP GET with short timeouts — slow village networks ke liye. Null on any failure. */
fun httpGet(url: String): String? = try {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 8000
    conn.readTimeout = 12000
    conn.setRequestProperty("User-Agent", "KisanDwaar/1.1")
    conn.setRequestProperty("Cache-Control", "no-cache")
    if (conn.responseCode in 200..299) {
        conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
    } else null
} catch (e: Exception) {
    null
}

fun cacheFile(ctx: Context, name: String) = File(ctx.filesDir, name)

/** Cache kitna purana hai (minutes). -1 = cache nahi hai. */
fun cacheAgeMinutes(ctx: Context, cacheName: String): Long {
    val f = cacheFile(ctx, cacheName)
    if (!f.exists()) return -1
    return ((System.currentTimeMillis() - f.lastModified()) / 60000).coerceAtLeast(0)
}

fun ageLabel(minutes: Long): String = when {
    minutes < 0 -> "फोन में सेव जानकारी"
    minutes < 2 -> "अभी-अभी अपडेट हुआ ✅"
    minutes < 60 -> "$minutes मिनट पहले अपडेट हुआ"
    minutes < 60 * 24 -> "${minutes / 60} घंटे पहले अपडेट हुआ"
    else -> "${minutes / (60 * 24)} दिन पहले अपडेट हुआ"
}

/** Schema validation — kharab/adhoora JSON cache ko kharab na kare. */
fun isValidBhav(json: String): Boolean = try {
    val d = parseBhav(json)
    d.mandis.isNotEmpty() && d.mandis.all { it.name.isNotBlank() } &&
        d.mandis.any { m -> m.crops.any { it.modal > 0 } }
} catch (e: Exception) { false }

fun isValidSarkari(json: String): Boolean = try {
    val (_, items) = parseSarkari(json)
    items.isNotEmpty() && items.all { it.title.isNotBlank() }
} catch (e: Exception) { false }

fun isValidMills(json: String): Boolean = try {
    parseMills(json).isNotEmpty()
} catch (e: Exception) { false }

/** Retry with backoff — gaon ke slow/flaky network ke liye. */
fun httpGetRetry(url: String, tries: Int = 3): String? {
    var waitMs = 800L
    repeat(tries) { attempt ->
        httpGet(url)?.let { if (it.isNotBlank()) return it }
        if (attempt < tries - 1) {
            try { Thread.sleep(waitMs) } catch (e: Exception) { return null }
            waitMs *= 2
        }
    }
    return null
}

/** Stale-while-revalidate ka pehla hissa: cache/asset TURANT do, network ka wait nahi. */
fun loadCached(ctx: Context, cacheName: String, assetName: String): String {
    val cached = cacheFile(ctx, cacheName)
    if (cached.exists()) {
        try {
            val t = cached.readText()
            if (t.isNotBlank()) return t
        } catch (e: Exception) { /* asset par giro */ }
    }
    return readAsset(ctx, assetName)
}

/**
 * Background refresh: feed lao, validate karo, tabhi cache badlo.
 * Kharab data aaya to purana cache hi rehta hai. Null = refresh nahi hua.
 */
fun refreshFeed(ctx: Context, url: String, cacheName: String, valid: (String) -> Boolean): String? {
    val fresh = httpGetRetry(url) ?: return null
    if (!valid(fresh)) return null
    try {
        val tmp = cacheFile(ctx, "$cacheName.tmp")
        tmp.writeText(fresh)
        if (!tmp.renameTo(cacheFile(ctx, cacheName))) {
            cacheFile(ctx, cacheName).writeText(fresh); tmp.delete()
        }
    } catch (e: Exception) { /* cache fail ho to bhi fresh data use karo */ }
    return fresh
}

fun readAsset(ctx: Context, name: String): String =
    ctx.assets.open(name).bufferedReader(Charsets.UTF_8).readText()

/**
 * Feed-first loading: try GitHub feed -> save cache -> on failure use cache -> bundled asset.
 * Returns (json, fromNetwork). Caller parses.
 */
fun loadFeed(ctx: Context, url: String, cacheName: String, assetName: String): Pair<String, Boolean> {
    val fresh = refreshFeed(ctx, url, cacheName) { it.isNotBlank() }
    if (fresh != null) return fresh to true
    return loadCached(ctx, cacheName, assetName) to false
}

fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2) * sin(dLng / 2)
    return r * 2 * atan2(sqrt(a), sqrt(1 - a))
}

/** User ki saved details — sirf phone par, koi server nahi, koi login nahi. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("kisandwaar", Context.MODE_PRIVATE)
    private fun getS(k: String, def: String = "") = sp.getString(k, def) ?: def
    private fun putS(k: String, v: String) { sp.edit().putString(k, v).apply() }
    private fun getB(k: String, def: Boolean) = sp.getBoolean(k, def)
    private fun putB(k: String, v: Boolean) { sp.edit().putBoolean(k, v).apply() }

    var name: String get() = getS("name")
        set(v) = putS("name", v)
    var village: String get() = getS("village")
        set(v) = putS("village", v)
    var district: String get() = getS("district", "कुशीनगर")
        set(v) = putS("district", v)
    var tehsil: String get() = getS("tehsil")
        set(v) = putS("tehsil", v)
    var farmerCode: String get() = getS("farmerCode")
        set(v) = putS("farmerCode", v)
    var mill: String get() = getS("mill")
        set(v) = putS("mill", v)
    var mandiId: String get() = getS("mandiId")
        set(v) = putS("mandiId", v)
    var compareMandiId: String get() = getS("compareMandiId")
        set(v) = putS("compareMandiId", v)
    var bigFont: Boolean get() = getB("bigFont", true)
        set(v) = putB("bigFont", v)
    var dark: Boolean get() = getB("dark", false)
        set(v) = putB("dark", v)
    var favCrops: Set<String>
        get() = sp.getStringSet("favCrops", emptySet()) ?: emptySet()
        set(v) { sp.edit().putStringSet("favCrops", v).apply() }
}
