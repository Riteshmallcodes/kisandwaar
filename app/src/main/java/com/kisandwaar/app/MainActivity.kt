package com.kisandwaar.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KisanDwaarApp() }
    }
}

@SuppressLint("MissingPermission")
fun lastLocation(ctx: Context): Pair<Double, Double>? {
    return try {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(
            LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: android.location.Location? = null
        for (p in providers) {
            try {
                val loc = lm.getLastKnownLocation(p)
                if (loc != null && (best == null || loc.time > best.time)) best = loc
            } catch (e: Exception) { /* provider off */ }
        }
        best?.let { it.latitude to it.longitude }
    } catch (e: Exception) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KisanDwaarApp() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var dark by remember { mutableStateOf(prefs.dark) }
    var bigFont by remember { mutableStateOf(prefs.bigFont) }
    val fontScale = if (bigFont) 1.15f else 1.0f
    val speaker = rememberSpeaker()
    val scope = rememberCoroutineScope()

    // BACK STACK: har screen yahan judti hai. Back = ek step peeche.
    // Home par back = app band (system). Beech wali screen se seedha bahar kabhi nahi.
    var backStack by remember { mutableStateOf(listOf("home")) }
    val route = backStack.last()
    fun navigate(r: String) {
        backStack = when {
            r == route -> backStack
            r == "home" -> listOf("home")
            else -> backStack + r
        }
    }
    fun goBack() {
        if (backStack.size > 1) backStack = backStack.dropLast(1)
    }
    var webTitle by remember { mutableStateOf("") }
    var webUrl by remember { mutableStateOf("") }
    var selMandi by remember { mutableStateOf<Mandi?>(null) }
    var selCrop by remember { mutableStateOf<Crop?>(null) }

    var bhav by remember { mutableStateOf<BhavData?>(null) }
    var sarkari by remember { mutableStateOf<List<SarkariItem>>(emptyList()) }
    var sarkariUpdated by remember { mutableStateOf("") }
    var sarkariFromNet by remember { mutableStateOf(false) }
    var mills by remember { mutableStateOf<List<Mill>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var dataAge by remember { mutableStateOf("") }

    var lat by remember { mutableStateOf<Double?>(null) }
    var lng by remember { mutableStateOf<Double?>(null) }

    fun applyLocation() {
        lastLocation(ctx)?.let { lat = it.first; lng = it.second }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) applyLocation()
    }
    fun requestLocation() {
        val granted = ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) applyLocation()
        else locationLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        )
    }

    // Stale-while-revalidate: cache/seed TURANT dikhao, background me fresh lao.
    fun applyData(bhavJson: String, sarkariJson: String, millsJson: String, fromNet: Boolean) {
        bhav = try { parseBhav(bhavJson) } catch (e: Exception) {
            try { parseBhav(readAsset(ctx, "sample_bhav.json")) } catch (e2: Exception) { bhav }
        }
        try {
            val (updated, items) = parseSarkari(sarkariJson)
            sarkari = items; sarkariUpdated = updated; sarkariFromNet = fromNet
        } catch (e: Exception) { /* purana data rehne do */ }
        mills = try { parseMills(millsJson) } catch (e: Exception) { mills }
        dataAge = ageLabel(cacheAgeMinutes(ctx, "bhav_cache.json"))
        loading = false
    }

    fun refreshAll() {
        if (refreshing) return
        refreshing = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val b = refreshFeed(ctx, Config.BHAV_FEED, "bhav_cache.json", ::isValidBhav)
                val sk = refreshFeed(ctx, Config.SARKARI_FEED, "sarkari_cache.json", ::isValidSarkari)
                val m = refreshFeed(ctx, Config.MILLS_FEED, "mills_cache.json", ::isValidMills)
                Triple(b, sk, m)
            }
            val (b, sk, m) = result
            applyData(
                b ?: loadCached(ctx, "bhav_cache.json", "sample_bhav.json"),
                sk ?: loadCached(ctx, "sarkari_cache.json", "sarkari_seed.json"),
                m ?: loadCached(ctx, "mills_cache.json", "mills.json"),
                fromNet = sk != null
            )
            refreshing = false
        }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) applyLocation()
        // 1) Cache/seed turant — app ekdum khulta hai, spinner par atka nahi rehta
        withContext(Dispatchers.IO) {
            val bj = loadCached(ctx, "bhav_cache.json", "sample_bhav.json")
            val sj = loadCached(ctx, "sarkari_cache.json", "sarkari_seed.json")
            val mj = loadCached(ctx, "mills_cache.json", "mills.json")
            withContext(Dispatchers.Main) { applyData(bj, sj, mj, fromNet = false) }
        }
        // 2) Background me fresh data
        refreshAll()
    }

    fun openWeb(title: String, url: String) {
        webTitle = title; webUrl = url; navigate("web")
    }

    // System back / gesture: Home ke alawa har jagah ek step peeche.
    // (WebView ke andar ka back WebScreen khud sambhalta hai — history pehle.)
    BackHandler(enabled = route != "home" && route != "web") { goBack() }

    MaterialTheme(colorScheme = appColors(dark)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                if (route != "web") {
                    // Header
                    Row(
                        Modifier.fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Green900, Green700)))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (route != "home") {
                            Text("⬅", fontSize = 28.sp, color = Color.White,
                                modifier = Modifier.clickable { goBack() }
                                    .padding(end = 14.dp, top = 4.dp, bottom = 4.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text("🌾 किसान द्वार", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text(
                                if (dataAge.isNotEmpty()) "पर्ची · भूलेख · भाव · $dataAge"
                                else "पर्ची · भूलेख · भाव · सरकारी काम",
                                fontSize = 13.sp, color = CreamCard
                            )
                        }
                        Text(if (dark) "☀️" else "🌙", fontSize = 24.sp,
                            modifier = Modifier.clickable { dark = !dark; prefs.dark = dark }.padding(8.dp))
                        Text("🔄", fontSize = 22.sp,
                            modifier = Modifier.clickable { refreshAll() }.padding(8.dp))
                        Text("👤", fontSize = 24.sp,
                            modifier = Modifier.clickable { navigate("profile") }.padding(8.dp))
                    }
                }

                Box(Modifier.weight(1f)) {
                  PullToRefreshBox(
                    isRefreshing = refreshing,
                    onRefresh = { refreshAll() },
                    modifier = Modifier.fillMaxSize()
                  ) {
                    AnimatedContent(
                        targetState = route,
                        transitionSpec = {
                            (fadeIn() + slideInHorizontally { it / 6 }) togetherWith
                                (fadeOut() + slideOutHorizontally { -it / 6 })
                        },
                        label = "route"
                    ) { currentRoute ->
                    when {
                        loading -> SkeletonHome()
                        currentRoute == "web" -> WebScreen(webTitle, webUrl) { goBack() }
                        currentRoute == "home" -> HomeScreen(
                            prefs, bhav, sarkari, speaker, fontScale
                        ) { navigate(it) }
                        currentRoute == "parchi" -> ParchiScreen(
                            prefs, mills, lat, lng, speaker, fontScale,
                            onRequestLocation = { requestLocation() },
                            onOpenWeb = { t, u -> openWeb(t, u) }
                        )
                        currentRoute == "bhulekh" -> BhulekhScreen(prefs, speaker, fontScale) { t, u -> openWeb(t, u) }
                        currentRoute == "cmkamal" -> CmKamalScreen(speaker, fontScale) { t, u -> openWeb(t, u) }
                        currentRoute == "sarkari" -> SarkariScreen(
                            sarkari, sarkariUpdated, sarkariFromNet, speaker, fontScale
                        ) { t, u -> openWeb(t, u) }
                        currentRoute == "seva" -> SevaScreen(fontScale, { navigate(it) }) { t, u -> openWeb(t, u) }
                        currentRoute == "bhav" && bhav != null -> BhavScreen(
                            bhav!!, prefs, lat, lng, speaker, fontScale,
                            onRequestLocation = { requestLocation() },
                            onCrop = { m, c -> selMandi = m; selCrop = c; navigate("crop") },
                            onCompare = { navigate("compare") }
                        )
                        currentRoute == "compare" && bhav != null -> CompareScreen(bhav!!, prefs, fontScale)
                        currentRoute == "crop" && bhav != null && selMandi != null && selCrop != null ->
                            CropDetailScreen(bhav!!, selMandi!!, selCrop!!, speaker, fontScale)
                        currentRoute == "profile" -> ProfileScreen(
                            prefs, bigFont, dark,
                            onBigFont = { bigFont = it; prefs.bigFont = it },
                            onDark = { dark = it; prefs.dark = it }
                        )
                        else -> HomeScreen(prefs, bhav, sarkari, speaker, fontScale) { navigate(it) }
                    }
                    }
                  }
                }

                if (route != "web") {
                    // Bottom bar — bade icon, kam shabd
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        listOf(
                            Triple("home", "🏠", "घर"),
                            Triple("parchi", "🎋", "पर्ची"),
                            Triple("bhav", "📈", "भाव"),
                            Triple("sarkari", "🏛️", "सरकारी"),
                            Triple("seva", "🧾", "सेवा")
                        ).forEach { (r, icon, label) ->
                            NavigationBarItem(
                                selected = route == r,
                                onClick = { navigate(r) },
                                icon = { Text(icon, fontSize = 24.sp) },
                                label = { Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 🏠 Home — gaon pehle: parchi/bhulekh bade tile, bhav prominent */
@Composable
fun HomeScreen(
    prefs: Prefs, bhav: BhavData?, sarkari: List<SarkariItem>,
    speaker: Speaker, fontScale: Float, onNavigate: (String) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            val greet = if (prefs.name.isNotBlank()) "नमस्ते, ${prefs.name} 🙏" else "नमस्ते किसान भाई 🙏"
            Text(greet, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
            Text("क्या देखना है? बड़े बटन पर दबाएँ 👇",
                fontSize = (18 * fontScale).sp, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(8.dp))
            SunaoButton(speaker, "किसान द्वार में स्वागत है। गन्ना पर्ची के लिए पहला बटन दबाएँ। भूलेख खतौनी के लिए दूसरा बटन। सीएम कमल योजना का स्टेटस तीसरे बटन में है। सरकारी काम की खबरें चौथे बटन में। मंडी भाव नीचे बड़े बटन में है।")
            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigTile("🎋", "गन्ना पर्ची", "अगली पर्ची + पैसा", Green700, Modifier.weight(1f)) { onNavigate("parchi") }
                BigTile("📜", "भूलेख", "खतौनी देखें", Color(0xFF5B4A8A), Modifier.weight(1f)) { onNavigate("bhulekh") }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigTile("👩", "CM कमल ₹10,000", "स्टेटस चेक करें", Color(0xFF9C2B5E), Modifier.weight(1f)) { onNavigate("cmkamal") }
                BigTile("🏛️", "सरकारी काम", "रोज़ की खबरें", Color(0xFF8A5A00), Modifier.weight(1f)) { onNavigate("sarkari") }
            }
            Spacer(Modifier.height(12.dp))

            // Bhav prominent full-width
            val mandi = bhav?.mandis?.firstOrNull { it.id == prefs.mandiId } ?: bhav?.mandis?.firstOrNull()
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onNavigate("bhav") },
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Green900),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    Modifier.background(Brush.linearGradient(listOf(Green900, Green500)))
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📈", fontSize = 40.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("मंडी भाव", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text(mandi?.name ?: "अपनी मंडी चुनें", fontSize = 16.sp, color = CreamCard)
                        }
                        Text("➜", fontSize = 30.sp, color = Amber)
                    }
                    if (mandi != null && mandi.crops.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            mandi.crops.take(3).forEach { c ->
                                Column(
                                    Modifier.weight(1f).background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("${c.icon} ${c.name}", fontSize = 16.sp, color = CreamCard)
                                    Text("₹${c.modal}", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            }
                        }
                        if (bhav?.sample == true) Text("⚠️ नमूना भाव हैं", fontSize = 13.sp, color = Amber,
                            modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }

            if (sarkari.isNotEmpty()) {
                SectionTitle("🏛️ आज की सरकारी खबर")
                val top = sarkari.first()
                InfoCard {
                    Text(top.title, fontSize = (20 * fontScale).sp, fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(6.dp))
                    Text(top.summary, fontSize = (16 * fontScale).sp, lineHeight = (23 * fontScale).sp,
                        color = MaterialTheme.colorScheme.onSurface, maxLines = 3)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SunaoButton(speaker, top.title + "। " + top.summary)
                        Button(
                            onClick = { onNavigate("sarkari") },
                            colors = ButtonDefaults.buttonColors(containerColor = Green700),
                            shape = RoundedCornerShape(16.dp), modifier = Modifier.height(52.dp)
                        ) { Text("सभी खबरें ➜", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** 👤 Profile — sab phone par, login nahi */
@Composable
fun ProfileScreen(
    prefs: Prefs, bigFont: Boolean, dark: Boolean,
    onBigFont: (Boolean) -> Unit, onDark: (Boolean) -> Unit
) {
    var name by remember { mutableStateOf(prefs.name) }
    var village by remember { mutableStateOf(prefs.village) }
    var district by remember { mutableStateOf(prefs.district) }
    var tehsil by remember { mutableStateOf(prefs.tehsil) }
    var farmerCode by remember { mutableStateOf(prefs.farmerCode) }
    var mill by remember { mutableStateOf(prefs.mill) }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Text("👤 मेरी जानकारी", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
            Text("यह सब सिर्फ़ आपके फोन में रहता है। कोई लॉगिन नहीं, कोई सर्वर नहीं।",
                fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f))
            Spacer(Modifier.height(14.dp))
            InfoCard {
                OutlinedTextField(name, { name = it; prefs.name = it },
                    label = { Text("आपका नाम", fontSize = 17.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(village, { village = it; prefs.village = it },
                    label = { Text("गाँव", fontSize = 17.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(district, { district = it; prefs.district = it },
                    label = { Text("ज़िला", fontSize = 17.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(tehsil, { tehsil = it; prefs.tehsil = it },
                    label = { Text("तहसील", fontSize = 17.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(farmerCode, { farmerCode = it; prefs.farmerCode = it },
                    label = { Text("गन्ना किसान कोड", fontSize = 17.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(mill, { mill = it; prefs.mill = it },
                    label = { Text("आपकी चीनी मिल", fontSize = 17.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            InfoCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("🔠 बड़े अक्षर", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface)
                    Switch(checked = bigFont, onCheckedChange = onBigFont)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("🌙 रात वाला रंग (Dark)", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface)
                    Switch(checked = dark, onCheckedChange = onDark)
                }
            }
            InfoCard {
                Text("🌾 किसान द्वार v1.1", fontSize = 19.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "पूर्वांचल के किसानों के लिए — गन्ना पर्ची, भूलेख, मंडी भाव और सरकारी काम एक ही जगह।\n" +
                    "सभी सरकारी सेवाएँ आधिकारिक वेबसाइटों से आती हैं। यह ऐप सरकारी ऐप नहीं है।",
                    fontSize = 16.sp, lineHeight = 23.sp, color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
