# Microphone
Stand in front of it and talk: your voice comes out of all speakers of the connected computer. Use it for announcements at the station, on stage or all over the house.

@items crazypc:microphone crazypc:microphone_stand

There are two versions that do the same: the **Microphone** for the desk and the **Microphone Stand** for floor and stage, with the microphone at head height.

> Server and players need the mod **Simple Voice Chat** for this. You talk with the microphone you have set up there. Without the mod the block is decoration.

## Setting it up
1. Put the microphone next to the computer or connect it with a [network cable](leitungen).
2. The computer needs a [sound card](soundkarte) and at least one [speaker](boxen). The sound card decides how many speakers join in.
3. When the ring glows red, it is ready. Stand in front of it and talk.

When you talk into it, a short notice appears above your hotbar. That way you also notice if you just happen to stand next to it.

## Settings
Right-click opens the window.

| Setting | Effect |
|---|---|
| Switched on | off means nobody can be heard |
| Listening range | 1 to 8 blocks, 3 by default |
| Volume | 0 to 200 % for the voice, combined with the control of each speaker |
| Quieter music while talking | music of this computer gets quieter while someone talks |
| Speaker hears themselves | off by default; useful for trying it out alone |

The menu of Simple Voice Chat has a matching control **Microphone (CrazyPC)**. It only affects you.

## Who hears what?
- Everyone hears the voice only from the speaker that is loudest for them. How far it carries depends on the speaker.
- Anyone within 8 blocks of the person talking hears them directly and not a second time from the speaker.
- Anyone talking in a closed group of Simple Voice Chat is not heard through the speakers.

## Commands
| Function | Effect |
|---|---|
| `setOn(yes)`, `isOn()` | switch on and off |
| `setVolume(percent)`, `getVolume()` | volume of the voice |
| `setRange(blocks)`, `getRange()` | how far it listens |
| `getTalker()` | who is talking right now, otherwise `nil` |

A lamp that is lit while someone is talking:
```lua
while true do
  local _, player, talking = os.pullEvent("microphone")
  redstone.setOutput("back", talking)
  if talking then print(player .. " is talking") end
end
```
