# Telefon
Ruf andere Spieler an, egal wie weit sie weg sind. Mit dem Mod Simple Voice Chat redet ihr miteinander, ohne ihn schreibt ihr.

@items crazypc:phone

## Aufstellen
Verbinde das Telefon mit einem Computer, direkt daneben oder mit einem [Netzwerkkabel](leitungen). Der Computer muss laufen. Hängen beide Telefone am selben Netz, reicht ein Computer. Sonst braucht jede Seite einen Computer mit [Funk](funk), und die Funkgeräte müssen sich erreichen.

## Telefonieren
- **Anrufen:** Rechtsklick, Nummer eintippen, Enter. Deine eigene Nummer steht oben rechts.
- **Abnehmen:** Klingelt es, Rechtsklick und **Annehmen**.
- **Reden:** Steht dort „Sprache verbunden“, hört ihr euch über Simple Voice Chat. Schreiben geht immer. Der Serverbetreiber kann das Reden [begrenzen](radio), es muss für beide erlaubt sein.
- **Auflegen:** mit dem Knopf, oder du gehst mehr als 8 Blöcke weg.

Zwei Balken zeigen, wer gerade spricht: links du, rechts der andere. Schlägt deiner nicht aus, kommt dein Mikrofon nicht beim Server an.

Das Fenster darfst du beim Reden schließen. In der Liste stehen die letzten Anrufe, ein roter Punkt heißt verpasst. Als Besitzer schaltest du unten **Nicht stören** ein.

> Hinweis: Wer in deiner Nähe steht, hört über Simple Voice Chat auch, was du sagst – wie im echten Leben.

## Anrufbeantworter
```lua
local tel = peripheral.find("phone")
while true do
  local _, nummer, name = os.pullEvent("phone_ring")
  sleep(5)
  if tel.answer() then
    tel.say("Ich bin nicht da. Schreib mir etwas!")
    local ereignis, text = os.pullEvent()
    if ereignis == "phone_message" then print(name .. ": " .. text) end
    tel.hangUp()
  end
end
```

| Funktion | Wirkung |
|---|---|
| `dial(nummer)` | anrufen; `false` und der Grund, wenn es nicht geht |
| `answer()`, `hangUp()` | abnehmen, auflegen |
| `say(text[, name])` | ins Gespräch schreiben |
| `getState()`, `getCaller()`, `getNumber()` | Zustand, wer dran ist, eigene Nummer |

`phone_message` und `phone_end` kommen nur, wenn dein Programm den Hörer hat. Gespräche zwischen Spielern kann kein Programm mitlesen.
