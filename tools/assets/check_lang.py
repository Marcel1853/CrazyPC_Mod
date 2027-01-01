"""Prüft, ob alles auf Deutsch und Englisch da ist: jeder Text in tr("…") (Java und Lua) steht in texts/en.json, dort steht
nichts Überflüssiges, kein deutscher Text ist ohne tr, und beide lang-Dateien haben dieselben Schlüssel.
Aufruf: python3 tools/assets/check_lang.py (im Projektordner)"""
import glob, json, re, sys

RES = "src/main/resources/"
TABLE = json.load(open(RES + "assets/crazypc/texts/en.json", encoding="utf-8"))
# Hier wird erst beim Anzeigen übersetzt (oder die Texte sind schon zweisprachig)
LATER = ("blueprint/NodeLibrary", "blueprint/UiNodes", "blueprint/BlockNodes", "blueprint/StationNodes", "blueprint/CreateNodes", "blueprint/NodeDef", "config/")
errors, used = [], set()


def literals(s, lua):
    """Alle Zeichenketten außerhalb von Kommentaren: (Anfang, Inhalt)"""
    i, out = 0, []
    line, block, end = ("--", "--[[", "]]") if lua else ("//", "/*", "*/")
    while i < len(s):
        if s.startswith(block, i):
            i = s.index(end, i) + 2
        elif s.startswith(line, i):
            i = s.find("\n", i) if "\n" in s[i:] else len(s)
        elif not lua and s.startswith('"""', i):
            i = s.index('"""', i + 3) + 3
        elif s[i] in "\"'":
            j = i + 1
            while s[j] != s[i]:
                j += 2 if s[j] == "\\" else 1
            if s[i] == '"' or lua:
                out.append((i, s[i + 1:j].replace('\\"', '"').replace("\\n", "\n")))
            i = j + 1
        else:
            i += 1
    return out


files = glob.glob("src/main/java/**/*.java", recursive=True) + glob.glob(RES + "data/crazypc/lua/**/*.lua", recursive=True)
for f in sorted(files):
    lua, short = f.endswith(".lua"), f.split("crazypc/", 1)[1]
    s = open(f, encoding="utf-8").read()
    for pos, text in literals(s, lua):
        before = s[s.rfind("\n", 0, pos) + 1:pos]
        if text in TABLE:
            used.add(text)
        elif re.search(r"\btr\($", before) and not text.startswith("wiki.crazypc."):
            errors.append(f"{short}: keine Übersetzung für {text!r}")
        elif re.search("[äöüßÄÖÜ]", text) and "LOGGER" not in before and not short.startswith(LATER) and not short.endswith("help.lua"):
            errors.append(f"{short}: deutscher Text ohne tr: {text!r}")
for k in TABLE:
    if k not in used:
        errors.append(f"en.json: unbenutzt: {k!r}")

for name in ("de_de", "en_us"):
    globals()[name] = json.load(open(f"{RES}assets/crazypc/lang/{name}.json", encoding="utf-8"))
for k in sorted(set(de_de) ^ set(en_us)):
    errors.append("nur in einer lang-Datei: " + k)
for k in sorted(set(de_de) & set(en_us)):
    if re.search("[äöüßÄÖÜ]", en_us[k]):
        errors.append("en_us sieht deutsch aus: " + k + " = " + en_us[k])

print("\n".join(errors) if errors else f"Sprachen in Ordnung: {len(TABLE)} Texte, {len(de_de)} lang-Einträge")
sys.exit(1 if errors else 0)
