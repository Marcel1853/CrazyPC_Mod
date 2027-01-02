"""Macht aus dem Wiki der Mod das GitHub-Wiki: Englisch und Deutsch, mit Seitenleiste und Bildern aus eigenen Texturen.

Aufruf im Projektordner: python3 tools/wiki/gen_github_wiki.py <geklontes Wiki> [<Projektordner der Fassung 1.21.1>]
Mit dem zweiten Ordner kommen auch Seiten hinein, die es nur in 1.21.1 gibt (Mod Create).
Das Wiki klonen: git clone git@github.com:Marcel1853/CrazyPC_Mod.wiki.git
Von Hand nichts im GitHub-Wiki ändern: Der nächste Lauf überschreibt alle Seiten. Quelle ist assets/crazypc/wiki.
"""
import glob
import json
import os
import re
import shutil
import sys

from PIL import Image

OUT = os.path.abspath(sys.argv[1])
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.abspath("src/main/resources")
A = os.path.join(RES, "assets/crazypc/")
# Inhaltsverzeichnis mit allen Seiten; was es in dieser Fassung nicht gibt, steht dort
EXTRA = os.path.join(os.path.abspath(sys.argv[2]), "src/main/resources/assets/crazypc/") if len(sys.argv) > 2 else A
RAW = "https://raw.githubusercontent.com/wiki/Marcel1853/CrazyPC_Mod/"
sys.path.insert(0, os.path.abspath("tools/assets"))
import preview_model as pm
pm.RES = RES

T = {
    "en": dict(dir="en/", lang="en_us", prefix="", home="Home", skip="## How to use the wiki", prev="Back", next="Next", other="Deutsch",
               note="CrazyPC adds real, programmable computers to Minecraft. This manual is the same one you find in the game (item **CrazyPC Manual** or app **Wiki** in CrazyOS).",
               ai="CrazyPC and this wiki were made with the help of AI: Claude Opus 5.6 by Anthropic, via Claude Code. The ideas, decisions and testing come from Marcel1853.",
               only="These pages are generated from the wiki inside the mod. Found a mistake? Please open an [issue](https://github.com/Marcel1853/CrazyPC_Mod/issues)."),
    "de": dict(dir="", lang="de_de", prefix="DE-", home="DE-Startseite", skip="## So benutzt du das Wiki", prev="Zurück", next="Weiter", other="English",
               note="CrazyPC bringt echte, programmierbare Computer in Minecraft. Dieses Handbuch ist dasselbe wie im Spiel (Item **CrazyPC-Handbuch** oder App **Wiki** in CrazyOS).",
               ai="CrazyPC und dieses Wiki sind mit Hilfe von KI entstanden: Claude Opus 5.6 von Anthropic, über Claude Code. Ideen, Entscheidungen und Tests stammen von Marcel1853.",
               only="Diese Seiten werden aus dem Wiki in der Mod erzeugt. Fehler gefunden? Gern als [Issue](https://github.com/Marcel1853/CrazyPC_Mod/issues) melden."),
}
ALERT = {"Tipp": "TIP", "Tip": "TIP", "Hinweis": "NOTE", "Note": "NOTE", "Achtung": "WARNING", "Warning": "WARNING"}


def index(t):
    cats, pages = [], {}
    for line in open(EXTRA + "wiki/" + t["dir"] + "index.txt", encoding="utf-8"):
        line = line.strip()
        if line.startswith("## "):
            cats.append((line[3:], []))
        elif line and not line.startswith("//"):
            page, title = [x.strip() for x in line.split("|")[:2]]
            pages[page] = title
            cats[-1][1].append(page)
    return cats, pages


def names(t, pages):
    """Dateiname je Seite; der Titel ohne Sonderzeichen, die in Adressen stören."""
    out = {p: t["prefix"] + re.sub(r"[^\w]+", "-", title).strip("-") for p, title in pages.items()}
    out["start"] = t["home"]
    assert len({n.lower() for n in out.values()}) == len(out), "doppelte Seitennamen"
    return out


# ---------------------------------------------------------------- Bilder

def grey(ref, load=pm.texture):
    """Mojang-Texturen kommen nicht ins Wiki: dafür steht schlichtes Grau."""
    if not ref.startswith("crazypc:"):
        pm.TEX.setdefault(ref, Image.new("RGBA", (16, 16), (126, 126, 126, 255)))
    return load(ref)


pm.texture = grey


def model(ref):
    """Modell mit allen Eltern; None, wenn die Form nur in Minecraft selbst steht."""
    ns, path = ref.split(":") if ":" in ref else ("minecraft", ref)
    if ns != "crazypc":
        cube = {"cube_all": {k: "#all" for k in pm.NORMAL}, "cube_column": {k: "#end" if k in ("up", "down") else "#side" for k in pm.NORMAL}}
        faces = cube.get(path.split("/")[-1])
        return faces and {"textures": {}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {k: {"texture": v} for k, v in faces.items()}}]}
    m = json.load(open(A + "models/" + path + ".json", encoding="utf-8"))
    if "elements" in m or "layer0" in m.get("textures", {}):
        return m
    parent = model(m["parent"])
    return parent and dict(parent, textures={**parent.get("textures", {}), **m.get("textures", {})})


def icon(name):
    entry = json.load(open(A + f"items/{name}.json", encoding="utf-8"))["model"]
    m = model(entry.get("fallback", entry)["model"])   # mehrere Formen (Züge): die Grundform zeigen
    if m is None:
        return False
    if "elements" not in m:
        img = pm.texture(m["textures"]["layer0"])
        img = img.crop((0, 0, img.width, img.width))
        img = img.resize((96, 96), 0)
    else:
        pm.SCALE = 9
        img = pm.render(m, (0.8, 0.75, -1), 420, (0, 0, 0, 0))
        img = img.crop(img.getbbox())
        side = max(img.size)
        square = Image.new("RGBA", (side, side), (0, 0, 0, 0))
        square.paste(img, ((side - img.width) // 2, (side - img.height) // 2))
        img = square.resize((96, 96), Image.LANCZOS)
    os.makedirs(OUT + "/images", exist_ok=True)
    img.save(OUT + f"/images/{name}.png", optimize=True)
    return True


ICONS = {}
# Items aus Minecraft selbst, ohne Bild
VANILLA = {"minecraft:elytra": "Elytra"}


def items(line, lang):
    """@items-Zeile als Reihe von Bildern mit Namen."""
    cells = []
    for i in line.split()[1:]:
        ns, name = i.split(":")
        if ns == "crazypc" and name not in ICONS:
            ICONS[name] = icon(name)
        title = lang.get(f"item.{ns}.{name}") or lang.get(f"block.{ns}.{name}") or VANILLA.get(i)
        assert title, "kein Name für " + i
        img = f'<img src="{RAW}images/{name}.png" width="48" alt=""><br>' if ICONS.get(name) else ""
        cells.append(f'<td align="center" valign="bottom">{img}<sub>{title}</sub></td>')
    rows = ["<tr>" + "".join(cells[i:i + 7]) + "</tr>" for i in range(0, len(cells), 7)]
    return "<table>" + "".join(rows) + "</table>"


# Fotos aus dem Spiel (tools/wiki/fotos): Seite -> [(Überschrift Nummer, Datei, englisch, deutsch)], stehen unter der Überschrift
PHOTOS = {
    "umgebungsstrom": [(1, "waermegenerator.jpg", "Heat Generator in the Nether, surrounded by lava", "Wärmegenerator im Nether, umgeben von Lava"),
                       (2, "leere_generator.jpg", "Void Generator over the edge of the End island", "Leere-Generator über der Kante der End-Insel")],
    "speicher": [(0, "startbildschirm.jpg", "The boot screen of CrazyOS", "Der Startbildschirm von CrazyOS")],
    "schmelzofen": [(1, "schmelzofen{}.png", "The three tiers of the smelter", "Die drei Stufen des Schmelzofens")],   # {} = Sprache
}


def photos(text, page, german):
    """Setzt die Fotos unter die n-te Zwischenüberschrift (0 = ans Ende der Seite)."""
    for number, file, en, de in PHOTOS.get(page, []):
        os.makedirs(OUT + "/images", exist_ok=True)
        file = file.format("_de" if german else "")
        src = os.path.join(HERE, "fotos", file)
        shutil.copy(src if os.path.exists(src) else os.path.join(HERE, "../../docs/bilder", file), OUT + "/images/" + file)
        img = f'<img src="{RAW}images/{file}" width="640" alt="{de if german else en}">'
        if number == 0:
            text += "\n\n" + img + "\n"
            continue
        at = [m.end() for m in re.finditer(r"^## .*$", text, re.M)][number - 1]
        text = text[:at] + "\n" + img + "\n" + text[at:]
    return text


# ---------------------------------------------------------------- Seiten

def convert(text, t, name, lang):
    out, code = [], False
    for line in text.splitlines():
        if line.strip().startswith("```"):
            code = not code
        elif not code:
            if line.startswith("@items "):
                line = "\n" + items(line, lang) + "\n"
            elif line.startswith("@plan "):
                continue   # Knöpfe für das Hologramm gibt es nur im Spiel
            else:
                m = re.match(r"> (\w+): (.*)", line)
                if m and m[1] in ALERT:
                    if out and out[-1].startswith(">"):
                        out.append("")
                    line = f"> [!{ALERT[m[1]]}]\n> {m[2]}"
                line = re.sub(r"\]\(([a-z_]+)\)", lambda k: f"]({name[k[1]]})", line)
        out.append(line)
    return "\n".join(out)


def build(key, t, all_names):
    cats, pages = index(t)
    name, lang = all_names[key], json.load(open(A + f"lang/{t['lang']}.json", encoding="utf-8"))
    partner = all_names["de" if key == "en" else "en"]
    order = list(pages)
    for i, p in enumerate(order):
        here = os.path.exists(A + "wiki/" + t["dir"] + p + ".md")
        text = open((A if here else EXTRA) + "wiki/" + t["dir"] + p + ".md", encoding="utf-8").read()
        if not here:
            text = ("> Hinweis: Diese Seite gilt nur für Minecraft 1.21.1.\n\n" if key == "de" else "> Note: This page only applies to Minecraft 1.21.1.\n\n") + text
        if p == "start":                                    # Bedienung des Ingame-Wikis passt hier nicht
            assert t["skip"] in text
            text = re.sub(re.escape(t["skip"]) + r"\n.*?(?=\n## )", "", text, flags=re.S)
        text = photos(text, p, key == "de")
        body = f"[{t['other']}]({partner[p]})\n\n" + convert(text, t, name, lang).strip() + "\n\n"
        if p == "start":
            body += f"---\n{t['note']}\n\n{t['only']}\n\n*{t['ai']}*\n"
        else:
            nav = [f"← [{pages[order[i - 1]]}]({name[order[i - 1]]})"]
            if i + 1 < len(order):
                nav.append(f"[{pages[order[i + 1]]}]({name[order[i + 1]]}) →")
            body += "---\n" + " · ".join(nav) + "\n"
        with open(os.path.join(OUT, name[p] + ".md"), "w", encoding="utf-8") as f:
            f.write(body)
    side = [f"**[CrazyPC]({name['start']})** · [{t['other']}]({partner['start']})\n"]
    for cat, ps in cats:
        side.append(f"<details open><summary><b>{cat}</b></summary>\n")
        side += [f"- [{pages[p]}]({name[p]})" for p in ps]
        side.append("\n</details>\n")
    return "\n".join(side), len(order)


for f in glob.glob(OUT + "/**/*.md", recursive=True) + glob.glob(OUT + "/images/*.png") + glob.glob(OUT + "/images/*.jpg"):
    os.remove(f)
NAMES = {k: names(t, index(t)[1]) for k, t in T.items()}
for key, t in T.items():
    folder = OUT if key == "en" else OUT + "/de"
    side, n = build(key, t, NAMES)
    os.makedirs(folder, exist_ok=True)
    if key == "de":                                         # eigener Ordner = eigene Seitenleiste
        for p in NAMES["de"].values():
            os.replace(f"{OUT}/{p}.md", f"{folder}/{p}.md")
    with open(folder + "/_Sidebar.md", "w", encoding="utf-8") as f:
        f.write(side)
print(f"GitHub-Wiki: 2 × {n} Seiten, {sum(ICONS.values())} Bilder, ohne Bild: {[k for k, v in ICONS.items() if not v]}")
