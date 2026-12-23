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
