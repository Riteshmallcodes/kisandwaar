# PRD — KisanDwaar (किसान द्वार)
**Owner:** Pawan (Ritesh Kumar Mall) · **Builder:** Tillu · **Version:** 1.0 · **Date:** 24 Dec 2026
**Status:** Draft — Pawan ki approval ke baad build shuru hoga

---

## 1. Problem
Purvanchal (Gorakhpur, Kushinagar, Deoria, Maharajganj, Basti) ke kisan ko apni
fasal ka sahi mandi bhav roz nahi milta. Wo ya to mandi jaakar pata karta hai,
ya aadhiya/commission agent jo bol de wahi maan leta hai. Maujooda apps English-
heavy hain, bade font nahi, aur poore India par focus karte hain — local mandi
dhundhna mushkil hota hai.

## 2. Target User
- Chhota-madhyam kisan, 25–60 saal, Hindi bolne wala
- Phone: 4GB RAM Android (Poco/Redmi/Realme class), data pack limited
- Roz subah bhav dekhna chahta hai, WhatsApp par share karta hai
- Pawan ki reel audience (scheme/kisan content) se pehle users aayenge

## 3. Goal (V1)
Ek halka (<15 MB), tez, Hindi-first Android app jo roz ke verified mandi bhav
bade aksharon me dikhaye — bina login, bina server kharcha.

**Success metrics:** 1,000 installs pehle 60 din me (reels se), 30% users hafte
me 3+ baar app kholein, crash-free 99%+.

## 4. Features

### V1 (pehla APK)
1. **Home — Aaj ke Bhav:** chuni hui mandi ke bhav, har fasal card par:
   naam (Hindi + photo/icon), modal price bada, min–max chhota,
   kal se upar/neeche teer (▲▼) aur ₹ antar.
2. **Mandi chuno:** jila → mandi list (pehle Purvanchal ke 5 jile), pasandida
   mandi save, 2 mandiyon ke bhav compare.
3. **Fasal detail:** 7/30 din ka graph, us fasal ke bhav dusri mandiyon me.
4. **Search:** fasal naam Hindi/English dono se.
5. **WhatsApp share:** ek tap me bhav ki saaf image/text share.
6. **Sunao button (TTS):** bhav bolkar sunaye — kam padhe users ke liye.
7. **Offline:** aakhri bhav phone me cache, bina net ke bhi dikhe + "data
   kitna purana hai" saaf likha ho.
8. **Bada font mode** default ON; dark/light dono.

### V2
- Pasandida fasal par bhav alert notification
- Mausam (IMD) apne jile ka
- MSP list aur sarkari kharid kendra ki jaankari
- Hindi ke alawa Bhojpuri shabdon ka option

### V3
- Play Store release, AdMob ads, AdPocket cross-promo
- Fasal bechne ke liye khariddar listing (bahut baad me, pehle bharosa)

## 5. Data — kahan se aayega, kaun manage karega
- **Source:** data.gov.in par Agmarknet (Govt. of India) ka free daily mandi
  price dataset/API. Sarkari data, verified, kharcha shunya.
- **Pipeline:** Tillu roz subah data kheenchkar, saaf karke, ek JSON file
  GitHub repo me update karega. App khulte hi wo file padhega.
  → App update kiye bina roz naye bhav (dynamic, bina server).
- **Fallback:** data na mile to aakhri cache + purani date ka label. Galat/
  banaya hua bhav kabhi nahi dikhega.
- **Har screen par** source + date: "Source: Agmarknet, 24 Dec 2026".

## 6. Tech
- **Kotlin + Jetpack Compose**, Material 3, premium dark UI (mockup style)
- Room (cache), WorkManager (roz subah background refresh), TTS Hindi
- APK signed release keystore se (Pawan ke naam) — Play Protect warning
  kam karne ke liye: sahi signing, koi khatarnak permission nahi
  (sirf Internet), Play Store par jaane par warning khatm.
- Backend server: **koi nahi** (GitHub JSON feed). Account/login V1 me nahi.

## 7. Distribution
1. Pehle direct APK — reels ke caption/DM (LINK keyword) se download link
2. Phir Play Store (₹1,700 one-time developer fee — Pawan decide karega kab)
3. Har reel ke end me 2-second app promo

## 8. Monetization
- V1: koi ad nahi (pehle bharosa aur users)
- V3: AdMob banner + interstitial (bhav dekhne ke baad), AdPocket promo slot

## 9. Risks
- Agmarknet data kabhi-kabhi 1 din late → date label se paar-darshita
- Play Protect "harmful" warning direct APK par → signed APK + kam permission
  + Play Store roadmap; users ko reel me install steps samjhana
- Bade competitor apps → jeet local focus + Hindi + bada font se

## 10. Build Plan
1. UI mockup approval (Pawan) — 1 din
2. Data pipeline (Agmarknet → GitHub JSON) — Tillu setup karega
3. App V1 build + APK test Pawan ke Poco M6 Pro par
4. Reel se launch, feedback, V2

## Update (24 Dec 2026, Pawan ka sujhaav)
- **Auto mandi detection:** App pehli baar location permission maangega,
  GPS se sabse paas wali mandi khud chun lega ("Aapke paas: Gorakhpur
  Mandi, 12 km"). User chahe to badal sakta hai. Permission na de to
  manual jila-mandi selection.
- Mandi list me har mandi ke coordinates rahenge (JSON feed me), doori
  phone par hi calculate hogi — location server par nahi jayegi.

## Update 2 (24 Dec 2026, Pawan ka sujhaav) — "Sarkari Seva" section
App me ek alag section hoga jisme kisan ki roz ki sarkari cheezein ek tap me:
- **Bhulekh / Khatauni** — UP Bhulekh portal (upbhulekh.gov.in), jila-tehsil-
  gaon pehle se bhara hua, sirf khata number daalna pade
- **Bhu-Naksha** — plot ka naksha
- **Ganne ki Parchi** — UP Ganna vibhag (enquiry.caneup.in / e-Ganna),
  kisan code save rahega, parchi/calendar/payment status ek tap me
- **PM Kisan status**, **Ration card** list, **Kisan registration** status
- Tarika: official website app ke andar khulegi (WebView), user ki details
  (jila, gaon, kisan code) phone me save — dobara type nahi karna padega.
  Data hum store nahi karenge, seedha sarkari site se aayega.

## Naam Final (24 Dec 2026)
**KisanDwaar (किसान द्वार)** — Pawan ne chuna. Web/Play Store search me ye
naam khaali mila (KisanSaathi, FasalVaani, Khetora pehle se liye hue hain).
Play Store title: "KisanDwaar — Mandi Bhav, Bhulekh, Ganna Parchi"
