# Storage Drives
The storage drive holds all of your computer's files – programs, notes, save games.

@items crazypc:hdd crazypc:ssd crazypc:nvme

## Which one suits you?
| Type | Size | Speed | Boot time | Special |
|---|---|---|---|---|
| HDD | 2 MB | slow | 6 seconds | lots of space for little money, rattles at startup |
| SSD | 1 MB | fast | 2.5 seconds | cool, economical and silent |
| NVMe SSD | 4 MB | fastest | 1.5 seconds | silent, gets warm |

Without a storage drive, the computer also boots from a floppy disk with `startup.lua`. That takes 8 seconds. Whatever you type while it boots reaches the shell afterwards. Desktop, Home Screen and Command Center show their own boot screen, “Classic” boots in the terminal. The setting `bootTime` of the mod turns the waiting time off.

> Note: Very rarely, on average once in 6 hours of running, a computer with an **HDD** crashes. It shows a blue screen and restarts by itself after 10 seconds. Saved files stay safe and `startup.lua` starts again. SSD and NVMe do not crash. Whoever is standing nearby gets an advancement for it. To turn this off: `hddCrashes = false`.

> Tip: The files stay on the part. If you put the drive into another computer, you take everything with you.

Every drive has its own number. It is shown next to the computer number at startup, by the command `id`, and when you point at the drive with the mouse. In programs, `os.getDriveID()` returns it. In the world folder, the files are in `crazypc/drives/<number>`.

## Moving to a new drive
1. Place a [disk drive](laufwerk) next to the computer and insert the **new** hard drive with a right-click.
2. Type `clone` in the terminal. Or click the folder `disk` in the app **Files** and then **Copy everything here**.
3. Switch off the computer, install the new drive and switch it on again.

The old drive stays as it is. If the new one doesn't have enough space, nothing is copied and you are told how much is missing. That happens easily from HDD to SSD, because the SSD is smaller. You can also move from a floppy disk this way: `clone /disk /`.

For exchanging data in between there are also [floppy disks and USB sticks](laufwerk).
