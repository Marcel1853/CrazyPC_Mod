# Subwoofer
More bass: the subwoofer plays every note of the [speakers](lautsprecher) within **8 blocks** one octave lower along with them.

@items crazypc:subwoofer crazypc:stage_subwoofer

With music from a computer it boosts the bass of the song coming from the speakers. Several subwoofers do not make it louder, the highest setting counts. The computer needs a [sound card](soundkarte) of tier 2 or higher for that.

Depending on its size, the stage subwoofer reaches **12 to 33 blocks** and can be built into a large one, see [Speaker Types](boxen).

## Setting the bass
- **Right-click** turns the bass knob one step: 0 (off) → 1 → 2 → 3 → 0.
- Or via Lua:
```lua
local sub = peripheral.find("subwoofer")
sub.setBass(3)
print(sub.getBass())
```
