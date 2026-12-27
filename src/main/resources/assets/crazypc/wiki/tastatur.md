# Tastatur
Tippen, ohne dass ein Fenster die Sicht versperrt: Mit der Tastatur schreibst du direkt in der Welt und siehst das Ergebnis live auf dem [Monitor](monitor). Ideal auch für Spiele mit WASD und Maus.

@items crazypc:keyboard crazypc:wireless_keyboard

## Aufstellen
Die Tastatur findet ihren Computer auf drei Wegen:
- Sie steht direkt daneben oder höchstens zwei Blöcke entfernt.
- Sie steht neben einem angeschlossenen Monitor.
- Sie hängt am selben [Netzwerkkabel](leitungen) wie der Computer. So darf sie beliebig weit weg stehen. Hängen mehrere Computer am Kabel, nimmt sie den nächsten.

## Funktastatur
Die Funktastatur hältst du in der Hand, zum Beispiel auf dem Sofa.
1. **Binden:** Schleichen + Rechtsklick auf den Computer oder seinen Monitor.
2. **Tippen:** Rechtsklick in die Luft.

Sie reicht **32 Blöcke** weit und braucht weder Akku noch Funkmodul. Gehst du zu weit weg, endet der Tippmodus. Wer den Computer wegen eines [Sicherheitsblocks](sicherheit) nicht bedienen darf, kann sie auch nicht binden.

## Der Tippmodus
1. **Rechtsklick** auf die Tastatur startet den Tippmodus. Ist der Computer aus, wird er eingeschaltet.
2. Alles, was du jetzt tippst, landet im Computer. Unten zeigt eine schmale Leiste, mit wem du gerade verbunden bist.
3. **Esc** beendet den Tippmodus wieder.

Willst du dich kurz anders hinstellen? **Alt** (links) gibt deine Figur frei: Du kannst laufen und dich umsehen. Drück noch einmal **Alt**, und du tippst weiter. Das Programm läuft in der Zeit weiter. Bleib dabei höchstens 16 Blöcke von der aufgestellten Tastatur weg.

> Tipp: Hängt kein Monitor dran? Ein Klick auf „Vorschau“ in der Leiste blendet oben rechts ein kleines Bild des Bildschirms ein. Auch dort funktioniert die Maus.

## Maus
Im Tippmodus bedient der Mauszeiger jeden **erweiterten Monitor**, den dieser Computer benutzt: klicken, ziehen und scrollen, bis 48 Blöcke weit. Dreh dich vorher so, dass du den Bildschirm siehst.

## Eigene Spiele
Dein Programm bekommt jede Taste einzeln, auch das Loslassen. So merkst du dir, was gerade gedrückt ist:
```lua
local mon = peripheral.find("monitor")
gpu.bind(peripheral.getName(mon))
gpu.clear(colors.black)      -- erst nach dem ersten Zeichnen gibt es Pixelwerte
local x, y, taste = 20, 20, {}
local uhr = os.startTimer(0.05)
while true do
  local e, a, b, c, px, py = os.pullEvent()
  if e == "key" then taste[a] = true
  elseif e == "key_up" then taste[a] = nil
  elseif e == "monitor_move" then x, y = px, py      -- die Figur folgt der Maus
  elseif e == "timer" and a == uhr then
    if taste[keys.a] then x = x - 2 end
    if taste[keys.d] then x = x + 2 end
    if taste[keys.w] then y = y - 2 end
    if taste[keys.s] then y = y + 2 end
    gpu.clear(colors.black)
    gpu.fillRect(x, y, 6, 6, colors.lime)
    uhr = os.startTimer(0.05)
  end
end
```
Zwei Spieler am selben Computer? Das geht mit zwei Tastaturen, zum Beispiel W/S für den einen und Pfeiltasten für den anderen. Die Mausereignisse stehen unter [Ereignisse](ereignisse).

## Nützliche Tasten
| Taste | Wirkung |
|---|---|
| Strg+T | laufendes Programm abbrechen |
| Strg+V | Text aus der Zwischenablage einfügen |
| Alt (links) | kurz frei bewegen, nochmal: weiter tippen |
| Esc | Tippmodus beenden |

Lieber das ganze CrazyOS? **Schleichen + Rechtsklick** auf die Tastatur öffnet das normale Fenster.
