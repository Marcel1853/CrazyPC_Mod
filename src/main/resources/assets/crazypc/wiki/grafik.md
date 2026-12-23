# gpu – Pixelgrafik
Mit einer [Grafikkarte](gpu) malst du einzelne Pixel. Die Grafik liegt unter dem Text – du kannst also beides mischen, etwa eine Zeichnung mit Beschriftung.

```lua
local w, h = gpu.getResolution()
gpu.clear()
gpu.fillRect(1, 1, w, 12, colors.blue)
gpu.drawLine(1, h, w, 1, colors.yellow)
gpu.drawCircle(w / 2, h / 2, 20, colors.red, true)
gpu.setPixel(5, 5, colors.white)
```
Die Koordinaten beginnen bei 1, genau wie beim Text.

## Zeichenfunktionen
| Funktion | Wirkung |
|---|---|
| `clear([farbe])` | alles löschen oder einfärben |
| `setPixel(x, y, farbe)`, `getPixel(x, y)` | einzelne Pixel |
| `fillRect(x, y, b, h, farbe)`, `drawRect(…)` | Rechteck gefüllt oder als Rahmen |
| `drawLine(x1, y1, x2, y2, farbe)` | Linie |
| `drawCircle(x, y, r, farbe[, gefüllt])` | Kreis |
| `drawImage(x, y, {"0f0", "fff"}[, faktor])` | kleines Bild: jede Ziffer (0–f) ist eine Grundfarbe, Leerzeichen bleibt durchsichtig |

## Auf einem Monitor malen
```lua
gpu.bind("right")      -- ab jetzt auf den Monitor rechts
gpu.clear(colors.black)
gpu.bind()             -- zurück zum eigenen Bildschirm
```

## Farben je Stufe
| Stufe | Farben |
|---|---|
| 1 | die 16 Grundfarben aus `colors` |
| 2 | dazu `gpu.setPaletteColor(farbe, r, g, b)` und `gpu.resetPalette()` |
| 3 | 256 Farben über `gpu.color(0–254)` |

> Tipp: Jedes Pixel kostet Rechenzeit, Strom und ein bisschen Wärme. Zeichne nur neu, was sich wirklich ändert – dann läuft auch eine Animation flüssig.
