# Speaker Types
The right speaker for every room, from the small bookshelf speaker to a wall of stage speakers. All of them play sounds and music like the [speaker](lautsprecher).

@items crazypc:shelf_speaker crazypc:studio_monitor crazypc:panel_speaker crazypc:soundbar crazypc:guitar_amp crazypc:horn_speaker crazypc:tower_speaker crazypc:line_array crazypc:stage_speaker crazypc:stage_subwoofer

| Speaker | Audible up to | Special feature |
|---|---|---|
| Bookshelf Speaker | 24 blocks | small, for a room |
| Panel Speaker | 24 blocks | flat on walls, ceilings or floors |
| Soundbar | 24–40 blocks | up to 3 side by side |
| Studio Monitor | 32 blocks | clear treble |
| Guitar Amp | 40 blocks | warm sound |
| Speaker | 48 blocks | the all-rounder |
| Tower Speaker | 40–70 blocks | up to 4 on top of each other |
| Line Array | 48–96 blocks | up to 6 below each other, hangs from the ceiling |
| Horn Speaker | 72 blocks | tinny, hardly any bass, good for announcements |
| Stage Speaker | 48–96 blocks | up to 4 wide and 4 high |
| Stage Subwoofer | – | [subwoofer](subwoofer) for the stage, up to 4 wide and 2 high |

## Building large speakers
Place the same speakers next to each other, facing the same way, and they join into a rectangle on their own. The whole group counts as **one** speaker for the [sound card](soundkarte) and needs only one cable. The larger it is, the farther you hear it.

With a block in your hand you build on instead of opening the window.

## Adjusting each speaker
**Right-click** opens the window of the speaker: name, volume, bass and treble. Hold Shift to make the steps ten times as large. The knobs on the computer still apply to all speakers, those of the speaker are added on top.

The window also shows the name in the network. Use it to control the speaker from a program:
```lua
local box = peripheral.wrap("speaker_3")
box.setVolume(60)   -- 0 to 100
box.setBass(80)     -- 50 = neutral
box.setTreble(50)
```
Or give it a name of your own and search for it:
```lua
for _, name in ipairs(peripheral.getNames()) do
  if peripheral.getType(name) == "speaker" then
    local box = peripheral.wrap(name)
    if box.getLabel() == "Stage" then box.setVolume(100) end
  end
end
```

## Moving to the music
When a computer plays music, the cones move along, each the way it sounds:
- **Subwoofers** and the lower cones of the tower speaker follow only the bass.
- **Normal speakers** follow bass and voices; horn speaker, soundbar and guitar amp almost only voices and instruments.
- **Tweeters** tremble with cymbals and hissing sounds. You only see that from close up.

How far away you can see it is set under [Sound Settings](ton), 64 blocks by default. The server works out the beats only once per song, after that it costs nothing.

## Several speakers
Every player hears a song only from the speaker that is loudest for them, otherwise it would sound doubled. Speakers no more than 12 blocks apart play louder instead: two by 2 dB, four by 4 dB, eight or more by 6 dB.

> Tip: Put the stage speaker on a stage subwoofer of the same width, they look like one piece.
