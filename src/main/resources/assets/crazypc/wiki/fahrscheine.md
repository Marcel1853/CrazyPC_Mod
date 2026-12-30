# Fahrscheine
Ein Automat, der Fahrscheine verkauft, und Schranken, die nur mit dem richtigen aufgehen. Für Bahnhöfe, Freizeitparks, Kinos oder deinen VIP-Bereich.

@items crazypc:ticket_machine crazypc:ticket_gate

## Nur mit Computer
Einstellen lassen sich beide **nur mit einem Programm** auf einem Computer, der direkt daneben steht oder am [Netzwerkkabel](leitungen) hängt. Er muss dir gehören und eingeschaltet sein. Ist er aus, verkauft der Automat nichts, und hinein kommt niemand mehr. Hinaus geht es immer.

## Ticketautomat
Er ist zwei Blöcke hoch. Rechtsklick zeigt bis zu acht Sorten, ein Klick kauft. Bezahlt wird mit Items aus dem Inventar, Papier zum Nachfüllen braucht er nicht.

- **Einzelfahrt:** verschwindet beim Einlösen an der Schranke.
- **Tageskarte:** gilt ab dem Kauf einen Minecraft-Tag lang (20 Minuten), so oft du willst.

Hast du ihn gesetzt, siehst du im Fenster zusätzlich die letzten Verkäufe mit Käufer und Preis und nimmst die Einnahmen heraus. Andere sehen davon nichts. Solange Geld darin liegt, können sie ihn auch nicht abbauen.

## Ticketschranke
Sie füllt einen Block, man geht zwischen den Säulen hindurch. Vorn ist die Seite, von der aus du sie gesetzt hast. Rechtsklick mit dem Fahrschein öffnet sie für eine Person, danach geht sie wieder zu. Von hinten öffnet sie sich von selbst, niemand bleibt eingesperrt.

Es gelten nur Fahrscheine aus deinen eigenen Automaten. Klickst du die Schranke selbst mit leerer Hand an, siehst du, wie viele Leute durch genau diese Schranke hinein- und hinausgegangen sind.

## Bereiche
Jeder Fahrschein kann für einen oder mehrere Bereiche gelten, die Namen denkst du dir aus. Die Schranke lässt nur durch, wessen Fahrschein einen ihrer Bereiche nennt. Hat sie keine Bereiche, gilt jeder deiner Fahrscheine.

```lua
local automat = peripheral.find("ticket_machine")
-- Name, Bereiche, Item, Anzahl, Tageskarte?
automat.setTicket("Zone 1", "Zone 1", "minecraft:iron_ingot", 2)
automat.setTicket("Alle Zonen", "Zone 1, Zone 2", "minecraft:gold_ingot", 3, true)
automat.setTicket("VIP", "VIP", "minecraft:diamond", 1)

local schranke = peripheral.find("ticket_gate")
schranke.setAreas("Zone 1", "VIP")
```
Beide Geräte merken sich das. Das Programm muss also nur einmal laufen, der Computer aber an bleiben.

| Automat | Wirkung |
|---|---|
| `setTicket(name[, bereiche, item, anzahl, tageskarte])` | Sorte anlegen oder ändern; ohne Item kostenlos |
| `removeTicket(name)`, `getTickets()` | Sorte löschen, alle Sorten auslesen |
| `getSold()`, `getEarnings()` | Zahl der Verkäufe, Inhalt der Kasse |

| Schranke | Wirkung |
|---|---|
| `setAreas(…)`, `getAreas()` | gültige Bereiche, einzeln oder als Tabelle; ohne Angabe gelten alle |
| `setPrice(item[, anzahl])`, `getPrice()` | direkt an der Schranke bezahlen, mit dem Item in der Hand; `setPrice()` schaltet das ab |
| `open([sekunden])` | einmal öffnen, 1 bis 60 Sekunden |
| `setOpen(ja)`, `setLocked(ja)` | dauerhaft offen, für alle gesperrt |
| `isOpen()`, `isLocked()` | Zustand |
| `getCount()`, `resetCount()` | hinein- und hinausgegangen, Zähler auf 0 |
| `getEarnings()` | Inhalt der Kasse |

## Ereignisse
`ticket_sold` kommt bei jedem Verkauf mit Spieler, Name, Bereichen, Item, Anzahl und Gerät.

`ticket_gate` kommt bei jedem Versuch an der Schranke: durchgelassen?, Spieler, Name, Bereiche, Grund und Gerät. Der Grund ist `single`, `day`, `paid` oder `exit`, bei einer Ablehnung `area`, `expired` oder `foreign`.

```lua
while true do
  local _, ok, spieler, name, bereiche, grund = os.pullEvent("ticket_gate")
  print(spieler, ok and "darf durch" or "abgewiesen", grund)
end
```
Im Blueprint gibt es dafür die Bausteine **Fahrschein verkauft**, **Jemand an der Ticketschranke**, **Fahrschein anlegen**, **Bereiche der Schranke** und **Ticketschranke sperren**.

> Hinweis: Die Schranke hält auf wie ein Zaun. Baue links und rechts Wände oder weitere Schranken daneben, sonst geht man einfach außen herum.
