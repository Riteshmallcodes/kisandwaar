package com.kisandwaar.app

import android.annotation.SuppressLint
import android.content.Context
import android.speech.tts.TextToSpeech
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.util.Locale

// Deep green + warm cream (approved mockup style)
val Green900 = Color(0xFF0B3D2E)
val Green700 = Color(0xFF116149)
val Green500 = Color(0xFF1E8A5A)
val Leaf = Color(0xFF2E9E5B)
val Cream = Color(0xFFFFF8EC)
val CreamCard = Color(0xFFFFF3D6)
val Amber = Color(0xFFF2A81D)
val Ink = Color(0xFF1B2A22)
val DarkBg = Color(0xFF0A1F18)
val DarkCard = Color(0xFF123528)

fun appColors(dark: Boolean) = if (dark) darkColorScheme(
    primary = Leaf, background = DarkBg, surface = DarkCard,
    onBackground = Cream, onSurface = Cream, secondary = Amber
) else lightColorScheme(
    primary = Green700, background = Cream, surface = Color.White,
    onBackground = Ink, onSurface = Ink, secondary = Amber
)

/** Hindi TTS — "sunao" har jagah. Kam padhe users ke liye sabse zaroori feature. */
class Speaker(ctx: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    init {
        tts = TextToSpeech(ctx.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val r = tts?.setLanguage(Locale("hi", "IN"))
                ready = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setSpeechRate(0.92f)
            }
        }
    }
    fun speak(text: String) {
        if (ready) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kd")
    }
    fun shutdown() { tts?.stop(); tts?.shutdown() }
}

@Composable
fun rememberSpeaker(): Speaker {
    val ctx = LocalContext.current
    val speaker = remember { Speaker(ctx) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    return speaker
}

/** Bada icon-first tile — gaon ke kam-padhe user ke liye. */
@Composable
fun BigTile(
    icon: String, title: String, sub: String, bg: Color,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    Card(
        modifier = modifier.height(150.dp).clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(icon, fontSize = 44.sp)
            Spacer(Modifier.height(6.dp))
            Text(title, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, lineHeight = 30.sp)
            if (sub.isNotEmpty()) Text(sub, fontSize = 15.sp, color = Color.White.copy(alpha = 0.9f))
        }
    }
}

@Composable
fun SunaoButton(speaker: Speaker, text: String, label: String = "🔊 सुनाओ") {
    Button(
        onClick = { speaker.speak(text) },
        colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Ink),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.height(52.dp)
    ) { Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 20.dp, bottom = 10.dp)
    )
}

@Composable
fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) { Column(Modifier.padding(18.dp), content = content) }
}

@Composable
fun StepLine(n: Int, text: String, fontScale: Float) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(50)).background(Green700),
            contentAlignment = Alignment.Center
        ) { Text("$n", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        Spacer(Modifier.width(12.dp))
        Text(text, fontSize = (18 * fontScale).sp, lineHeight = (25 * fontScale).sp,
            color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Official sarkari site app ke andar. Data seedha sarkar se, hum store nahi karte. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebScreen(title: String, url: String, onBack: () -> Unit) {
    var progress by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().background(Green900).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⬅", fontSize = 26.sp, color = Color.White,
                modifier = Modifier.clickable { onBack() }.padding(horizontal = 8.dp))
            Column {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(url, fontSize = 12.sp, color = CreamCard)
            }
        }
        if (progress in 1..99) LinearProgressIndicator(
            progress = { progress / 100f }, modifier = Modifier.fillMaxWidth(), color = Amber
        )
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    webViewClient = WebViewClient()
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }
                    loadUrl(url)
                }
            }
        )
    }
}
