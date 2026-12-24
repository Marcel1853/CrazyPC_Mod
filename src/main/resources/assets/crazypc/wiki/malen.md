# Malen und Bilder
In der CrazyOS-App **Malen** zeichnest du Bilder aus Punkten, zum Drucken oder für deine Programme.

## Zeichnen
Links sind die Werkzeuge: Stift, Linie, Rechteck, Kreis, Füllen und Pipette (nimmt eine Farbe aus dem Bild). Rechtsklick radiert, **Strg+Z** macht den letzten Strich rückgängig. Der Druckknopf schickt das Bild an deinen [Drucker](drucker).

Bilder liegen als `.img` auf der Festplatte. In der App **Dateien** öffnet ein Doppelklick sie wieder.

## Im eigenen Programm
```lua
local bild = image.load("bild.img")
local breite, hoehe = image.size(bild)
gpu.drawImage(1, 1, bild, 2)
```

| Funktion | Wirkung |
|---|---|
| `image.load(datei)` | Bild laden; `nil` und der Grund, wenn es fehlt |
| `image.save(datei, bild)` | Bild speichern |
| `image.size(bild)` | Breite und Höhe |

Ein Bild ist eine Tabelle mit Zeilen wie `"00ffe"`. Jede Ziffer (0–f) ist eine der 16 Grundfarben, alles andere ist durchsichtig.

## Alle Schriftzeichen
Im Terminal, auf Monitoren und beim Drucken gehen auch Kyrillisch, Griechisch, Chinesisch und Emojis. Breite Zeichen belegen **zwei Felder**. In Lua zählt `#text` sie falsch, nimm dafür `unicode`:

| Funktion | Wirkung |
|---|---|
| `unicode.width(text)` | Breite in Feldern |
| `unicode.len(text)` | Zahl der Zeichen |
| `unicode.sub(text, von, bis)` | Ausschnitt nach Zeichen |
| `unicode.fit(text, felder)` | kürzt, bis es passt |
| `unicode.char(nummer)`, `unicode.code(text)` | Zeichen aus einer Nummer und zurück |
