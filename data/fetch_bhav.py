#!/usr/bin/env python3
"""KisanDwaar mandi bhav fetch — bina data.gov.in API key ke.

Source: Mandi Price API (keyless public API, Agmarknet/data.gov.in data,
GODL-India). Docs: https://mandi-api.vercel.app/blog/agmarknet-2-api
Endpoint: GET https://mandi-api.onrender.com/v1/prices?state=Uttar Pradesh&market=<APMC>&limit=200
Rate limit: 100 requests / 15 min per IP — hum roz sirf 5 request karte hain.

Har mandi ke liye pichhle 21 din me report hui fasalon ka sabse taza
min/modal/max liya jata hai. Jo fasal report nahi hui, wo nahi dikhayi
jati — koi bhav invent nahi hota.
"""
import json, time, urllib.parse, urllib.request
from datetime import date, timedelta
from pathlib import Path

MANDIS = [
    # (id, Hindi name, district, lat, lng, Agmarknet market name)
    ("gorakhpur", "गोरखपुर मंडी", "गोरखपुर", 26.7606, 83.3732, "Gorakhpur APMC"),
    ("padrauna", "पडरौना (कुशीनगर) मंडी", "कुशीनगर", 26.905, 83.985, "Kushinagar APMC"),
    ("deoria", "देवरिया मंडी", "देवरिया", 26.5, 83.78, "Devariya APMC"),
    ("maharajganj", "महाराजगंज (आनंदनगर) मंडी", "महाराजगंज", 27.14, 83.56, "Anandnagar APMC"),
    ("basti", "बस्ती मंडी", "बस्ती", 26.81, 82.73, "Basti APMC"),
]
# Agmarknet commodity -> (Hindi, English, icon)
CROPS = {
    "Wheat": ("गेहूँ", "Wheat", "🌾"),
    "Paddy(Common)": ("धान", "Paddy", "🌾"),
    "Rice": ("चावल", "Rice", "🍚"),
    "Maize": ("मक्का", "Maize", "🌽"),
    "Mustard": ("सरसों", "Mustard", "🌼"),
    "Bengal Gram(Gram)(Whole)": ("चना", "Gram", "🫘"),
    "Red gram/Arhar/Tur(whole)": ("अरहर", "Arhar", "🫘"),
    "Potato": ("आलू", "Potato", "🥔"),
    "Onion": ("प्याज़", "Onion", "🧅"),
    "Tomato": ("टमाटर", "Tomato", "🍅"),
    "Banana": ("केला", "Banana", "🍌"),
    "Groundnut": ("मूंगफली", "Groundnut", "🥜"),
    "Garlic": ("लहसुन", "Garlic", "🧄"),
    "Gur(Jaggery)": ("गुड़", "Jaggery", "🍯"),
    "Masur Dal": ("मसूर दाल", "Masoor Dal", "🫘"),
}
ORDER = list(CROPS.keys())

def fetch(market):
    url = ("https://mandi-api.onrender.com/v1/prices?state="
           + urllib.parse.quote("Uttar Pradesh")
           + "&market=" + urllib.parse.quote(market) + "&limit=200")
    req = urllib.request.Request(url, headers={"Accept": "application/json",
                                                "User-Agent": "KisanDwaar/1.0"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.load(r).get("data", [])

def main():
    cutoff = (date.today() - timedelta(days=21)).isoformat()
    mandis, latest_date = [], ""
    for mid, name, district, lat, lng, market in MANDIS:
        rows = fetch(market)
        time.sleep(1)
        crops = []
        for comm in ORDER:
            crows = sorted([r for r in rows if r["commodity"] == comm],
                           key=lambda r: r["arrival_date"])
            if not crows or crows[-1]["arrival_date"] < cutoff:
                continue
            last = crows[-1]
            latest_date = max(latest_date, last["arrival_date"])
            history = [round(r["modal_price"]) for r in crows][-30:]
            hindi, en, icon = CROPS[comm]
            crops.append({
                "name": hindi, "en": en, "icon": icon,
                "modal": round(last["modal_price"]),
                "min": round(last["min_price"]),
                "max": round(last["max_price"]),
                "prev": history[-2] if len(history) > 1 else history[-1],
                "history": history,
            })
        if crops:
            mandis.append({"id": mid, "name": name, "district": district,
                           "lat": lat, "lng": lng, "crops": crops})
        print(mid, market, len(crops), "crops")
    if not mandis:
        raise SystemExit("Koi data nahi mila — purani bhav.json rehne do")
    d = date.fromisoformat(latest_date)
    months = ["जनवरी","फ़रवरी","मार्च","अप्रैल","मई","जून","जुलाई","अगस्त","सितंबर","अक्टूबर","नवंबर","दिसंबर"]
    out = {
        "date": f"{d.day} {months[d.month-1]} {d.year}",
        "source": "Agmarknet (भारत सरकार) — ताज़ा रिपोर्ट, कुछ फसलें पिछले दिनों की हो सकती हैं",
        "sample": False,
        "mandis": mandis,
    }
    p = Path(__file__).with_name("bhav.json")
    p.write_text(json.dumps(out, ensure_ascii=False, indent=1), encoding="utf-8")
    print("bhav.json updated:", out["date"], len(mandis), "mandis")

if __name__ == "__main__":
    main()
