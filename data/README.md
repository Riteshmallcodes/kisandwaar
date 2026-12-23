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
