# Drive and Media
Share programs, back up save games, carry data from computer to computer – that's what the drive with floppy disks and USB sticks is for.

@items crazypc:disk_drive crazypc:floppy_disk crazypc:usb_stick_1 crazypc:usb_stick_2 crazypc:usb_stick_3

Several media at once: [Floppy Array and USB Hub](mehrfachlaufwerke).

## How much fits?
| Medium | Size |
|---|---|
| Floppy disk | 128 KB |
| USB stick, tier 1 | 512 KB |
| USB stick, tier 2 | 2 MB |
| USB stick, tier 3 | 8 MB |

Every bigger USB stick is crafted from the smaller one. **HDD, SSD and NVMe** fit in as well – that's how you [move to a new drive](speicher).

## Usage
- **Right-click** with the medium in hand to insert it; with an empty hand you eject it.
- The block shows what is inserted: the floppy in the slot or the stick in the port.
- The lamp is lit while something is inserted and **blinks** while reading or writing.
- On the computer the medium appears as the folder `disk`.

## In Lua
```lua
local d = peripheral.find("drive")
print(d.getMediaType())   -- "floppy", "usb", "hdd" …
print(d.getCapacity())    -- size in bytes
d.setDiskLabel("Games")
d.ejectDisk()
```
There are also `isDiskPresent`, `hasData`, `getDiskID`, `getDiskLabel` and `getMountPath`. On insert and eject, programs receive the events `disk` and `disk_eject`.

> Tip: If the medium contains a `startup.lua`, it starts automatically – see [Autostart](autostart).
