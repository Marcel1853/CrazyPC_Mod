# Server-Rack
Ein Server-Rack ist ein Schrank mit vier Einschüben. Jeder Einschub ist ein eigener Computer – nur ohne Bildschirm und mit Platz für **vier RAM-Riegel**. Ideal für Programme, die rund um die Uhr laufen.

Die Einschübe sind vorne offen: Du siehst, was drinsteckt – CPU mit Lüfter, Kühlkörper oder Wasserkühler, die RAM-Riegel und die Grafikkarte. CPU, RAM und Grafikkarte leuchten in ihrer Stufenfarbe: **blau** für Stufe 1, **violett** für Stufe 2 und **orange** für Stufe 3.

@items crazypc:server_rack crazypc:server_blade

## Einrichten
1. Stell das Rack auf und versorge es mit Strom. Alle Einschübe teilen sich einen großen Speicher.
2. Klicke mit einem **Server-Einschub** auf das Rack. Er landet im Schacht, auf den du zielst.
3. Ziele mit **Schleichen + Rechtsklick** auf den Einschub und baue CPU, RAM, Speicher und Kühlung ein.
4. Ein **Rechtsklick** auf den Einschub öffnet CrazyOS – genau wie beim normalen Computer.

| Schacht | Lage |
|---|---|
| 1 | ganz oben |
| 2 und 3 | Mitte |
| 4 | ganz unten |

> Tipp: Im Teile-Fenster nimmst du den Einschub mit **Entnehmen** heraus. Teile, Computer-ID und Name bleiben im Einschub gespeichert.

## Was Server anders machen
- Kein Bildschirm und kein Redstone – Server reden über das [Netzwerk](netzwerk).
- Einschübe im selben Rack sind immer miteinander verbunden, auch ohne Leitung.
- Eine Netzwerkleitung am Rack verbindet alle vier Einschübe mit dem Netz.
- Wasserleitungen am Rack kühlen alle Einschübe mit [Wasserkühler](wasserkuehlung).

## Serverwand
Stellst du Racks neben-, über- oder hintereinander und lässt sie **in dieselbe Richtung** schauen, verschmelzen sie zu einer Serverwand – bis **10 × 10 × 10** Racks. Die Wand zählt als **ein Server**:

- **Strom** wird über die ganze Wand gleichmäßig verteilt – ein Anschluss reicht.
- Alle Einschübe der Wand sind miteinander verbunden, auch ohne Leitung.
- Eine **Netzwerkleitung** an irgendeinem Rack verbindet die ganze Wand mit dem Netz.
- Eine **Wasserleitung** an irgendeinem Rack kühlt alle Einschübe der Wand; im Kreislauf zählt die Wand nur einmal.

> Achtung: Vier volle Einschübe brauchen viel Strom und werden warm. Plane Kühlung gleich mit ein.
