# KisanDwaar V1 — Build Notes (24 Dec 2026)

## Toolchain (is machine par)
- JDK 17 (Temurin) + Gradle 8.7 + Android SDK platform 34 / build-tools 34.0.0
  sab `~/workspace/toolchain/` me install hai (system me kuch nahi tha).
- Is VM par Gradle daemon ka network isolated hai (proxy MITM + IPv6 loopback issue),
  isliye dependencies curl se local Maven repo (`~/workspace/toolchain/m2repo`)
  me laakar offline build kiya gaya. Pawan ke laptop par normal
  `./gradlew assembleRelease` chalega (internet se dependencies aayengi).
- Local build command yahan:
  `gradle -I /tmp/local-init.gradle assembleRelease --offline`
  (init script local m2repo jodta hai; repo ke settings.gradle.kts me
  google()/mavenCentral() hi hain — Pawan ke liye normal setup)

## App
- Package `com.kisandwaar.app`, version 1.0 (code 1), minSdk 24, targetSdk 34
- Kotlin + Jetpack Compose + Material 3, deep-green/warm-cream, bade akshar
- Permissions sirf 3: INTERNET, ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION
- Koi login/server nahi. Profile/details sirf phone par (SharedPreferences).
- Room/WorkManager ki jagah halka cache (file + SharedPreferences) use kiya —
  4GB RAM phone + chhota APK ke liye. Background refresh V2 me.

## Data feed
- App `https://raw.githubusercontent.com/Riteshmallcodes/kisandwaar/main/data/`
  se `bhav.json`, `sarkari.json`, `mills.json` padhta hai.
- **GitHub repo abhi bana nahi**: Muse GitHub App ko repo-create permission nahi
  hai (403). Pawan ko github.com par `kisandwaar` naam ka public repo banana
  hoga, phir ye poora folder (keystore/ chhodkar) push karna hoga.
  Tab tak app bundled sample/seed data se chalta hai.
- Bhav abhi **sample** hai, app me saaf "⚠️ नमूना भाव" label ke saath.
  Asli bhav ke liye data.gov.in par free account -> API key ->
  Agmarknet resource `9ef84268-d588-465a-a308-a864a43d0070` se roz
  Purvanchal mandiyon ka data kheenchkar `data/bhav.json` update karo
  (`sample:false`, sahi date/source). Key app me daalne ki jagah
  `Data.kt` me `Config.DATA_GOV_API_KEY` hai, lekin behtar hai key
  GitHub Action secret me rakho aur feed pipeline se bhav.json banao.

## Roz ka update (proposed automation)
Roz subah ~7 baje ek cron/agent job:
1. data.gov.in Agmarknet API se Gorakhpur/Kushinagar/Deoria/Maharajganj/Basti
   mandiyon ke bhav lo -> `data/bhav.json` banao (kal ka modal `prev` me,
   history me aaj jodo, 30 din rakho).
2. PIB / UP govt / caneup / fcs.up.gov.in se 10–20 sarkari items verify
   karke `data/sarkari.json` banao (Hindi title, 2-3 line summary,
   category, official link, date). Bina verify kiye kuch mat daalo.
3. Repo me commit + push. App khulte hi naya data.

## Keystore
- `keystore/kisandwaar.jks` (alias `kisandwaar`), password
  `keystore/keystore.properties` me (chmod 600, gitignored).
- **Pawan: keystore + password ka backup zaroor rakho** (Drive/pen drive).
  Kho gaya to app update/Play Store release nahi hoga.
- GitHub par keystore/password KABHI commit mat karna (.gitignore me hai).

## Verified official URLs (24 Dec 2026)
- Bhulekh: https://upbhulekh.gov.in/ · Bhu-Naksha: https://upbhunaksha.gov.in/
- Ganna parchi/payment: https://enquiry.caneup.in/ (helpline 1800-121-3203)
- CM Kamal: https://cmkamal.up.gov.in/ · PFMS: https://pfms.gov.in/SitePages/DBT_StatusTracker.aspx
- PM Kisan: https://pmkisan.gov.in/ · Ration: https://fcs.up.gov.in/
- Farmer Registry: https://upfr.agristack.gov.in/

## CM Kamal verified facts (24 Dec 2026)
- Mukhyamantri Karmasheel Atmanirbhar Mahila Labh Yojana; kul ₹20,000
  (₹10,000 + ₹10,000 DBT), pehli kist 22 Dec 2026 ko 1 crore mahilaon ko.
- Dusri kist: vyavsay chunein + training + bank loan approval; date ghoshit nahi.
- Bina byaj/girvi ₹10 lakh tak loan (pehle ₹5 lakh).
- Patrta: UP nivasi, voter list, 18–60 (1 Jan 2027), ek parivar ek mahila,
  Aadhaar-linked bank account, mahila/pati income-tax payer na hon.
- Status: cmkamal.up.gov.in -> आवेदन की स्थिति; paisa PFMS DBT tracker /
  bank passbook se. PFMS helpline 1800 118 111, CM helpline 1076.
- Sources: Economic Times, Business Standard, Jagran, GadgetsNow (22–23 Dec 2026).

## V1 APK (verified 24 Dec 2026)
- `KisanDwaar-v1.0.apk` — 1.2 MB, package `com.kisandwaar.app`, version 1.0 (1)
- minSdk 24, targetSdk 34, label "किसान द्वार"
- Permissions: INTERNET, ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION
  (+ app ka apna DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION, AndroidX se)
- apksigner verify: OK, v2 scheme, 1 signer
  (CN=KisanDwaar, O=Ritesh Kumar Mall, L=Gorakhpur)
- SHA-256: b7193eb3dbebdba262072e56147b1734398e3a110541abed7760258b8dfb8a0d
- Build: assembleRelease (R8 minify + shrink), compile-clean.
  Emulator/device test nahi hua — Pawan ke Poco M6 Pro par test karna hai.
- Local git repo taiyaar hai (main branch, pehla commit ho gaya,
  keystore/APK gitignored). GitHub par `kisandwaar` repo banakar
  `git remote add origin https://github.com/Riteshmallcodes/kisandwaar.git`
  + `git push -u origin main` karna baaki hai.

## V1.1 (24 Dec 2026) — Back fix + premium UI + mazboot data
- **BACK navigation fix (Pawan ki shikayat):** proper back stack. Har screen se
  system back/gesture = ek step peeche; WebView me pehle page history, phir
  pichli screen; sirf Home se app band hota hai. Header wala ⬅ bhi wahi karta hai.
- UI: gradient header/tiles, press animation, bade rounded card + shadow,
  icon chip, bhav up/down pill, screen transition, loading skeleton,
  empty states, pull-to-refresh + header refresh button, data-age label.
- Data/backend: stale-while-revalidate (cache turant, background refresh),
  retry with backoff (3 tries), JSON schema validation cache se pehle
  (kharab data purana cache nahi bigaadta), atomic cache write,
  WebView error screen + retry + reload button.
- Bhav ab asli hai (keyless Mandi Price API, data/fetch_bhav.py, sample:false).
- GitHub repo LIVE: github.com/Riteshmallcodes/kisandwaar — code+data push ho gaya.
- V1.1 APK: 1.23 MB, version 1.1 (code 2), wahi keystore se signed,
  permissions wahi 3. Device test Pawan ke Poco par baaki.

## V1.2 (24 Dec 2026) — Design 1 (Pawan-approved mockup) poore app me
- Pawan ne v1.1 UI reject kiya ("itna gatiya ui"), 4 design options me se
  Design 1 chuna: deep emerald gradient hero header (curved bottom, field/wheat
  line-art, sprout logo + tagline, bell + avatar, "नमस्ते, किसान भाई",
  mandi pill chip), mint background, 2x2 white service cards (tinted icon
  circle, chevron, accent bar), mandi bhav card (real top crop, change pill,
  sparkline, mint update strip), bottom nav 5 items (होम selected green pill,
  मंडी भाव, raised center sprout खेती सलाह=seva, योजनाएं=sarkari, प्रोफाइल).
- Saare inner screens same design language: compact emerald header, ScreenHead
  (tinted icon circle + title + accent bar), white rounded cards. Emoji icons
  hata kar custom Compose Canvas line icons (Design.kt: sugarcane, doc-seal,
  woman, govt building, wheat, sprout aadi). Koi nayi dependency nahi.
- Back-stack fix, data layer, TTS sunao, dark mode — sab barkarar.
- V1.2 APK: 1.21 MB, version 1.2 (code 3), wahi keystore, apksigner v2 OK,
  permissions wahi 3. Device test Pawan ke Poco par baaki.
