# Ideen von Marcel

Gesammelt am 24.12.2026. Hier steht, was noch kommt; Fertiges wandert nach `ERLEDIGT.md`.

## Drucker und Fax

- [ ] **Drucker:** gemalte Bilder und Texte ausdrucken. Den Ausdruck in einen Rahmen hängen oder direkt an die Wand kleben
- [ ] **Fax:** Ausdrucke über Netzwerk oder Funk an einen anderen Drucker schicken, damit sich Spieler gegenseitig etwas zufaxen können

## Telefon

- [ ] Spieler telefonieren über Simple Voice Chat miteinander. Vorher prüfen, ob die Schnittstelle das hergibt
- [ ] Ohne den Voice-Mod muss das Telefon trotzdem gehen, z. B. als Textgespräch

## Tablet

- [ ] **Kein eigener Computer** – das wäre zu einfach. Es ist Bildschirm und Fernbedienung für einen echten PC
- [ ] Erst am PC koppeln. Der PC muss laufen und über Funk erreichbar sein, sonst zeigt es „Keine Verbindung“
- [ ] Sicherheitsblock beachten: Wer nicht ins Netz darf, kommt auch mit dem Tablet nicht hinein

## Keycard und Türen

- [ ] **Keycard** mit Kartenleser: Eine bestimmte Karte öffnet eine Tür. Muss **ohne Programmieren** gehen – Karte am Leser anlernen, fertig
- [ ] **Nummernpad** als fertiger Block: Code einstellen, Tür geht auf
- [ ] Passt zum Sicherheitsblock, den es schon gibt: Wer dort erlaubt ist, kommt auf Wunsch auch ohne Karte hinein
- [ ] Wer möchte, kann beides auch in Lua und Blueprint auslesen (Karte, Spieler, Code)

## Unicode im Terminal

- [ ] Alle Schriftzeichen tippen und anzeigen, auch Kyrillisch, Griechisch, Chinesisch und Emojis. Anzeigen geht schon teilweise, tippen nur Zeichen bis „ÿ“
- [ ] Breite Zeichen brauchen zwei Felder, sonst überlappen sie

## Aus crickets-peripherals

- [ ] **Rechen-Beschleuniger:** Block für Prüfsummen, Verschlüsselung und Ton-Umrechnung, damit das nicht der Computer langsam in Lua macht
- Festplatten-Block: haben wir schon (Festplatten im Computer, Netzwerkspeicher, Laufwerk nimmt HDD, SSD und NVMe)

## Elektrische Eisenbahn

Großes Vorhaben, gedacht für später im Spiel. Ähnlicher Umfang wie bei bekannten Eisenbahn-Mods, aber alles elektrisch, am Computer
steuerbar und komplett selbst gebaut. In Stufen, damit nach jeder schon etwas fährt:

- [ ] **1. Weichen und Melder:** Weiche, die ein Computer (Lua und Blueprint) oder Redstone stellt. Gleismelder sagt, welche Lore gerade vorbeifährt
- [ ] **2. Signale:** rot und grün, von Hand programmiert oder automatisch, damit nie zwei Züge im selben Abschnitt sind
- [ ] **3. Züge:** Loren miteinander verbinden, auch Kistenloren. Elektrische Lok, die Strom braucht
- [ ] **4. Fahren:** Lok nach Programm oder Fahrplan zum Ziel schicken – oder der Spieler fährt selbst. Falsch gestellte Weiche = falscher Weg
- [ ] **5. Bahnhof:** Belader und Entlader für Kistenloren, passend zu Item-Pipe und automatischem Lager. Ladestelle für die Lok
- [ ] **6. Rohstoffe:** neue Schienen (Stromschiene, schnellere Schiene), dafür neue Erze und Zwischenteile
- [ ] Vorher klären: normale Minecraft-Schienen und Loren sollen weiter funktionieren, auch zusammen mit anderen Mods

## GPS-Bodenstation

Ein richtiges Bauwerk aus eigenen Blöcken, das man nach Plan aufbaut – keine Blöcke, die einfach zusammenwachsen wie beim Tank.

- [ ] **Neue Blöcke:** Fundament, Gittermast, Stromschiene (leitet Strom im Bauwerk nach oben), Signalverstärker, Atomuhr, Parabolschüssel, Steuerpult
- [ ] **Aufbau:** Fundament unten, Atomuhr und Verstärker in der Mitte, Mast nach oben, Schüssel ganz oben mit freiem Himmel
- [ ] **Bauhilfe:** Das Steuerpult zeigt fehlende Blöcke durchsichtig an ihrem Platz und sagt, was noch fehlt (kein Strom, kein Himmel)
- [ ] **Anlauf:** Die Atomuhr braucht viel Strom und eine Weile, bis sie genau geht. Vorher ist die Position ungenau
- [ ] **Reichweite und Genauigkeit:** Eine Station deckt einen großen Umkreis grob ab. Ab drei Stationen ist die Position auf den Block genau
- [ ] **Nutzen:** `gps.locate()` in Lua und ein Baustein im Blueprint, dazu Tablet und später die Lok. Ohne Station gibt es keine Position
- [ ] Privat oder für alle: Der Besitzer entscheidet, wer sein GPS benutzen darf
