# Automatisches Lager
Ein Computer sortiert deine Kisten, findet jedes Item wieder und legt es dir sogar ins Inventar.

@items crazypc:pipe_computer crazypc:player_locker crazypc:item_pipe

## Der Mini-PC in der Item-Pipe
1. Verbinde alle Kisten mit einer [Itemleitung](leitungen).
2. Leg in **einen** Leitungsblock davon auch ein Netzwerkkabel, das zum Computer führt. Nimm eine Farbe von **Weiß bis Grau**, zum Beispiel Limette – die anderen Farben haben denselben festen Platz wie die Itemleitung.
3. Klick dort mit dem Schraubenschlüssel auf einen Anschluss der Itemleitung und steck den **Mini-PC** in den Upgrade-Platz. Steht dort *Mini-PC bereit*, ist er verbunden.
4. Stell die Anschlüsse aller Kisten auf **Einfügen und Entnehmen**.

Ein Mini-PC reicht für die ganze Itemleitung. Der Computer sieht sie als Gerät `item_pipe`. Die Behälter heißen `chest_1`, `chest_2` …, gezählt vom Mini-PC aus: Der nächste ist Nummer 1.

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
- Pro halbe Sekunde verlassen bis zu **64 Items** einen Behälter. Ein Leitungs-Upgrade an seinem Anschluss macht daraus 256, 1024 oder 4096.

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
