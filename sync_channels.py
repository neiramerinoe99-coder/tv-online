import json
import re
import urllib.parse
import urllib.request

URL = "https://embed.ksdjugfssddeports.com"
BASE_LOGO = "https://raw.githubusercontent.com/tv-logo/tv-logos/main/countries/"

LOGO_MAP = {
    "espn": BASE_LOGO + "united-states/espn-us.png",
    "fox": BASE_LOGO + "united-states/fox-sports-1-us.png",
    "tyc": BASE_LOGO + "argentina/tyc-sports-ar.png",
    "directv": BASE_LOGO + "argentina/dsports-ar.png",
    "dsports": BASE_LOGO + "argentina/dsports-ar.png",
    "tntsports": BASE_LOGO + "argentina/tnt-sports-ar.png",
    "tudn": BASE_LOGO + "mexico/tudn-mx.png",
    "golperu": BASE_LOGO + "peru/gol-peru-pe.png",
    "liga1": BASE_LOGO + "peru/liga-1-max-pe.png",
    "win": BASE_LOGO + "colombia/win-sports-co.png",
    "movistar": BASE_LOGO + "peru/movistar-deportes-pe.png",
    "dazn": BASE_LOGO + "spain/dazn-1-es.png",
    "bein": BASE_LOGO + "united-states/bein-sports-us.png",
    "tnt": BASE_LOGO + "united-states/tnt-us.png",
    "hbo": BASE_LOGO + "united-states/hbo-us.png",
    "cinecanal": BASE_LOGO + "mexico/cinecanal-mx.png",
    "space": BASE_LOGO + "argentina/space-ar.png",
    "america": BASE_LOGO + "peru/america-television-pe.png",
    "latina": BASE_LOGO + "peru/latina-pe.png",
    "atv": BASE_LOGO + "peru/atv-pe.png",
    "willax": BASE_LOGO + "peru/willax-pe.png",
    "panamericana": BASE_LOGO + "peru/panamericana-pe.png",
    "canaln": BASE_LOGO + "peru/canal-n-pe.png",
    "caracol": BASE_LOGO + "colombia/caracol-tv-co.png",
    "rcn": BASE_LOGO + "colombia/canal-rcn-co.png",
    "telefe": BASE_LOGO + "argentina/telefe-ar.png",
    "eltrece": BASE_LOGO + "argentina/el-trece-ar.png",
    "estrellas": BASE_LOGO + "mexico/las-estrellas-mx.png",
    "azteca": BASE_LOGO + "mexico/azteca-uno-mx.png",
    "cnn": BASE_LOGO + "united-states/cnn-en-espanol-us.png",
    "discovery": BASE_LOGO + "united-states/discovery-channel-icon-us.png",
    "history": BASE_LOGO + "united-states/history-us.png",
    "cartoon": BASE_LOGO + "united-states/cartoon-network-us.png",
    # Nuevos logos agregados
    "canal5": BASE_LOGO + "mexico/canal-5-mx.png",
    "warner": BASE_LOGO + "mexico/warner-tv-mx.png",
    "starchannel": BASE_LOGO + "mexico/star-channel-mx.png",
    "cinemax": BASE_LOGO + "united-states/cinemax-us.png",
    "telemundo": BASE_LOGO + "united-states/telemundo-us.png",
    "pasiones": BASE_LOGO + "united-states/pasiones-us.png",
    "tlnovelas": BASE_LOGO + "mexico/tlnovelas-mx.png",
    "univision": BASE_LOGO + "united-states/univision-us.png",
    "fx": BASE_LOGO + "united-states/fx-us.png",
    "goldenplus": BASE_LOGO + "mexico/golden-plus-mx.png",
    "goldenedge": BASE_LOGO + "mexico/golden-edge-mx.png",
    "golden": BASE_LOGO + "mexico/golden-mx.png",
    "axn": BASE_LOGO + "mexico/axn-mx.png",
    "studiouniversal": BASE_LOGO + "mexico/studio-universal-mx.png",
    "universal": BASE_LOGO + "mexico/universal-tv-mx.png",
    "multipremier": BASE_LOGO + "mexico/multipremier-mx.png",
    "amc": BASE_LOGO + "united-states/amc-us.png",
    "natgeo": BASE_LOGO + "united-states/national-geographic-us.png",
    "tooncast": BASE_LOGO + "mexico/tooncast-mx.png",
    "antena3": BASE_LOGO + "spain/antena-3-es.png",
    "disney": BASE_LOGO + "united-states/disney-channel-us.png",
}

SPORTS_KEYWORDS = (
    "espn", "fox", "sport", "tudn", "tyc", "directv", "liga", "gol",
    "win", "dazn", "bein", "deport", "fut", "vtv", "cdf", "sky", "claro", "tigo"
)

req = urllib.request.Request(URL, headers={"User-Agent": "Mozilla/5.0"})
html = urllib.request.urlopen(req, timeout=15).read().decode("utf-8", errors="ignore")

matches = re.findall(
    r'<div class="channel-name">\s*(.*?)\s*</div>.*?href="https?://[^/]+/([a-zA-Z0-9_-]+)\.php"',
    html,
    re.S
)

channels = []
seen = set()

for name, embed_id in matches:
    embed_id = embed_id.strip()
    if not embed_id or embed_id in seen:
        continue
    seen.add(embed_id)

    clean_name = re.sub(r"\s+", " ", name).strip()
    key = (embed_id + " " + clean_name).lower()

    category = "Deportes" if any(k in key for k in SPORTS_KEYWORDS) else "Regionales y TV"

    logo = ""
    for pattern, logo_url in LOGO_MAP.items():
        if pattern in key:
            logo = logo_url
            break

    if not logo:
        encoded = urllib.parse.quote(clean_name)
        logo = f"https://ui-avatars.com/api/?name={encoded}&background=262626&color=ffffff&size=256&bold=true"

    channels.append({
        "id": embed_id,
        "name": clean_name,
        "category": category,
        "logo": logo,
        "servers": [
            {"label": "Opción 1", "embed_id": embed_id}
        ]
    })

config = {
    "script_url": "https://embed.ksdjugfssddeports.com/embed2.js",
    "base_origin": "https://embed.ksdjugfssddeports.com/",
    "blocked_domains": [
        "doubleclick.net",
        "googlesyndication.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adsterra.com",
        "exoclick.com",
        "juicyads.com",
        "tsyndicate.com",
        "histats.com",
        "onclickalgo.com"
    ],
    "channels": channels
}

with open("channels.json", "w", encoding="utf-8") as f:
    json.dump(config, f, ensure_ascii=False, indent=2)

print(f"Listo: {len(channels)} canales actualizados con logo en channels.json")
