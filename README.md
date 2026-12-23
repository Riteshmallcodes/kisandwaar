# 🌾 किसान द्वार (KisanDwaar)

पूर्वांचल के किसानों के लिए Hindi-first Android app — गन्ना पर्ची, भूलेख/खतौनी,
मंडी भाव, CM कमल योजना स्टेटस और रोज़ की सरकारी खबरें, एक ही जगह।
बड़े अक्षर, बड़े बटन, 🔊 सुनाओ (Hindi TTS) — कम पढ़े users के लिए बनाया गया।

**Owner:** Ritesh Kumar Mall (Pawan) · **Package:** `com.kisandwaar.app` · **Version:** 1.0

## Sections
- **🏠 घर** — बड़े icon tile: गन्ना पर्ची, भूलेख, CM कमल ₹10,000, सरकारी काम, मंडी भाव
- **🎋 गन्ना पर्ची** — अगली पर्ची/कैलेंडर + भुगतान स्टेटस (दो बड़े बटन), GPS से पास की
  चीनी मिल (खड्डा/कप्तानगंज preset), किसान कोड फोन में सेव, official enquiry.caneup.in
- **📜 भूलेख** — खतौनी (upbhulekh.gov.in) + भू-नक्शा (upbhunaksha.gov.in), ज़िला/तहसील/गाँव सेव
- **👩 CM कमल योजना** — verified जानकारी, पात्रता, स्टेटस चेक के 2 तरीके (पोर्टल + PFMS)
- **🏛️ सरकारी काम** — रोज़ 10–20 सरकारी खबरें आसान Hindi में (`data/sarkari.json` feed)
- **📈 मंडी भाव** — मंडी चुनें (GPS से पास वाली), खोज, ⭐ पसंदीदा फसल, दो मंडी तुलना,
  फसल detail + 7/30 दिन graph, WhatsApp share, सुनाओ
- **🧾 सरकारी सेवा** — PM किसान, राशन कार्ड, किसान पहचान (Farmer ID) आदि official links
- **👤 मेरी जानकारी** — सब फोन पर, कोई login नहीं, बड़े अक्षर + dark mode

## Data kaise update hota hai (bina server)
App is repo ke `data/` folder se JSON padhta hai:
- `data/bhav.json` — mandi bhav (Agmarknet/data.gov.in se roz update)
- `data/sarkari.json` — roz ki sarkari khabrein (10–20 items)
- `data/mills.json` — chini mill list + coordinates

App pehle feed try karta hai, fail ho to phone cache, phir bundled sample.
**Sample bhav app me saaf "नमूना" label ke saath dikhte hain** — asli bhav
feed update hote hi bina app update ke aa jayenge.

## Build
- Kotlin + Jetpack Compose, Material 3, minSdk 24, targetSdk 34
- JDK 17, Gradle 8.7, AGP 8.5.2
- `./gradlew assembleRelease`
- Release signing: `keystore/` folder (gitignored — **kabhi commit mat karna**)

## Permissions
Sirf 3: `INTERNET`, `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`
(location sirf paas ki mandi/mill chunne ke liye, phone se bahar nahi jati)

## Disclaimer
Yeh sarkari app nahi hai. Sabhi sevayein official sarkari websites par khulti
hain; data seedha wahin se aata hai. Bhav/scheme ki antim jaankari official
source par hi maanein.
