# Boxen
Für jeden Raum die passende Box, von der kleinen Regalbox bis zur Bühnenwand. Alle spielen Töne und Musik wie der [Lautsprecher](lautsprecher).

@items crazypc:shelf_speaker crazypc:studio_monitor crazypc:panel_speaker crazypc:soundbar crazypc:guitar_amp crazypc:horn_speaker crazypc:tower_speaker crazypc:line_array crazypc:stage_speaker crazypc:stage_subwoofer

| Box | Zu hören bis | Besonderheit |
|---|---|---|
| Regalbox | 24 Blöcke | klein, fürs Zimmer |
| Einbaulautsprecher | 24 Blöcke | flach an Wand, Decke oder Boden |
| Soundbar | 24–40 Blöcke | bis 3 nebeneinander |
| Studiomonitor | 32 Blöcke | klare Höhen |
| Gitarrenverstärker | 40 Blöcke | warmer Klang |
| Lautsprecher | 48 Blöcke | der Alleskönner |
| Standbox | 40–70 Blöcke | bis 4 übereinander |
| Line-Array | 48–96 Blöcke | bis 6 untereinander, hängt an der Decke |
| Hornlautsprecher | 72 Blöcke | blechern, kaum Bass, gut für Durchsagen |
| Bühnenbox | 48–96 Blöcke | bis 4 breit und 4 hoch |
| Bühnen-Subwoofer | – | [Subwoofer](subwoofer) für die Bühne, bis 4 breit und 2 hoch |

## Große Boxen bauen
Setz gleiche Boxen mit derselben Blickrichtung aneinander, sie verbinden sich von selbst zu einem Rechteck. Der ganze Verbund zählt für die [Soundkarte](soundkarte) als **eine** Box und braucht nur ein Kabel. Je größer er ist, desto weiter hört man ihn.

Mit einem Block in der Hand baust du an, statt das Fenster zu öffnen.

## Jede Box einzeln einstellen
**Rechtsklick** öffnet das Fenster der Box: Name, Lautstärke, Bass und Höhen. Mit gedrückter Umschalttaste gehen die Schritte zehnmal so weit. Die Regler am Computer gelten weiter für alle, die der Box kommen dazu.

Im Fenster steht auch der Name im Netzwerk. Damit steuerst du sie per Programm:
```lua
local box = peripheral.wrap("speaker_3")
box.setVolume(60)   -- 0 bis 100
box.setBass(80)     -- 50 = neutral
box.setTreble(50)
```
Oder du gibst ihr einen eigenen Namen und suchst danach:
```lua
for _, name in ipairs(peripheral.getNames()) do
  if peripheral.getType(name) == "speaker" then
    local box = peripheral.wrap(name)
    if box.getLabel() == "Bühne" then box.setVolume(100) end
  end
end
```

## Bewegung zur Musik
Spielt ein Computer Musik, schwingen die Membranen mit, jede so, wie sie klingt:
- **Subwoofer** und die unteren Membranen der Standbox folgen nur dem Bass.
- **Normale Boxen** folgen Bass und Stimmen, Hornlautsprecher, Soundbar und Gitarrenverstärker fast nur den Stimmen und Instrumenten.
- **Hochtöner** zittern bei Becken und Zischlauten. Das siehst du nur aus der Nähe.

Wie weit weg du es siehst, stellst du unter [Ton einstellen](ton) ein, normal sind 64 Blöcke. Der Server rechnet die Takte nur einmal je Lied aus, danach kostet es ihn nichts mehr.

## Mehrere Boxen
Jeder Spieler hört ein Lied nur von der Box, die bei ihm am lautesten ist, sonst klänge es doppelt. Stehen mehrere Boxen höchstens 12 Blöcke auseinander, spielen sie dafür lauter: zwei um 2 dB, vier um 4 dB, ab acht um 6 dB.

> Tipp: Stell die Bühnenbox auf einen Bühnen-Subwoofer gleicher Breite, das sieht aus wie aus einem Guss.
