# fs – Files
With `fs` you read and write files – for settings, high scores or notes.

## Writing and reading
```lua
local f = fs.open("note.txt", "w")
f.writeLine("Shopping: iron, coal")
f.close()

local f = fs.open("note.txt", "r")
print(f.readAll())
f.close()
```
Instead of `"w"` (overwrite) there is `"a"` to append.

## More functions
| Function | Effect |
|---|---|
| `list(path)` | content of a folder |
| `exists(path)`, `isDir(path)` | does it exist, is it a folder? |
| `makeDir`, `delete`, `copy`, `move` | create, delete, copy, move |
| `transfer(from, to)` | all files to another drive, see [Hard Drives](speicher) |
| `getSize(path)`, `getFreeSpace(path)` | size and free space |
| `combine(a, b)`, `getName(path)` | build and split paths |

> Note: The folder `rom` contains the bundled programs and is read-only. Media from the [drive](laufwerk) are found under `disk`.

## Settings and JSON
```lua
settings.set("name", "Alex")
settings.save()
print(settings.get("name", "nobody"))

local data = textutils.unserializeJSON('{"points": 12}')
print(data.points)
```
`settings` keeps values across a restart once you call `save()`. `fs.find("*.lua")` finds files.
