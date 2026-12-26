# Automatisches Lager
Ein Computer sortiert deine Kisten, findet jedes Item wieder und legt es dir sogar ins Inventar.

@items crazypc:pipe_computer crazypc:player_locker crazypc:item_pipe

## Mini-PCs in der Item-Pipe
1. Verbinde alle Kisten mit einer [Itemleitung](leitungen).
2. Leg an **jeder** Kiste durch denselben Leitungsblock auch ein Netzwerkkabel, das zum Computer führt. Nimm eine Farbe von **Weiß bis Grau**, zum Beispiel Limette – die anderen Farben haben denselben festen Platz wie die Itemleitung.
3. Klick mit dem Schraubenschlüssel auf den Anschluss an der Kiste und steck einen **Mini-PC** in den grünen Platz. Steht dort *Mini-PC bereit*, meldet er den Inhalt der Kiste an den Computer. Das Netzwerkkabel bekommt dort einen eigenen Arm zur Kiste, so siehst du, welche angeschlossen ist.
4. Stell die Anschlüsse aller Kisten auf **Einfügen und Entnehmen**.

**Jede Kiste braucht ihren eigenen Mini-PC**, auch die für Einwurf und Ausgabe. Eine Kiste ohne Mini-PC oder ohne Netzwerkkabel kennt der Computer nicht. Alle Mini-PCs einer Itemleitung sieht er zusammen als ein Gerät `item_pipe`. Die Behälter heißen `chest_1`, `chest_2` … Eigene Namen gibst du mit `setName`.

| Funktion | Wirkung |
|---|---|
| `getPlaces()` | alle Behälter: `{name, block, size, insert, extract}` |
| `setName("chest_1", "Erze")` | gibt einem Behälter einen eigenen Namen |
| `list(behälter)` | Inhalt eines Behälters |
| `getItems()` | alles zusammen, z. B. `{["minecraft:stone"] = 128}` |
| `count(item[, behälter])` | zählt ein Item |
| `find(item)` | in welchen Behältern liegt es? |
| `move(von, nach[, item][, anzahl])` | verschickt Items und sagt, wie viele |
| `setAuto(false)` | die Pipe arbeitet nur noch auf Befehl |

- `"*"` als Quelle heißt: irgendwoher. `"*"` als Ziel heißt: zuerst dorthin, wo das Item schon liegt, sonst wo Platz ist.
- Als Item gehen auch Gruppen wie `"#c:ores"`.
- Filter, Redstone und Einfügen/Entnehmen der Anschlüsse gelten weiter.
- Pro halbe Sekunde verlassen bis zu **64 Items** einen Behälter. Ein Leitungs-Upgrade neben dem Mini-PC macht daraus 256, 1024 oder 4096.

Durchs Netzwerkkabel selbst wandern keine Items, es überträgt nur Daten und Befehle. `pushItems` und `pullItems` gehen deshalb nur zwischen Kisten, die direkt am Computer stehen. Für Flüssigkeiten (`pushFluid`, `pullFluid`) gilt dasselbe, dafür gibt es die Wasserleitung.

## Das Spieler-Lager
Es hat 27 Plätze und tauscht Items mit deinem Inventar. Öffne es und schalte **Mein Inventar freigeben** ein. Das kann nur, wer es aufgestellt hat, und du musst in der Nähe sein.

| Funktion | Wirkung |
|---|---|
| `give(item[, anzahl])` | vom Lager in dein Inventar |
| `take(item[, anzahl])` | von deinem Inventar ins Lager |
| `listPlayer()` | was du dabeihast |
| `isAvailable()`, `getOwner()` | freigegeben und in der Nähe? Wem gehört es? |

`take` lässt deine Schnellleiste in Ruhe, solange du ein Item beim Namen nennst. Rüstung und Zweithand fasst es nie an. Leitungen kommen nur an die 27 Plätze, nie an dein Inventar.

## Beispiel: Lager auf Zuruf
Häng das Spieler-Lager mit an die Itemleitung und stell ein [Chat-Gerät](chatgeraet) dazu. Schreib `!cobblestone` in den Chat, und du bekommst einen Stapel. Mit `!weg` räumt der Computer alles aus dem Spieler-Lager in die Kisten.

```lua
local pipe = peripheral.find("item_pipe")
local fach = peripheral.find("player_locker")
local chat = peripheral.find("chat_station")
chat.setSecretPrefix("!")
pipe.setAuto(false)
-- das Spieler-Lager heißt an der Pipe "player_locker_1"
while true do
  local _, wer, text, geheim = os.pullEvent("chat")
  if geheim and text == "weg" then
    print(pipe.move("player_locker_1", "*") .. " Items eingeräumt")
  elseif geheim then
    local item = "minecraft:" .. text
    pipe.move("*", "player_locker_1", item, 64)
    if fach.isAvailable() then
      chat.tell(wer, fach.give(item, 64) .. "x " .. text)
    end
  end
end
```
