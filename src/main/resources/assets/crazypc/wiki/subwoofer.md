# Subwoofer
Mehr Bass: Der Subwoofer spielt jeden Ton der [Lautsprecher](lautsprecher) im Umkreis von **8 Blöcken** eine Oktave tiefer mit.

@items crazypc:subwoofer crazypc:stage_subwoofer

Bei Musik vom Computer hebt er den Bass des Liedes an, das aus den Boxen kommt. Mehrere Subwoofer machen es nicht lauter, der am höchsten eingestellte zählt. Dafür braucht der Computer eine [Soundkarte](soundkarte) ab Stufe 2.

Der Bühnen-Subwoofer reicht je nach Größe **12 bis 33 Blöcke** weit und lässt sich zu einem großen zusammenbauen, siehe [Boxen](boxen).

## Bass einstellen
- **Rechtsklick** öffnet das Fenster: Name und Bass von 0 (aus) bis 3.
- Oder per Lua:
```lua
local sub = peripheral.find("subwoofer")
sub.setBass(3)
print(sub.getBass())
```
