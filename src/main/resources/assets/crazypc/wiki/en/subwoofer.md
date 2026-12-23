# Subwoofer
More bass: the subwoofer plays every note of the [speakers](lautsprecher) within **8 blocks** one octave lower along with them.

@items crazypc:subwoofer

With music from a computer it plays the low notes of the song. The computer needs a [sound card](soundkarte) of tier 2 or higher for that.

## Setting the bass
- **Right-click** turns the bass knob one step: 0 (off) → 1 → 2 → 3 → 0.
- Or via Lua:
```lua
local sub = peripheral.find("subwoofer")
sub.setBass(3)
print(sub.getBass())
```
