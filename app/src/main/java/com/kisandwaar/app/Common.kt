package com.kisandwaar.app

import android.annotation.SuppressLint
import android.content.Context
import android.speech.tts.TextToSpeech
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "tile")
    Card(
        modifier = modifier.height(158.dp).scale(scale)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            Modifier.fillMaxSize()
                .background(Brush.linearGradient(listOf(bg, bg.copy(alpha = 0.72f))))
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                Modifier.size(62.dp).clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) { Text(icon, fontSize = 36.sp) }
            Spacer(Modifier.height(8.dp))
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
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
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

/** Official sarkari site app ke andar. Data seedha sarkar se, hum store nahi karte.
 *  BACK: pehle WebView history me peeche, history khatam ho tabhi screen band. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebScreen(title: String, url: String, onBack: () -> Unit) {
    var progress by remember { mutableStateOf(0) }
    var error by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    fun goBack() {
        val wv = webView
        if (wv != null && wv.canGoBack()) wv.goBack() else onBack()
    }
    // System back / gesture — WebView history pehle, phir pichli screen
    BackHandler { goBack() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Green900, Green700)))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⬅", fontSize = 28.sp, color = Color.White,
                modifier = Modifier.clickable { goBack() }.padding(horizontal = 10.dp, vertical = 4.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                Text(url, fontSize = 12.sp, color = CreamCard, maxLines = 1)
            }
            Text("🔄", fontSize = 24.sp,
                modifier = Modifier.clickable { error = false; webView?.reload() }.padding(8.dp))
        }
        if (progress in 1..99 && !error) LinearProgressIndicator(
            progress = { progress / 100f }, modifier = Modifier.fillMaxWidth(), color = Amber
        )
        if (error) {
            Column(
                Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("📡", fontSize = 64.sp)
                Spacer(Modifier.height(12.dp))
                Text("साइट नहीं खुली", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground)
                Text("इंटरनेट धीमा हो सकता है या सरकारी साइट बंद हो सकती है।\nफिर से कोशिश करें।",
                    fontSize = 18.sp, lineHeight = 26.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f))
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { error = false; webView?.reload() },
                    colors = ButtonDefaults.buttonColors(containerColor = Green700),
                    shape = RoundedCornerShape(18.dp), modifier = Modifier.height(60.dp).fillMaxWidth()
                ) { Text("🔄 फिर से खोलें", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { onBack() },
                    shape = RoundedCornerShape(18.dp), modifier = Modifier.height(56.dp).fillMaxWidth()
                ) { Text("⬅ वापस जाएँ", fontSize = 19.sp, fontWeight = FontWeight.Bold) }
            }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        webView = this
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        webViewClient = object : WebViewClient() {
                            override fun onReceivedError(
                                view: WebView?, request: WebResourceRequest?, err: WebResourceError?
                            ) {
                                // Sirf main page fail ho tab error screen; chhoti images ignore
                                if (request?.isForMainFrame == true) error = true
                            }
                        }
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
}

/** Loading skeleton — shimmer wale khaali card, spinner se behtar lagta hai. */
@Composable
fun SkeletonHome() {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f, targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a"
    )
    val c = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f * alpha + 0.05f)
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Box(Modifier.fillMaxWidth(0.7f).height(34.dp).clip(RoundedCornerShape(12.dp)).background(c))
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth(0.5f).height(22.dp).clip(RoundedCornerShape(10.dp)).background(c))
        Spacer(Modifier.height(20.dp))
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).height(158.dp).clip(RoundedCornerShape(28.dp)).background(c))
                Box(Modifier.weight(1f).height(158.dp).clip(RoundedCornerShape(28.dp)).background(c))
            }
            Spacer(Modifier.height(12.dp))
        }
        Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(28.dp)).background(c))
        Spacer(Modifier.height(18.dp))
        Text("जानकारी ला रहे हैं…", fontSize = 19.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f))
    }
}

/** Khaali/error haalat — bade akshar, retry button. */
@Composable
fun EmptyState(icon: String, title: String, sub: String, onRetry: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, fontSize = 58.sp)
        Spacer(Modifier.height(10.dp))
        Text(title, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground)
        Text(sub, fontSize = 17.sp, lineHeight = 24.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f))
        if (onRetry != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = Green700),
                shape = RoundedCornerShape(18.dp), modifier = Modifier.height(58.dp)
            ) { Text("🔄 फिर से कोशिश करें", fontSize = 19.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
