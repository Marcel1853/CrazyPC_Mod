# Soundkarte
Mit einer Soundkarte spielt dein Computer richtige Musik: MP3, OGG und WAV über [Lautsprecher](lautsprecher) und [Subwoofer](subwoofer).

@items crazypc:sound_card_1 crazypc:sound_card_2 crazypc:sound_card_3

Einfache Töne mit `playNote` und `playSound` gehen auch ohne Soundkarte.

## Die drei Stufen
| Stufe | Lautsprecher | Subwoofer |
|---|---|---|
| 1 | 2 | – |
| 2 | 4 | 1 |
| 3 | 8 | 2 |

## So geht's
1. Setze die Soundkarte im Teile-Fenster ein (Schleichen + Rechtsklick auf den Computer).
2. Stelle Lautsprecher direkt neben den Computer oder schließe sie mit einer [Netzwerkleitung](netzwerk) an.
3. Tipp im Terminal `musik` ein.

Mehr Boxen schaffst du mit zusätzlichen Soundkarten im [Erweiterungsblock](erweiterung). Sind mehr Lautsprecher da, als die Karte schafft, spielen die nächsten. Ein Lautsprecher spielt immer nur für einen Computer. Eine aus mehreren Blöcken gebaute [Box](boxen) zählt als eine.

## Woher kommt die Musik?
- **Musikordner der Welt:** der Ordner `crazypc/musik` im Weltordner. Am Computer heißt er `/musik` und ist nur lesbar.
- **Festplatte, USB-Stick, Diskette:** jede hat ihren eigenen Ordner `crazypc/drives/<Nummer>` im Weltordner. Die Nummer steht im Tooltip.

## Was das kostet
Solange Musik läuft, braucht der Computer mehr Strom, Rechenzeit und RAM und wird wärmer. Jede Box kommt dazu.

> Tipp: Eigene Player programmierst du mit der API [music](music).
