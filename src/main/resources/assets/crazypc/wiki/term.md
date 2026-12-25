# term – Bildschirm
Mit `term` schreibst und malst du auf den Bildschirm – oder auf einen [Monitor](monitor), wenn du die Ausgabe umleitest.

## Ein farbiges Hallo
```lua
term.clear()
term.setCursorPos(1, 1)
term.setTextColor(colors.lime)
print("Grün!")
term.setTextColor(colors.white)
```

## Die wichtigsten Funktionen
| Funktion | Wirkung |
|---|---|
| `write(text)` | Text an der Cursorposition |
| `clear()`, `clearLine()` | Bildschirm bzw. Zeile leeren |
| `setCursorPos(x, y)`, `getCursorPos()` | Cursor setzen und abfragen |
| `getSize()` | Breite und Höhe in Zeichen |
| `setTextColor(f)`, `setBackgroundColor(f)` | Farben |
| `scroll(n)` | Inhalt verschieben |
| `isColor()` | sind Farben möglich? |
| `redirect(ziel)` | Ausgabe z. B. auf einen Monitor umleiten |

> Hinweis: Echte Farben gibt es nur mit [Grafikkarte](gpu). Ohne erscheinen sie als Graustufen – dein Programm läuft trotzdem.

## Fenster und Bilder
```lua
local w = window.create(term.current(), 5, 3, 20, 6)
w.setBackgroundColor(colors.blue)
w.clear()
w.write("Mein Fenster")
paintutils.drawBox(2, 2, 26, 9, colors.lime)
```
Ein Fenster merkt sich seinen Inhalt. Mit `setVisible(false)` und `setVisible(true)` versteckst und zeigst du es, und mit `term.redirect(w)` schreibt auch `print` hinein.
