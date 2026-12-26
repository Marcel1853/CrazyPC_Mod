"""Prüft das Ingame-Wiki (deutsch in wiki/, englisch in wiki/en/): jede Seite im Index existiert, alle Links zeigen
auf echte Seiten oder ins Internet (https), alle @items-Einträge sind echte Items, beide Sprachen haben dieselben Seiten und Items.
Aufruf: python3 check_wiki.py <src/main/resources>"""
import os, re, sys

RES = sys.argv[1]
BASE = os.path.join(RES, "assets/crazypc/wiki")
ITEMS = {f[:-5] for f in os.listdir(os.path.join(RES, "assets/crazypc/items"))}
errors = []


def check(wiki, tag, umlaut_check):
    pages, icons, items_of = [], [], {}
    for line in open(os.path.join(wiki, "index.txt"), encoding="utf-8"):
        line = line.strip()
        if line and not line.startswith(("//", "## ")):
            parts = [x.strip() for x in line.split("|")]
            pages.append(parts[0])
            icons.append((parts[0], parts[2] if len(parts) > 2 else ""))
    for page, icon in icons:
        ns, _, name = icon.rpartition(":")
        if icon and ns == "crazypc" and name not in ITEMS:
            errors.append(f"{tag}{page}: unbekanntes Symbol '{icon}'")
    for p in pages:
        path = os.path.join(wiki, p + ".md")
        if not os.path.exists(path):
            errors.append(f"{tag}{p}: Datei fehlt")
            continue
        text = open(path, encoding="utf-8").read()
        if umlaut_check and re.search(r"\b(ae|oe|ue)\b|fuer|ueber|koennen|Groesse", text):
            errors.append(f"{tag}{p}: umschriebener Umlaut?")
        for target in re.findall(r"\]\(([^)]+)\)", text):
            if not target.startswith("https://") and target.strip() not in pages:
                errors.append(f"{tag}{p}: Link auf unbekannte Seite '{target}'")
        found = []
        for line in text.splitlines():
            if line.startswith("@items "):
                for item in line[7:].split():
                    found.append(item)
                    ns, _, name = item.rpartition(":")
                    if (ns or "crazypc") == "crazypc" and name not in ITEMS:
                        errors.append(f"{tag}{p}: unbekanntes Item '{item}'")
        items_of[p] = found
    orphans = sorted(f[:-3] for f in os.listdir(wiki) if f.endswith(".md") and f[:-3] not in pages)
    if orphans:
        errors.append(f"{tag}Seiten ohne Index-Eintrag: " + ", ".join(orphans))
    return pages, items_of


de_pages, de_items = check(BASE, "", True)
en_dir = os.path.join(BASE, "en")
if os.path.isdir(en_dir):
    en_pages, en_items = check(en_dir, "en/", False)
    if en_pages != de_pages:
        errors.append("en/index.txt: andere Seiten oder Reihenfolge als der deutsche Index")
    for p in de_pages:
        if p in en_items and en_items[p] != de_items.get(p):
            errors.append(f"en/{p}: andere @items als die deutsche Seite")
print("\n".join(errors) if errors else f"Wiki in Ordnung: {len(de_pages)} Seiten (deutsch und englisch)")
sys.exit(1 if errors else 0)
