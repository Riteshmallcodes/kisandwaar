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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
                    if (route == "home") {
                        HomeHero(
                            prefs = prefs, bhav = bhav, dark = dark, dataAge = dataAge,
                            onToggleDark = { dark = !dark; prefs.dark = dark },
                            onRefresh = { refreshAll() },
                            onProfile = { navigate("profile") },
                            onMandi = { navigate("bhav") },
                            onBell = { navigate("sarkari") }
                        )
                    } else {
                        // Inner screens: compact emerald header, same design language
                        Row(
                            Modifier.fillMaxWidth()
                                .background(Brush.horizontalGradient(listOf(Emerald900, Emerald700)))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))
                                .clickable { goBack() }, contentAlignment = Alignment.Center) {
                                KdIconView(KdIcon.Back, Color.White, 26.dp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color.White),
                                contentAlignment = Alignment.Center) {
                                KdIconView(KdIcon.Sprout, Emerald700, 30.dp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("किसान द्वार", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text(if (dataAge.isNotEmpty()) dataAge else "आपकी खेती, आपकी पहचान",
                                    fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                            }
                            Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))
                                .clickable { refreshAll() }, contentAlignment = Alignment.Center) {
                                KdIconView(KdIcon.Refresh, Color.White, 24.dp)
                            }
                        }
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
                    // Bottom navigation — design 1: selected green pill, raised center sprout
                    Box(Modifier.fillMaxWidth().shadow(14.dp).background(MaterialTheme.colorScheme.surface)
                        .padding(top = 8.dp, bottom = 10.dp, start = 8.dp, end = 8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom) {
                            BottomItem(KdIcon.Home, "होम", route == "home", Modifier.weight(1f)) { navigate("home") }
                            BottomItem(KdIcon.Bars, "मंडी भाव", route == "bhav" || route == "crop" || route == "compare", Modifier.weight(1f)) { navigate("bhav") }
                            // Center raised sprout -> seva (kheti salah / services hub)
                            Column(Modifier.weight(1f).clickable { navigate("seva") },
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(56.dp).offset(y = (-14).dp).shadow(8.dp, CircleShape)
                                    .clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                                    .border(2.dp, Emerald500, CircleShape),
                                    contentAlignment = Alignment.Center) {
                                    KdIconView(KdIcon.Sprout, Emerald700, 34.dp)
                                }
                                Text("खेती सलाह", fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                    color = if (route == "seva") Emerald700 else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    modifier = Modifier.offset(y = (-10).dp))
                            }
                            BottomItem(KdIcon.Building, "योजनाएं", route == "sarkari" || route == "cmkamal", Modifier.weight(1f)) { navigate("sarkari") }
                            BottomItem(KdIcon.Person, "प्रोफाइल", route == "profile", Modifier.weight(1f)) { navigate("profile") }
                        }
                    }
                }
            }
        }
    }
}

/** Design-1 emerald hero header (home only). */
@Composable
fun HomeHero(
    prefs: Prefs, bhav: BhavData?, dark: Boolean, dataAge: String,
    onToggleDark: () -> Unit, onRefresh: () -> Unit, onProfile: () -> Unit,
    onMandi: () -> Unit, onBell: () -> Unit
) {
    val mandi = bhav?.mandis?.firstOrNull { it.id == prefs.mandiId } ?: bhav?.mandis?.firstOrNull()
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier.matchParentSize()
                .clip(RoundedCornerShape(bottomStart = 44.dp, bottomEnd = 44.dp))
                .background(Brush.linearGradient(listOf(Emerald900, Emerald700, Emerald500)))
        ) { HeroArt(Modifier.matchParentSize()) }
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(Color.White),
                    contentAlignment = Alignment.Center) {
                    KdIconView(KdIcon.Sprout, Emerald700, 40.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("किसान द्वार", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, lineHeight = 32.sp)
                    Text("आपकी खेती, आपकी पहचान", fontSize = 13.sp, color = Color.White.copy(alpha = 0.9f))
                    Box(Modifier.padding(top = 4.dp).width(52.dp).height(3.dp).clip(RoundedCornerShape(50)).background(Color(0xFF8FE388)))
                }
                Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    .clickable { onBell() }, contentAlignment = Alignment.Center) {
                    KdIconView(KdIcon.Bell, Color.White, 27.dp)
                    Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(10.dp).clip(CircleShape).background(Color(0xFFF97316)))
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFFDE3D8))
                    .border(2.dp, Color.White, CircleShape)
                    .clickable { onProfile() }, contentAlignment = Alignment.Center) {
                    KdIconView(KdIcon.Person, AccentPeach, 30.dp)
                }
            }
            Spacer(Modifier.height(22.dp))
            Text(
                if (prefs.name.isNotBlank()) "नमस्ते, ${prefs.name}" else "नमस्ते, किसान भाई",
                fontSize = 31.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, lineHeight = 34.sp
            )
            Text("आज खेती के लिए क्या मदद चाहिए?", fontSize = 16.sp, color = Color.White.copy(alpha = 0.92f))
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .clickable { onMandi() }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KdIconView(KdIcon.Pin, Color.White, 20.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(mandi?.name ?: "मंडी चुनें", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("  ▾", fontSize = 15.sp, color = Color.White)
                }
                Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                    .clickable { onRefresh() }, contentAlignment = Alignment.Center) {
                    KdIconView(KdIcon.Refresh, Color.White, 23.dp)
                }
                Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                    .clickable { onToggleDark() }, contentAlignment = Alignment.Center) {
                    KdIconView(if (dark) KdIcon.Sun else KdIcon.Moon, Color.White, 23.dp)
                }
            }
            if (dataAge.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(dataAge, fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
fun BottomItem(icon: KdIcon, label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clickable { onClick() }.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.width(58.dp).height(34.dp).clip(RoundedCornerShape(50))
                .background(if (selected) Emerald700 else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            KdIconView(icon, if (selected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), 25.dp)
        }
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            color = if (selected) Emerald700 else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
    }
}

/** Home — design 1: 2x2 service cards + mandi bhav card (real feed data) */
@Composable
fun HomeScreen(
    prefs: Prefs, bhav: BhavData?, sarkari: List<SarkariItem>,
    speaker: Speaker, fontScale: Float, onNavigate: (String) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        item {
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ServiceCard(KdIcon.Sugarcane, "गन्ना पर्ची", "पर्ची देखें व स्थिति", Emerald700, TintGreen, Modifier.weight(1f)) { onNavigate("parchi") }
                ServiceCard(KdIcon.Doc, "भूलेख", "खसरा, खतौनी देखें", AccentBlue, TintBlue, Modifier.weight(1f)) { onNavigate("bhulekh") }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ServiceCard(KdIcon.Woman, "CM कमल", "महिला किसान योजना", AccentPeach, TintPeach, Modifier.weight(1f)) { onNavigate("cmkamal") }
                ServiceCard(KdIcon.Building, "सरकारी काम", "योजना व आवेदन", AccentPurple, TintLavender, Modifier.weight(1f)) { onNavigate("sarkari") }
            }
            Spacer(Modifier.height(16.dp))

            // Mandi bhav card — real top crop of selected mandi
            val mandi = bhav?.mandis?.firstOrNull { it.id == prefs.mandiId } ?: bhav?.mandis?.firstOrNull()
            val crop = mandi?.crops?.firstOrNull { it.name == "गेहूँ" } ?: mandi?.crops?.firstOrNull()
            Card(
                modifier = Modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(26.dp)).clickable { onNavigate("bhav") },
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.padding(top = 18.dp, start = 18.dp, end = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(TintGreen),
                            contentAlignment = Alignment.Center) {
                            KdIconView(KdIcon.Chart, Emerald700, 30.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("मंडी भाव", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                            Text("${mandi?.name ?: "अपनी मंडी"} • आज का भाव", fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        Text("सभी देखें ›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Emerald700)
                    }
                    if (crop != null) {
                        Spacer(Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconCircle(KdIcon.Wheat, Color(0xFFD97706), Color(0xFFFDF0D5), circle = 58.dp, iconSize = 38.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(crop.name, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                                Text("क्विंटल", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                            Spacer(Modifier.weight(1f))
                            Text("₹${"%,d".format(crop.modal)}", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val diff = crop.modal - crop.prev
                            if (crop.prev > 0 && diff != 0) {
                                val pct = diff * 100.0 / crop.prev
                                Text(
                                    (if (diff > 0) "▲ ₹$diff" else "▼ ₹${-diff}") + " (${"%.1f".format(kotlin.math.abs(pct))}%)",
                                    fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                        .background(if (diff > 0) Emerald500 else Color(0xFFDC2626))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            } else {
                                Text("₹${crop.min} – ₹${crop.max}", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Emerald700,
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(TintGreen)
                                        .padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            Sparkline(crop.history.takeLast(14), Emerald500, Modifier.width(96.dp).height(38.dp))
                        }
                    } else {
                        Spacer(Modifier.height(10.dp))
                        Text("भाव ला रहे हैं…", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                    }
                    Spacer(Modifier.height(16.dp))
                }
                Row(
                    Modifier.fillMaxWidth().background(MintStrip).padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KdIconView(KdIcon.Clock, Emerald700, 19.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        when {
                            bhav?.sample == true -> "नमूना भाव हैं — असली भाव जल्द"
                            !bhav?.date.isNullOrBlank() -> "भाव तारीख: ${bhav!!.date}"
                            else -> "ताज़ा भाव"
                        },
                        fontSize = 13.sp, color = Emerald800, modifier = Modifier.weight(1f)
                    )
                    if (crop != null && crop.prev > 0 && crop.modal > crop.prev)
                        Text("${crop.name} के भाव में तेजी ›", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Emerald700)
                }
            }

            Spacer(Modifier.height(14.dp))
            SunaoButton(speaker, "किसान द्वार में स्वागत है। गन्ना पर्ची के लिए पहला बटन दबाएँ। भूलेख खतौनी के लिए दूसरा बटन। सीएम कमल योजना का स्टेटस तीसरे बटन में है। सरकारी काम की खबरें चौथे बटन में। मंडी भाव नीचे बड़े कार्ड में है।")

            if (sarkari.isNotEmpty()) {
                SectionTitle("आज की सरकारी खबर")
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
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald700),
                            shape = RoundedCornerShape(50), modifier = Modifier.height(52.dp)
                        ) { Text("सभी खबरें ›", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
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
            Text("मेरी जानकारी", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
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
                    Text("बड़े अक्षर", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface)
                    Switch(checked = bigFont, onCheckedChange = onBigFont)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("रात वाला रंग (Dark)", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface)
                    Switch(checked = dark, onCheckedChange = onDark)
                }
            }
            InfoCard {
                Text("किसान द्वार v1.2", fontSize = 19.sp, fontWeight = FontWeight.Bold,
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
