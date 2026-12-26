"""Schreibt die Wiki-Seite „Lua-Funktionen“ (deutsch und englisch) aus dem Nachschlagewerk des Editors (editor/lua.txt).
Aufruf: python3 gen_lua_wiki.py <src/main/resources>"""
import sys

A = sys.argv[1] + "/assets/crazypc/"
TEXT = {
    "": dict(title="Lua-Funktionen", intro="Alles, was in jedem Programm sofort da ist. Dieselbe Liste schlägt dir der Editor beim Tippen vor. Wie die Sprache selbst funktioniert, steht unter [Die Sprache Lua](sprache).",
             head="| Funktion | Was sie macht |", names=dict([("global", "Grundfunktionen"), ("string", "string – Texte"), ("table", "table – Listen"), ("math", "math – Rechnen"),
             ("coroutine", "coroutine – Koroutinen"), ("unicode", "unicode – Schriftzeichen"), ("bit32", "bit32 – Bits")]),
             hint={"string": "Geht auch direkt am Text: `name:upper()` ist dasselbe wie `string.upper(name)`. Suchmuster sind unter [Die Sprache Lua](sprache) erklärt.",
                   "unicode": "Gehört nicht zum normalen Lua, sondern zu CrazyOS. Nützlich für Emojis und breite Zeichen, siehe [Malen, Bilder und Schriftzeichen](malen)."},
             end="""## Was CrazyOS noch mitbringt
Für den Computer selbst gibt es eigene Bibliotheken: [term](term) für den Bildschirm, [fs](fs) für Dateien, `os` für [Ereignisse](ereignisse) und Zeit, [redstone](redstone), [peripheral](peripherie) für Geräte, [gpu](grafik) für Pixelgrafik und [ui](ui) für Knöpfe.

Alle normalen Lua-Funktionen erklärt ausführlich das offizielle [Lua-Handbuch (englisch)](https://www.lua.org/manual/5.2/).
"""),
    "en/": dict(title="Lua Functions", intro="Everything that is available in every program right away. The editor suggests the same list while you type. How the language itself works is explained in [The Lua Language](sprache).",
                head="| Function | What it does |", names=dict([("global", "Basic functions"), ("string", "string – texts"), ("table", "table – lists"), ("math", "math – calculating"),
                ("coroutine", "coroutine – coroutines"), ("unicode", "unicode – characters"), ("bit32", "bit32 – bits")]),
                hint={"string": "Also works directly on the text: `name:upper()` is the same as `string.upper(name)`. Search patterns are explained in [The Lua Language](sprache).",
                      "unicode": "Not part of regular Lua but of CrazyOS. Useful for emojis and wide characters, see [Painting, Images and Characters](malen)."},
                end="""## What CrazyOS adds
The computer itself has its own libraries: [term](term) for the screen, [fs](fs) for files, `os` for [events](ereignisse) and time, [redstone](redstone), [peripheral](peripherie) for devices, [gpu](grafik) for pixel graphics and [ui](ui) for buttons.

The official [Lua manual](https://www.lua.org/manual/5.2/) explains all regular Lua functions in detail.
"""),
}
tables, cur = {}, None
for line in open(A + "editor/lua.txt", encoding="utf-8"):
    line = line.rstrip("\n")
    if line.startswith("["):
        cur = tables.setdefault(line[1:line.index("]")], [])
    elif line and not line.startswith("#"):
        cur.append(line.split("|"))
for d, t in TEXT.items():
    out = [f"# {t['title']}", t["intro"], ""]
    for table, name in t["names"].items():
        out += [f"## {name}"] + ([t["hint"][table], ""] if table in t["hint"] else []) + [t["head"], "|---|---|"]
        for de, en, help_de, help_en in tables[table]:
            f = (en or de) if d else de
            out.append(f"| `{'' if table == 'global' else table + '.'}{f}` | {help_en if d else help_de} |")
        out.append("")
    open(A + "wiki/" + d + "funktionen.md", "w", encoding="utf-8").write("\n".join(out) + "\n" + t["end"])
print("Seite „Lua-Funktionen“ geschrieben")
