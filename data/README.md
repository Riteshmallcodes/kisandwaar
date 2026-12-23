# KisanDwaar Data Feed

App yahan se roz ka data padhta hai (raw GitHub URLs):
- `bhav.json` — mandi bhav. Format: `{date, source, sample, mandis:[{id,name,district,lat,lng,crops:[{name,en,icon,modal,min,max,prev,history[]}]}]}`
  - Asli data: Agmarknet via data.gov.in resource `9ef84268-d588-465a-a308-a864a43d0070`
  - Jab tak asli feed nahi, `sample:true` rakho — app "नमूना" label dikhayega.
- `sarkari.json` — roz 10–20 sarkari items. Format: `{updated, items:[{title,summary,category,link,date}]}`
  - Sirf verified khabar, official link (.gov.in) ke saath. Date = khabar/order ki date.
- `mills.json` — chini mills: `{mills:[{name,district,lat,lng}]}`

## Roz update ka tareeka
1. Subah Agmarknet se Purvanchal mandiyon ke bhav lo, `bhav.json` banao (`sample:false`, sahi date/source).
2. Sarkari khabrein PIB/UP govt sources se verify karke `sarkari.json` me 10–20 items daalo.
3. Commit + push. App khulte hi naya data dikhega — app update nahi chahiye.

## Bina API key ke asli bhav (24 Dec 2026 se live)
`python3 data/fetch_bhav.py` chalao — ye keyless Mandi Price API
(`https://mandi-api.onrender.com/v1/prices?state=Uttar Pradesh&market=<APMC>&limit=200`,
Agmarknet/data.gov.in data, GODL-India, 100 req/15min limit) se 5 mandiyon
(Gorakhpur, Kushinagar/Padrauna, Devariya, Anandnagar/Maharajganj, Basti)
ke pichhle 21 din me report hue asli min/modal/max bhav lekar
`bhav.json` (`sample:false`) bana deta hai. Kasia/Hata ki alag reporting
mandi Agmarknet me nahi hai, isliye wo list me nahi hain. Jo fasal report
nahi hui wo nahi dikhti — bhav kabhi invent mat karo. Daily cron yahi
script chalakar push kare. data.gov.in key mil jaye to seedha official
API par switch kar sakte hain.
