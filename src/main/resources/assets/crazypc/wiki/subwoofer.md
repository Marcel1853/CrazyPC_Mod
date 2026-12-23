# Subwoofer
Mehr Bass: Der Subwoofer spielt jeden Ton der [Lautsprecher](lautsprecher) im Umkreis von **8 Blöcken** eine Oktave tiefer mit.

@items crazypc:subwoofer

Bei Musik vom Computer spielt er die tiefen Töne des Liedes mit. Dafür braucht der Computer eine [Soundkarte](soundkarte) ab Stufe 2.

## Bass einstellen
- **Rechtsklick** dreht den Bassregler eine Stufe weiter: 0 (aus) → 1 → 2 → 3 → 0.
- Oder per Lua:
```lua
local sub = peripheral.find("subwoofer")
sub.setBass(3)
print(sub.getBass())
```
