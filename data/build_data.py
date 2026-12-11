"""Build the Noor app's bundled data from the downloaded sources.

Run: data-src/venv/bin/python -I data-src/build_data.py <assets dir>
Sources (in data-src/): quran/quran-uthmani.txt (Tanzil, CC BY 3.0, verbatim),
hadith/{nawawi40,qudsi40}.json, geonames/{cities5000.txt,countryInfo.txt} (CC BY 4.0).
"""
import json
import os
import re
import sys

from babel import Locale

SRC = os.path.dirname(os.path.abspath(__file__))
OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)

# ---- Quran: copied verbatim, with Tanzil's notice kept (its terms forbid changes).
with open(os.path.join(SRC, "quran/quran-uthmani.txt"), encoding="utf-8") as f:
    quran = f.read()
with open(os.path.join(OUT, "quran-uthmani.txt"), "w", encoding="utf-8") as f:
    f.write(quran)

# ---- Hadith: split the narration from its source line, normalise the salawat to ﷺ.
HARAKAT = "[\u064B-\u0652\u0670\u0640]*"


def loose(word):
    """A regex for an Arabic phrase that ignores harakat and spacing."""
    out = []
    for ch in word:
        out.append(r"\s*" if ch == " " else re.escape(ch) + HARAKAT)
    return "".join(out)


SALAWAT = re.compile(loose("صلى الله عليه و سلم") + "|" + loose("صلى الله عليه وسلم"))
FOOTNOTE = re.compile(r"\(\d+\)")
SOURCE_START = re.compile("(" + loose("رواه") + "|" + loose("أخرجه") + ")")


def clean_hadith(raw):
    text = FOOTNOTE.sub("", raw)
    text = SALAWAT.sub("ﷺ", text)
    text = text.replace("\r", "")
    m = None
    for m in SOURCE_START.finditer(text):
        pass  # the last "رواه" starts the source line
    body, source = (text[: m.start()], text[m.start():]) if m else (text, "")
    # Nawawi often adds a second narration after the source; keep only the first.
    source = source.split("\n")[0]
    norm = lambda s: re.sub(r"\s+", " ", s).strip(" .\"'«»\n")
    return norm(body).replace('" ', "").replace(' "', " "), norm(source)


# The dataset drops the source line of some of the forty Nawawi; these are the standard attributions.
NAWAWI_SOURCES = {
    1: "البخاري ومسلم", 2: "مسلم", 3: "البخاري ومسلم", 4: "البخاري ومسلم", 5: "البخاري ومسلم",
    6: "البخاري ومسلم", 7: "مسلم", 8: "البخاري ومسلم", 9: "البخاري ومسلم", 10: "مسلم",
    11: "الترمذي والنسائي", 12: "الترمذي", 13: "البخاري ومسلم", 14: "البخاري ومسلم",
    15: "البخاري ومسلم", 16: "البخاري", 17: "مسلم", 18: "الترمذي", 19: "الترمذي", 20: "البخاري",
    21: "مسلم", 22: "مسلم", 23: "مسلم", 24: "مسلم", 25: "مسلم", 26: "البخاري ومسلم",
    27: "مسلم وأحمد", 28: "أبو داود والترمذي", 29: "الترمذي", 30: "الدارقطني", 31: "ابن ماجه",
    32: "ابن ماجه والدارقطني", 33: "البيهقي", 34: "مسلم", 35: "مسلم", 36: "مسلم",
    37: "البخاري ومسلم", 38: "البخاري", 39: "ابن ماجه والبيهقي", 40: "البخاري",
    41: "صاحب كتاب الحجة", 42: "الترمذي",
}
hadith = []
for book, title in (("qudsi40", "حديث قدسي"), ("nawawi40", "حديث نبوي")):
    with open(os.path.join(SRC, "hadith", book + ".json"), encoding="utf-8") as f:
        data = json.load(f)
    collection = "الأحاديث القدسية" if book == "qudsi40" else "الأربعون النووية"
    for h in data["hadiths"]:
        body, source = clean_hadith(h["arabic"])
        if not source and book == "nawawi40":
            source = "رواه " + NAWAWI_SOURCES.get(h["idInBook"], "")
        if len(body) < 40:
            continue
        hadith.append({"kind": title, "text": body, "source": source,
                       "ref": "%s (%d)" % (collection, h["idInBook"])})
with open(os.path.join(OUT, "hadith.json"), "w", encoding="utf-8") as f:
    json.dump(hadith, f, ensure_ascii=False, indent=0)

# ---- Countries and cities (GeoNames, CC BY 4.0).
ARAB = set("SA AE KW QA BH OM YE IQ JO SY LB PS EG SD LY TN DZ MA MR SO DJ KM".split())
ar_locale = Locale("ar")
countries = {}
with open(os.path.join(SRC, "geonames/countryInfo.txt"), encoding="utf-8") as f:
    for line in f:
        if line.startswith("#"):
            continue
        c = line.rstrip("\n").split("\t")
        countries[c[0]] = {"code": c[0], "ar": ar_locale.territories.get(c[0], c[4]), "en": c[4]}

arabic = re.compile("[؀-ۿ]")
cities = []
with open(os.path.join(SRC, "geonames/cities5000.txt"), encoding="utf-8") as f:
    for line in f:
        c = line.rstrip("\n").split("\t")
        cc, pop = c[8], int(c[14] or 0)
        if cc not in countries:
            continue
        if cc not in ARAB and pop < 100000:
            continue
        ar_names = [a for a in c[3].split(",") if arabic.search(a) and not re.search("[A-Za-z]", a)]
        name_ar = ar_names[0] if ar_names else c[2]
        cities.append((cc, name_ar, c[2], float(c[4]), float(c[5]), c[17], pop))

cities.sort(key=lambda r: (r[0], -r[6]))
used = sorted({r[0] for r in cities}, key=lambda cc: (cc not in ARAB, countries[cc]["ar"]))
with open(os.path.join(OUT, "countries.tsv"), "w", encoding="utf-8") as f:
    for cc in used:
        f.write("%s\t%s\t%s\n" % (cc, countries[cc]["ar"], countries[cc]["en"]))
with open(os.path.join(OUT, "cities.tsv"), "w", encoding="utf-8") as f:
    for r in cities:
        f.write("%s\t%s\t%s\t%.4f\t%.4f\t%s\n" % r[:6])

print("hadith", len(hadith), "countries", len(used), "cities", len(cities),
      "arab cities", sum(r[0] in ARAB for r in cities))
