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

    // Agmarknet (data.gov.in) — live bhav ke liye free API key chahiye.
    // Pawan: data.gov.in par account banakar "My Account" se key lekar yahan daalo,
    // ya feed pipeline (GitHub Action) me secret rakho. Key khaali = sample/feed mode.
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
    conn.setRequestProperty("User-Agent", "KisanDwaar/1.0")
    if (conn.responseCode in 200..299) {
        conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
    } else null
} catch (e: Exception) {
    null
}

fun cacheFile(ctx: Context, name: String) = File(ctx.filesDir, name)

fun readAsset(ctx: Context, name: String): String =
    ctx.assets.open(name).bufferedReader(Charsets.UTF_8).readText()

/**
 * Feed-first loading: try GitHub feed -> save cache -> on failure use cache -> bundled asset.
 * Returns (json, fromNetwork). Caller parses.
 */
fun loadFeed(ctx: Context, url: String, cacheName: String, assetName: String): Pair<String, Boolean> {
    val fresh = httpGet(url)
    if (fresh != null && fresh.isNotBlank()) {
        try { cacheFile(ctx, cacheName).writeText(fresh) } catch (e: Exception) { /* ignore */ }
        return fresh to true
    }
    val cached = cacheFile(ctx, cacheName)
    if (cached.exists()) {
        try { return cached.readText() to false } catch (e: Exception) { /* fall through */ }
    }
    return readAsset(ctx, assetName) to false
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
