# Sound Card
With a sound card your computer plays real music: MP3, OGG and WAV through [speakers](lautsprecher) and [subwoofers](subwoofer).

@items crazypc:sound_card_1 crazypc:sound_card_2 crazypc:sound_card_3

Simple sounds with `playNote` and `playSound` work without a sound card.

## The three tiers
| Tier | Speakers | Subwoofers |
|---|---|---|
| 1 | 2 | – |
| 2 | 4 | 1 |
| 3 | 8 | 2 |

## How it works
1. Put the sound card into the parts window (sneak + right-click the computer).
2. Place speakers right next to the computer or connect them with a [network conduit](netzwerk).
3. Type `musik` in the terminal.

If there are more speakers than the card can handle, the nearest ones play. A speaker only ever plays for one computer. A [speaker](boxen) built from several blocks counts as one.

## Where does the music come from?
- **Music folder of the world:** the folder `crazypc/musik` in the world folder. On the computer it is called `/musik` and is read-only.
- **Hard drive, USB stick, floppy:** each has its own folder `crazypc/drives/<number>` in the world folder. The number is in the tooltip.

## What it costs
While music plays, the computer needs more power, computing time and RAM and gets warmer. Every speaker adds to that.

> Tip: write your own player with the [music](music) API.
