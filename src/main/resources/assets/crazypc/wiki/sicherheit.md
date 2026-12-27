# Sicherheitsblock und Sicherheitskarte
Damit in deinem Netz nur mitmacht, wer es darf.

@items crazypc:security_block crazypc:security_card

Der Sicherheitsblock regelt, wer die Geräte in seinem Netz benutzen darf: Computer, Racks, Konsolen, Monitore und Netzwerkgeräte. Schließe ihn an eine Netzwerkleitung und an Strom an. Er gehört dem, der ihn setzt.

Im Fenster gibst du jedem Spieler eine Stufe, und eine für **Alle anderen**:

| Stufe | Darf |
|---|---|
| **Gesperrt** | nichts |
| **Hören** | öffentliche Sendungen auf einer Frequenz empfangen, mit dem eigenen [Radio](radio) oder Computer |
| **Ansehen** | dazu Bildschirme und Dateien ansehen, aber nichts eintippen oder ändern |
| **Bedienen** | alles benutzen und ändern, nur nicht die Liste |

## Spieler mit Karte hinzufügen
1. Gib dem anderen Spieler eine neue **Sicherheitskarte**.
2. Er nimmt sie in die Hand und bindet sie mit **Schleichen + Rechtsklick** an sich. Dann gibt er sie dir zurück.
3. Lege sie im Fenster ins Kartenfach oder klicke mit ihr auf den Block. Er darf jetzt alles **bedienen**; die Stufe änderst du in seiner Zeile.

Ein Klick auf die kleine Karte in der Zeile gibt sie dir zurück, und der Spieler ist von der Liste. Baust du den Block ab, fallen alle Karten heraus.

## Gut zu wissen
- Wer gerade online ist, steht auch ohne Karte in der Liste. So kannst du jemanden direkt sperren. Das × nimmt ihn wieder heraus.
- Ein neuer Block sperrt alle anderen. Die Stufen gelten sofort: Wer gesperrt wird, fliegt aus einem offenen Computer.
- Geschützte Geräte können Fremde auch nicht abbauen.
- [Funknachrichten](enet) aus dem Netz sind automatisch verschlüsselt. Lesen können sie nur deine geschützten Netze und die von Spielern, die ihr euch gegenseitig auf **Bedienen** gestellt habt.
- Funkbrücken im Netz koppeln nur mit Brücken von Spielern, die alles bedienen dürfen.

**Öffentliches Radio:** Stelle „Alle anderen“ auf **Hören** und deine Moderatoren auf **Bedienen**. Dann empfängt jeder deine Sendung, aber nur die Moderatoren kommen an den Computer.

**Fremde Computer:** Ein Computer oder Rack gehört dem, der es hinstellt, und bekommt dessen Stufe. Darf der Besitzer nicht ins Netz, verbindet sich das Kabel nicht mit seinem Computer: Seine Programme sehen nichts von deinem Netz, und deine Computer sehen ihn nicht. Er selbst kann ihn weiter benutzen. Mit **Ansehen** lesen seine Programme Geräte nur aus, ein Netzwerkspeicher ist schreibgeschützt. Bleibt ein Computer ohne Besitzer draußen, öffne ihn einmal selbst.

Ohne Strom kommt nur noch der Besitzer hinein. Wer einen Sicherheitsblock in ein fremdes geschütztes Netz setzt, ändert dort nichts. Verbindet jemand zwei fertige geschützte Netze, gelten beide Blöcke, bis das Kabel wieder weg ist. Operatoren kommen immer hinein.

> Hinweis: Geschützt ist nur, was über Leitungen am Sicherheitsblock hängt, und nur, solange er geladen ist. Bei langen Leitungen hilft ein [Chunk-Anker](chunk_anker) daneben. Leitungen selbst kann jeder abbauen – verlege sie am besten in der Wand. Netze hinter einer Funkbrücke brauchen einen eigenen Sicherheitsblock.

## Lua
Am Computer heißt das Gerät `security_block`. Programme können nur lesen, wer was darf:

`getLevel(name)` (`blocked`, `listen`, `view`, `use`), `isAllowed(name)` (darf bedienen), `getPlayers()`, `getOwner()`, `isOpen()`, `isPowered()`
