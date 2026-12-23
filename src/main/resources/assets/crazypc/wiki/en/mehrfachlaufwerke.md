# Floppy Array and USB Hub
More room for media: the **floppy array** has 5 slots for floppy disks, the **USB hub** 4 ports for USB sticks. Each medium is mounted as its own disk (`/disk`, `/disk2` …).

@items crazypc:floppy_array crazypc:usb_hub

## Usage
- Click with a medium **exactly on the slot** it should go into. If it is taken, it goes into the next free one.
- Clicking a slot with an empty hand ejects that medium.
- Every slot has its own LED that blinks on access.

## In Lua
You know the methods from the [drive](laufwerk) – they just take the slot number as first argument.
```lua
local a = peripheral.find("drive_array")   -- USB hub: "usb_hub"
for i = 1, a.getSlotCount() do
  if a.isDiskPresent(i) then print(i, a.getMountPath(i), a.getDiskLabel(i)) end
end
```

| Method | Result |
|---|---|
| `getSlotCount()` | number of slots |
| `isDiskPresent(n)` | is something in slot n? |
| `getDiskID(n)`, `getDiskLabel(n)` | number and name of the medium |
| `getMediaType(n)`, `getCapacity(n)` | "floppy" or "usb" and size in bytes |
| `getMountPath(n)` | mount point, e.g. "disk2" |
| `ejectDisk(n)` | eject the medium |

The events `disk` and `disk_eject` additionally deliver the slot number.
