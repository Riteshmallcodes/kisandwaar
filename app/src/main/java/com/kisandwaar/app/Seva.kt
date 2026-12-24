package com.kisandwaar.app

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Official URLs (24 Dec 2026 ko verify kiye gaye)
object Official {
    const val BHULEKH = "https://upbhulekh.gov.in/"
    const val BHU_NAKSHA = "https://upbhunaksha.gov.in/"
    const val CANE_ENQUIRY = "https://enquiry.caneup.in/"
    const val CANE_HOME = "https://caneup.in/"
    const val CM_KAMAL = "https://cmkamal.up.gov.in/"
    const val PFMS_TRACKER = "https://pfms.gov.in/SitePages/DBT_StatusTracker.aspx"
    const val PM_KISAN = "https://pmkisan.gov.in/"
    const val RATION = "https://fcs.up.gov.in/"
    const val FARMER_REGISTRY = "https://upfr.agristack.gov.in/"
}

/** 🎋 Ganna Parchi — gaon ke user ka sabse bada kaam. Do one-tap button: agli parchi + paisa. */
@Composable
fun ParchiScreen(
    prefs: Prefs, mills: List<Mill>, lat: Double?, lng: Double?,
    speaker: Speaker, fontScale: Float,
    onRequestLocation: () -> Unit, onOpenWeb: (String, String) -> Unit
) {
    var farmerCode by remember { mutableStateOf(prefs.farmerCode) }
    var mill by remember { mutableStateOf(prefs.mill) }
    var showAllMills by remember { mutableStateOf(false) }

    // GPS se sabse paas ki mill (location phone par hi rehti hai)
    val nearest = if (lat != null && lng != null && mills.isNotEmpty())
        mills.minByOrNull { distanceKm(lat, lng, it.lat, it.lng) } else null
    val nearestKm = if (nearest != null && lat != null && lng != null)
        distanceKm(lat, lng, nearest.lat, nearest.lng) else null

    LaunchedEffect(nearest) {
        if (mill.isEmpty() && nearest != null) { mill = nearest.name; prefs.mill = nearest.name }
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Text("🎋 गन्ना पर्ची", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
            Text("अगली पर्ची कब आएगी और पैसा आया या नहीं — दोनों यहाँ देखें",
                fontSize = (18 * fontScale).sp, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(8.dp))
            SunaoButton(speaker, "गन्ना पर्ची। नीचे दो बड़े बटन हैं। पहला बटन अगली पर्ची और कैलेंडर के लिए है। दूसरा बटन भुगतान, यानी पैसा आया या नहीं, यह देखने के लिए है। अपनी मिल और किसान कोड एक बार भरकर सेव कर लें, फिर हर बार एक ही टैप में खुलेगा।")
            Spacer(Modifier.height(14.dp))

            // Mill selection: GPS auto + Khadda/Kaptanganj quick preset + sab mills
            InfoCard {
                Text("🏭 आपकी मिल", fontSize = 21.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                if (mill.isNotEmpty()) Text(mill, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Green700)
                if (nearest != null && nearestKm != null)
                    Text("📍 आपके सबसे पास: ${nearest.name} (${"%.0f".format(nearestKm)} km)",
                        fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                else {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onRequestLocation, modifier = Modifier.height(50.dp)) {
                        Text("📍 पास की मिल अपने आप चुनें", fontSize = 17.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("खड्डा चीनी मिल", "कप्तानगंज चीनी मिल").forEach { preset ->
                        FilterChip(
                            selected = mill == preset,
                            onClick = { mill = preset; prefs.mill = preset },
                            label = { Text(preset.replace(" चीनी मिल", ""), fontSize = 17.sp) }
                        )
                    }
                    FilterChip(selected = showAllMills, onClick = { showAllMills = !showAllMills },
                        label = { Text("सभी मिलें", fontSize = 17.sp) })
                }
                if (showAllMills) {
                    Spacer(Modifier.height(8.dp))
                    mills.forEach { m ->
                        val d = if (lat != null && lng != null) " — ${"%.0f".format(distanceKm(lat, lng, m.lat, m.lng))} km" else ""
                        Text(
                            (if (mill == m.name) "✅ " else "🏭 ") + m.name + " (${m.district})$d",
                            fontSize = 19.sp, color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { mill = m.name; prefs.mill = m.name; showAllMills = false }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            }

            // Farmer code save
            InfoCard {
                Text("🔢 आपका किसान कोड (Grower Code)", fontSize = 21.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text("पर्ची/सर्वे रसीद पर लिखा होता है। एक बार भरें, फोन में सेव रहेगा।",
                    fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = farmerCode,
                    onValueChange = { farmerCode = it; prefs.farmerCode = it },
                    label = { Text("किसान कोड", fontSize = 17.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = LocalTextStyle.current.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold)
                )
                if (farmerCode.isNotBlank())
                    Text("✅ सेव हो गया: $farmerCode", fontSize = 16.sp, color = Green700,
                        modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(8.dp))

            // DO BADE BUTTON — parchi calendar + payment
            BigTile("📅", "अगली पर्ची कब?", "कैलेंडर + सप्लाई टिकट देखें", Green700,
                Modifier.fillMaxWidth()) { onOpenWeb("गन्ना पर्ची कैलेंडर", Official.CANE_ENQUIRY) }
            Spacer(Modifier.height(12.dp))
            BigTile("💰", "पैसा आया या नहीं?", "भुगतान स्टेटस देखें", Color(0xFF8A5A00),
                Modifier.fillMaxWidth()) { onOpenWeb("गन्ना भुगतान स्टेटस", Official.CANE_ENQUIRY) }
            Spacer(Modifier.height(16.dp))

            InfoCard {
                Text("कैसे देखें — आसान तरीका", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                StepLine(1, "ऊपर वाला बड़ा बटन दबाएँ — गन्ना विभाग की सरकारी साइट खुलेगी।", fontScale)
                StepLine(2, "अपना ज़िला, मिल${if (mill.isNotEmpty()) " ($mill)" else ""} और गाँव चुनें।", fontScale)
                StepLine(3, "अपना नाम या किसान कोड${if (farmerCode.isNotBlank()) " ($farmerCode)" else ""} डालें, कैप्चा भरकर View दबाएँ।", fontScale)
                StepLine(4, "गन्ना कैलेंडर में अगली पर्ची की तारीख और सप्लाई टिकट में आई पर्ची देखें।", fontScale)
                StepLine(5, "भुगतान वाले हिस्से में देखें पैसा बैंक में आया या नहीं। मिल को 14 दिन में भुगतान करना होता है।", fontScale)
                Spacer(Modifier.height(8.dp))
                SunaoButton(speaker, "तरीका सुनिए। बड़ा बटन दबाएँ। ज़िला, मिल और गाँव चुनें। किसान कोड डालकर कैप्चा भरें और व्यू दबाएँ। कैलेंडर में अगली पर्ची की तारीख दिखेगी और भुगतान में पैसा आया या नहीं।")
            }

            InfoCard {
                Text("⚠️ ध्यान दें", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB3261E))
                Text(
                    "• पर्ची कभी बिकती नहीं — जल्दी पर्ची के नाम पर किसी को पैसा न दें।\n" +
                    "• कोई अधिकारी OTP या ATM PIN नहीं माँगता।\n" +
                    "• पर्ची न आए या पैसा अटके तो मुफ़्त हेल्पलाइन: 1800-121-3203\n" +
                    "• 2026-27 गन्ना दाम: अगैती ₹450, सामान्य ₹430 प्रति क्विंटल (घोषणा 3 दिसंबर 2026)।",
                    fontSize = (17 * fontScale).sp, lineHeight = (25 * fontScale).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** 📜 Bhulekh / Khatauni */
@Composable
fun BhulekhScreen(
    prefs: Prefs, speaker: Speaker, fontScale: Float,
    onOpenWeb: (String, String) -> Unit
) {
    var district by remember { mutableStateOf(prefs.district) }
    var tehsil by remember { mutableStateOf(prefs.tehsil) }
    var village by remember { mutableStateOf(prefs.village) }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Text("📜 भूलेख / खतौनी", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
            Text("अपनी ज़मीन की खतौनी घर बैठे मुफ़्त देखें",
                fontSize = (18 * fontScale).sp, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(8.dp))
            SunaoButton(speaker, "भूलेख। खतौनी देखने के लिए नीचे बड़ा बटन दबाएँ। सरकारी साइट खुलेगी। ज़िला, तहसील और गाँव चुनकर गाटा नंबर या अपने नाम से खोजें। खतौनी देखना बिल्कुल मुफ़्त है।")
            Spacer(Modifier.height(14.dp))

            BigTile("📜", "खतौनी देखें", "मुफ़्त — सरकारी साइट खुलेगी", Green700,
                Modifier.fillMaxWidth()) { onOpenWeb("भूलेख खतौनी", Official.BHULEKH) }
            Spacer(Modifier.height(12.dp))
            BigTile("🗺️", "भू-नक्शा देखें", "अपने प्लॉट का नक्शा", Color(0xFF5B4A8A),
                Modifier.fillMaxWidth()) { onOpenWeb("भू-नक्शा", Official.BHU_NAKSHA) }
            Spacer(Modifier.height(16.dp))

            InfoCard {
                Text("📌 मेरी जानकारी (फोन में सेव रहेगी)", fontSize = 21.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text("एक बार भर लें — साइट पर यही ज़िला, तहसील, गाँव चुनना है, बार-बार सोचना नहीं पड़ेगा।",
                    fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(district, { district = it; prefs.district = it },
                    label = { Text("ज़िला", fontSize = 17.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(tehsil, { tehsil = it; prefs.tehsil = it },
                    label = { Text("तहसील (जैसे खड्डा)", fontSize = 17.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(village, { village = it; prefs.village = it },
                    label = { Text("गाँव", fontSize = 17.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }

            InfoCard {
                Text("कैसे देखें — आसान तरीका", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                StepLine(1, "ऊपर \"खतौनी देखें\" बटन दबाएँ।", fontScale)
                StepLine(2, "\"भूलेख सेवाएं\" में \"खतौनी (अधिकार अभिलेख) की नक़ल देखें\" चुनें।", fontScale)
                StepLine(3, "ज़िला${if (district.isNotBlank()) " ($district)" else ""}, तहसील${if (tehsil.isNotBlank()) " ($tehsil)" else ""}, गाँव${if (village.isNotBlank()) " ($village)" else ""} चुनें।", fontScale)
                StepLine(4, "गाटा/खसरा नंबर, खाता नंबर या अपने नाम से खोजकर \"उद्धरण देखें\" दबाएँ।", fontScale)
                Spacer(Modifier.height(6.dp))
                Text(
                    "• मुफ़्त वाली नकल सिर्फ़ देखने के लिए है (अप्रमाणित प्रति)।\n" +
                    "• बैंक/कचहरी के लिए प्रमाणित नकल ऑनलाइन ₹15 में उसी साइट से मिलती है, या तहसील/CSC से लें।\n" +
                    "• नाम या हिस्सा गलत हो तो लेखपाल/तहसील से सुधार होगा, साइट से नहीं।\n" +
                    "• मदद: राजस्व परिषद 0522-2217144",
                    fontSize = (17 * fontScale).sp, lineHeight = (25 * fontScale).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** 👩 CM Kamal Yojana — verified detail + status steps (24 Dec 2026) */
@Composable
fun CmKamalScreen(speaker: Speaker, fontScale: Float, onOpenWeb: (String, String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Text("👩 सीएम कमल योजना", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
            Text("मुख्यमंत्री कर्मशील आत्मनिर्भर महिला लाभ योजना — महिलाओं को ₹20,000 सहायता",
                fontSize = (18 * fontScale).sp, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(8.dp))
            SunaoButton(speaker, "सीएम कमल योजना। इसमें पात्र महिलाओं को कुल बीस हज़ार रुपये मिलते हैं, दस दस हज़ार की दो किस्तों में। पहली किस्त बाईस दिसंबर दो हज़ार छब्बीस को एक करोड़ महिलाओं को भेजी गई। अपना स्टेटस देखने के लिए नीचे बड़ा बटन दबाएँ।")
            Spacer(Modifier.height(14.dp))

            BigTile("✅", "मेरा स्टेटस देखें", "आवेदन पास हुआ? पैसा आया?", Color(0xFF9C2B5E),
                Modifier.fillMaxWidth()) { onOpenWeb("CM कमल स्टेटस", Official.CM_KAMAL) }
            Spacer(Modifier.height(12.dp))
            BigTile("🏦", "बैंक में पैसा चेक करें", "PFMS से DBT स्टेटस", Color(0xFF8A5A00),
                Modifier.fillMaxWidth()) { onOpenWeb("PFMS DBT स्टेटस", Official.PFMS_TRACKER) }
            Spacer(Modifier.height(16.dp))

            InfoCard {
                Text("💰 योजना में क्या मिलता है", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "• कुल ₹20,000 अनुदान — ₹10,000 + ₹10,000, दो किस्तों में DBT से बैंक खाते में। यह पैसा वापस नहीं करना है।\n" +
                    "• पहली किस्त ₹10,000 — 22 दिसंबर 2026 को वाराणसी से 1 करोड़ पात्र महिलाओं को जारी हुई।\n" +
                    "• दूसरी किस्त ₹10,000 — काम/व्यवसाय चुनने, ट्रेनिंग पूरी करने और बैंक लोन पास होने पर मिलेगी। इसकी पक्की तारीख अभी घोषित नहीं हुई है।\n" +
                    "• साथ में बिना ब्याज, बिना गिरवी ₹10 लाख तक का व्यवसाय लोन (पहले ₹5 लाख तक, चुकाने पर आगे)। लोन वापस करना होता है।\n" +
                    "• पंजीकरण 15 दिसंबर 2026 से शुरू हुआ था, आधिकारिक पोर्टल: cmkamal.up.gov.in",
                    fontSize = (17 * fontScale).sp, lineHeight = (25 * fontScale).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            InfoCard {
                Text("👩 कौन पात्र है", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "• यूपी की स्थायी निवासी महिला, नाम यूपी मतदाता सूची में हो।\n" +
                    "• उम्र 18 से 60 साल (1 जनवरी 2027 को)।\n" +
                    "• एक परिवार से सिर्फ़ एक महिला।\n" +
                    "• अपने नाम का आधार से जुड़ा बैंक खाता हो।\n" +
                    "• महिला या पति आयकर (income tax) देने वाले न हों।\n" +
                    "• नियमित सरकारी कर्मचारी और कुछ जनप्रतिनिधि/उनकी पत्नियाँ पात्र नहीं हैं।",
                    fontSize = (17 * fontScale).sp, lineHeight = (25 * fontScale).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            InfoCard {
                Text("✅ स्टेटस कैसे चेक करें (2 तरीके)", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text("तरीका 1 — आवेदन का स्टेटस", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Green700)
                StepLine(1, "ऊपर \"मेरा स्टेटस देखें\" बटन दबाएँ — cmkamal.up.gov.in खुलेगा।", fontScale)
                StepLine(2, "\"आवेदन की स्थिति\" (Application Status) पर दबाएँ।", fontScale)
                StepLine(3, "आवेदन नंबर डालें, कैप्चा भरें और सबमिट करें। पंजीकृत मोबाइल चालू रखें, स्टेटस SMS से भी आता है।", fontScale)
                Spacer(Modifier.height(6.dp))
                Text("तरीका 2 — पैसा बैंक में आया या नहीं", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Green700)
                StepLine(1, "सबसे पक्का तरीका: बैंक पासबुक अपडेट कराएँ, ATM मिनी-स्टेटमेंट या बैंक SMS देखें।", fontScale)
                StepLine(2, "या ऊपर \"बैंक में पैसा चेक करें\" दबाकर PFMS पर Category में \"Any Other External System\", DBT Status में \"Payment\" चुनें, आवेदन ID (CMKAMAL से शुरू) और कैप्चा डालकर Search करें।", fontScale)
                Spacer(Modifier.height(6.dp))
                Text(
                    "स्टेटस का मतलब:\n" +
                    "• Submitted = फॉर्म पहुँच गया, जाँच बाकी है।\n" +
                    "• Pending / Pending Verification = दस्तावेज़/पहचान की जाँच चल रही है।\n" +
                    "• Payment Pending = आवेदन पास है, पैसा अभी खाते में नहीं पहुँचा।",
                    fontSize = (17 * fontScale).sp, lineHeight = (25 * fontScale).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            InfoCard {
                Text("❓ पैसा नहीं आया तो क्या करें", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "• पहले बैंक स्टेटमेंट देखें, सिर्फ़ SMS पर भरोसा न करें।\n" +
                    "• जाँचें बैंक खाता चालू है और आधार से जुड़ा (Aadhaar-seeded / NPCI mapped) है।\n" +
                    "• दोबारा आवेदन न करें। आवेदन ID, आधार और पासबुक लेकर CSC, ग्राम पंचायत सचिवालय या बैंक शाखा जाएँ।\n" +
                    "• PFMS हेल्पलाइन: 1800 118 111 · यूपी CM हेल्पलाइन: 1076\n" +
                    "• कोई OTP, PIN या पैसा माँगे तो धोखा है — सरकारी काम मुफ़्त है।",
                    fontSize = (17 * fontScale).sp, lineHeight = (25 * fontScale).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                "जानकारी 24 दिसंबर 2026 को सत्यापित — स्रोत: cmkamal.up.gov.in, Economic Times, Business Standard, Jagran (22–23 दिसंबर 2026)। नियम बदल सकते हैं, अंतिम जानकारी सरकारी पोर्टल पर ही मानें।",
                fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                modifier = Modifier.padding(vertical = 10.dp)
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** 🏛️ Sarkari Kaam — roz 10-20 sarkari items (GitHub feed se) */
@Composable
fun SarkariScreen(
    items: List<SarkariItem>, updated: String, fromNet: Boolean,
    speaker: Speaker, fontScale: Float, onOpenWeb: (String, String) -> Unit
) {
    val ctx = LocalContext.current
    var filter by remember { mutableStateOf("सभी") }
    val cats = listOf("सभी") + items.map { it.category }.distinct()
    val shown = if (filter == "सभी") items else items.filter { it.category == filter }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Text("🏛️ सरकारी काम", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
            Text("रोज़ की सरकारी खबरें और काम — आसान भाषा में",
                fontSize = (18 * fontScale).sp, color = MaterialTheme.colorScheme.onBackground)
            Text(
                if (fromNet) "✅ ताज़ा जानकारी · अपडेट: $updated" else "📦 फोन में सेव जानकारी · अपडेट: $updated (इंटरनेट आने पर नई आएगी)",
                fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                cats.take(5).forEach { c ->
                    FilterChip(selected = filter == c, onClick = { filter = c },
                        label = { Text(c, fontSize = 16.sp) })
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        if (shown.isEmpty()) item {
            EmptyState("🏛️", "अभी खबर नहीं है", "नई सरकारी जानकारी आते ही यहाँ दिखेगी। नीचे खींचकर ताज़ा करें।")
        }
        items(shown) { item ->
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.category, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White,
                        modifier = Modifier.background(Green700, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(item.date, fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                }
                Spacer(Modifier.height(8.dp))
                Text(item.title, fontSize = (21 * fontScale).sp, fontWeight = FontWeight.ExtraBold,
                    lineHeight = (28 * fontScale).sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(item.summary, fontSize = (17 * fontScale).sp, lineHeight = (25 * fontScale).sp,
                    color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SunaoButton(speaker, item.title + "। " + item.summary)
                    Button(
                        onClick = { onOpenWeb(item.title, item.link) },
                        colors = ButtonDefaults.buttonColors(containerColor = Green700),
                        shape = RoundedCornerShape(16.dp), modifier = Modifier.height(52.dp)
                    ) { Text("सरकारी साइट ➜", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "🏛️ ${item.title}\n${item.summary}\n${item.link}\n— किसान द्वार ऐप से")
                            }
                            ctx.startActivity(Intent.createChooser(send, "भेजें"))
                        },
                        shape = RoundedCornerShape(16.dp), modifier = Modifier.height(52.dp)
                    ) { Text("📤", fontSize = 18.sp) }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** 🧾 Baaki sarkari seva list */
@Composable
fun SevaScreen(fontScale: Float, onNavigate: (String) -> Unit, onOpenWeb: (String, String) -> Unit) {
    data class Seva(val icon: String, val title: String, val sub: String, val action: () -> Unit)
    val list = listOf(
        Seva("🎋", "गन्ना पर्ची + भुगतान", "अगली पर्ची कब, पैसा आया?") { onNavigate("parchi") },
        Seva("📜", "भूलेख / खतौनी", "ज़मीन का रिकॉर्ड देखें") { onNavigate("bhulekh") },
        Seva("🗺️", "भू-नक्शा", "प्लॉट का नक्शा") { onOpenWeb("भू-नक्शा", Official.BHU_NAKSHA) },
        Seva("👩", "सीएम कमल योजना", "₹10,000 स्टेटस चेक करें") { onNavigate("cmkamal") },
        Seva("🌾", "PM किसान स्टेटस", "₹2,000 किस्त आई या नहीं") { onOpenWeb("PM किसान", Official.PM_KISAN) },
        Seva("🍚", "राशन कार्ड", "नाम सूची में देखें") { onOpenWeb("राशन कार्ड", Official.RATION) },
        Seva("🪪", "किसान पहचान (Farmer ID)", "मुफ़्त पंजीकरण") { onOpenWeb("किसान रजिस्ट्री", Official.FARMER_REGISTRY) },
        Seva("🏛️", "सरकारी काम", "रोज़ की सरकारी खबरें") { onNavigate("sarkari") }
    )
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Text("🧾 सरकारी सेवा", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))
        }
        items(list) { s ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable { s.action() },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.icon, fontSize = 40.sp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, fontSize = (23 * fontScale).sp, fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface)
                        Text(s.sub, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                    }
                    Text("➜", fontSize = 26.sp, color = Green700)
                }
            }
        }
        item {
            Text("सभी सेवाएँ सरकारी वेबसाइट पर खुलती हैं। आपका डेटा हमारे पास नहीं जाता।",
                fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                modifier = Modifier.padding(vertical = 14.dp))
            Spacer(Modifier.height(16.dp))
        }
    }
}
