package com.kisandwaar.app

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SampleBanner(data: BhavData) {
    if (data.sample) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE3B3))
        ) {
            Text(
                "⚠️ यह नमूना (sample) भाव हैं, असली नहीं। असली रोज़ के भाव जल्द जुड़ेंगे — तब यहाँ तारीख के साथ सरकारी भाव दिखेंगे।",
                fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B4500),
                modifier = Modifier.padding(14.dp)
            )
        }
    }
}

@Composable
fun CropCard(crop: Crop, fontScale: Float, isFav: Boolean, onFav: () -> Unit, onClick: () -> Unit) {
    val diff = crop.modal - crop.prev
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(64.dp).background(CreamCard, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) { Text(crop.icon, fontSize = 36.sp) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(crop.name, fontSize = (24 * fontScale).sp, fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text("₹${crop.min} – ₹${crop.max} / क्विंटल", fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("₹${crop.modal}", fontSize = (30 * fontScale).sp, fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text(
                    when {
                        diff > 0 -> "▲ ₹$diff"
                        diff < 0 -> "▼ ₹${-diff}"
                        else -> "— बराबर"
                    },
                    fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                    modifier = Modifier.background(
                        when { diff > 0 -> Leaf; diff < 0 -> Color(0xFFB3261E); else -> Color.Gray },
                        RoundedCornerShape(50)
                    ).padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            Text(if (isFav) "⭐" else "☆", fontSize = 26.sp,
                modifier = Modifier.clickable { onFav() }.padding(start = 10.dp))
        }
    }
}

/** 📈 Mandi Bhav home */
@Composable
fun BhavScreen(
    data: BhavData, prefs: Prefs, lat: Double?, lng: Double?,
    speaker: Speaker, fontScale: Float,
    onRequestLocation: () -> Unit,
    onCrop: (Mandi, Crop) -> Unit, onCompare: () -> Unit
) {
    val ctx = LocalContext.current
    var mandiId by remember { mutableStateOf(prefs.mandiId) }
    var query by remember { mutableStateOf("") }
    var favs by remember { mutableStateOf(prefs.favCrops) }
    var showMandis by remember { mutableStateOf(false) }

    val nearest = if (lat != null && lng != null && data.mandis.isNotEmpty())
        data.mandis.minByOrNull { distanceKm(lat, lng, it.lat, it.lng) } else null
    LaunchedEffect(nearest) {
        if (mandiId.isEmpty() && nearest != null) { mandiId = nearest.id; prefs.mandiId = nearest.id }
    }
    val mandi = data.mandis.firstOrNull { it.id == mandiId } ?: data.mandis.firstOrNull()
    val crops = mandi?.crops.orEmpty()
        .filter { query.isBlank() || it.name.contains(query) || it.en.contains(query, true) }
        .sortedByDescending { it.name in favs }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Text("📈 मंडी भाव", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
            SampleBanner(data)
            if (mandi != null) {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { showMandis = !showMandis },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Green900)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("🏪 ${mandi.name}", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        val d = if (lat != null && lng != null)
                            "आपसे ${"%.0f".format(distanceKm(lat, lng, mandi.lat, mandi.lng))} km · " else ""
                        Text("${d}ज़िला ${mandi.district} · बदलने के लिए दबाएँ", fontSize = 15.sp, color = CreamCard)
                        Text("भाव तारीख: ${data.date} · स्रोत: ${data.source}", fontSize = 13.sp, color = CreamCard)
                    }
                }
                if (showMandis) {
                    Spacer(Modifier.height(8.dp))
                    data.mandis.forEach { m ->
                        val d = if (lat != null && lng != null)
                            " — ${"%.0f".format(distanceKm(lat, lng, m.lat, m.lng))} km" else ""
                        Text(
                            (if (m.id == mandi.id) "✅ " else "🏪 ") + m.name + " (${m.district})$d",
                            fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { mandiId = m.id; prefs.mandiId = m.id; showMandis = false }
                                .padding(vertical = 11.dp)
                        )
                    }
                    if (lat == null) OutlinedButton(onClick = onRequestLocation, modifier = Modifier.height(50.dp)) {
                        Text("📍 पास की मंडी अपने आप चुनें", fontSize = 17.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text("🔍 फसल खोजें (गेहूँ / Wheat)", fontSize = 17.sp) },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SunaoButton(speaker, buildString {
                    append("${mandi?.name ?: "मंडी"} के भाव सुनिए। ")
                    crops.take(6).forEach { append("${it.name} ${it.modal} रुपये प्रति क्विंटल। ") }
                })
                Button(
                    onClick = onCompare,
                    colors = ButtonDefaults.buttonColors(containerColor = Green700),
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.height(52.dp)
                ) { Text("⚖️ दो मंडी तुलना", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = {
                        val text = buildString {
                            append("📈 ${mandi?.name} भाव (${data.date})\n")
                            crops.take(10).forEach { append("${it.icon} ${it.name}: ₹${it.modal}/क्विंटल\n") }
                            if (data.sample) append("⚠️ नमूना भाव हैं\n")
                            append("— किसान द्वार ऐप से")
                        }
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
                        }
                        ctx.startActivity(Intent.createChooser(send, "भाव भेजें"))
                    },
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.height(52.dp)
                ) { Text("📤 भेजें", fontSize = 17.sp) }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (mandi != null && crops.isEmpty()) item {
            EmptyState("🔍", "यह फसल नहीं मिली",
                "इस मंडी में यह फसल अभी रिपोर्ट नहीं हुई। दूसरी फसल खोजें या मंडी बदलें।")
        }
        if (mandi != null) items(crops) { crop ->
            CropCard(crop, fontScale, crop.name in favs, onFav = {
                favs = if (crop.name in favs) favs - crop.name else favs + crop.name
                prefs.favCrops = favs
            }) { onCrop(mandi, crop) }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** ⚖️ Do mandi compare */
@Composable
fun CompareScreen(data: BhavData, prefs: Prefs, fontScale: Float) {
    var aId by remember { mutableStateOf(prefs.mandiId.ifEmpty { data.mandis.firstOrNull()?.id ?: "" }) }
    var bId by remember {
        mutableStateOf(prefs.compareMandiId.ifEmpty {
            data.mandis.firstOrNull { it.id != aId }?.id ?: ""
        })
    }
    val a = data.mandis.firstOrNull { it.id == aId }
    val b = data.mandis.firstOrNull { it.id == bId }

    @Composable
    fun MandiPicker(selected: String, onPick: (String) -> Unit) {
        Column {
            data.mandis.forEach { m ->
                FilterChip(
                    selected = selected == m.id, onClick = { onPick(m.id) },
                    label = { Text(m.name, fontSize = 16.sp) },
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Text("⚖️ दो मंडी तुलना", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
            SampleBanner(data)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("पहली मंडी", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground)
                    MandiPicker(aId) { aId = it; prefs.mandiId = it }
                }
                Column(Modifier.weight(1f)) {
                    Text("दूसरी मंडी", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground)
                    MandiPicker(bId) { bId = it; prefs.compareMandiId = it }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (a != null && b != null) {
                Row(Modifier.fillMaxWidth().background(Green900, RoundedCornerShape(14.dp)).padding(12.dp)) {
                    Text("फसल", Modifier.weight(1.2f), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(a.name.replace(" मंडी", ""), Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(b.name.replace(" मंडी", ""), Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
        if (a != null && b != null) items(a.crops) { ca ->
            val cb = b.crops.firstOrNull { it.name == ca.name }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${ca.icon} ${ca.name}", Modifier.weight(1.2f),
                    fontSize = (19 * fontScale).sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground)
                Text("₹${ca.modal}" + if (cb != null && ca.modal > cb.modal) " ✅" else "",
                    Modifier.weight(1f), fontSize = (19 * fontScale).sp,
                    color = MaterialTheme.colorScheme.onBackground)
                Text(if (cb != null) "₹${cb.modal}" + if (cb.modal > ca.modal) " ✅" else "" else "—",
                    Modifier.weight(1f), fontSize = (19 * fontScale).sp,
                    color = MaterialTheme.colorScheme.onBackground)
            }
            HorizontalDivider()
        }
        item {
            Text("✅ = उस फसल का भाव वहाँ ज़्यादा है। जाने का खर्चा भी जोड़कर सोचें।",
                fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                modifier = Modifier.padding(vertical = 14.dp))
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** 🌾 Fasal detail + graph */
@Composable
fun CropDetailScreen(
    data: BhavData, mandi: Mandi, crop: Crop,
    speaker: Speaker, fontScale: Float
) {
    val ctx = LocalContext.current
    var days by remember { mutableStateOf(7) }
    val hist = crop.history.takeLast(days).ifEmpty { listOf(crop.modal) }
    val diff = crop.modal - crop.prev

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Text("${crop.icon} ${crop.name}", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
            Text("${mandi.name} · ${data.date}", fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f))
            SampleBanner(data)
            InfoCard {
                Text("आज का भाव", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                Text("₹${crop.modal} / क्विंटल", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "कम से कम ₹${crop.min} · ज़्यादा से ज़्यादा ₹${crop.max}" +
                        if (diff != 0) " · कल से ${if (diff > 0) "▲ ₹$diff ऊपर" else "▼ ₹${-diff} नीचे"}" else "",
                    fontSize = (17 * fontScale).sp, color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SunaoButton(speaker, "${mandi.name} में ${crop.name} का भाव ${crop.modal} रुपये प्रति क्विंटल है। कम से कम ${crop.min} और ज़्यादा से ज़्यादा ${crop.max} रुपये।")
                    OutlinedButton(
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT,
                                    "${crop.icon} ${crop.name}: ₹${crop.modal}/क्विंटल (${mandi.name}, ${data.date})" +
                                        if (data.sample) " ⚠️ नमूना भाव" else "" + "\n— किसान द्वार ऐप से")
                            }
                            ctx.startActivity(Intent.createChooser(send, "भाव भेजें"))
                        },
                        shape = RoundedCornerShape(16.dp), modifier = Modifier.height(52.dp)
                    ) { Text("📤 भेजें", fontSize = 17.sp) }
                }
            }

            SectionTitle("📊 भाव का ग्राफ़")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(selected = days == 7, onClick = { days = 7 },
                    label = { Text("7 दिन", fontSize = 17.sp) })
                FilterChip(selected = days == 30, onClick = { days = 30 },
                    label = { Text("30 दिन", fontSize = 17.sp) })
            }
            Spacer(Modifier.height(10.dp))
            InfoCard {
                val lineColor = Green700
                Canvas(Modifier.fillMaxWidth().height(190.dp)) {
                    if (hist.size < 2) return@Canvas
                    val minV = hist.min().toFloat()
                    val maxV = hist.max().toFloat()
                    val range = (maxV - minV).coerceAtLeast(1f)
                    val stepX = size.width / (hist.size - 1)
                    fun y(v: Int) = size.height - ((v - minV) / range) * (size.height * 0.85f) - size.height * 0.07f
                    // grid lines
                    for (i in 0..3) {
                        val gy = size.height * i / 3f
                        drawLine(Color.Gray.copy(alpha = 0.25f), Offset(0f, gy), Offset(size.width, gy), 1.5f)
                    }
                    val path = Path()
                    hist.forEachIndexed { i, v ->
                        val x = i * stepX
                        if (i == 0) path.moveTo(x, y(v)) else path.lineTo(x, y(v))
                    }
                    drawPath(path, lineColor, style = Stroke(width = 5f))
                    hist.forEachIndexed { i, v ->
                        drawCircle(Amber, radius = 7f, center = Offset(i * stepX, y(v)))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("सबसे कम ₹${hist.min()}", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text("सबसे ज़्यादा ₹${hist.max()}", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                if (data.sample) Text("⚠️ नमूना ग्राफ़ है", fontSize = 14.sp, color = Color(0xFFB3261E))
            }

            SectionTitle("🏪 दूसरी मंडियों में ${crop.name}")
        }
        items(data.mandis.filter { it.id != mandi.id }) { m ->
            val c = m.crops.firstOrNull { it.name == crop.name }
            if (c != null) Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(m.name, Modifier.weight(1f), fontSize = (19 * fontScale).sp,
                    color = MaterialTheme.colorScheme.onBackground)
                Text("₹${c.modal}", fontSize = (21 * fontScale).sp, fontWeight = FontWeight.Bold,
                    color = if (c.modal > crop.modal) Leaf else MaterialTheme.colorScheme.onBackground)
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
