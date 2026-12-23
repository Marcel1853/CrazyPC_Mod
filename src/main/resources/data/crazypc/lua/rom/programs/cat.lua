local name = ...
if not name then print("Benutzung: cat <datei>") return end
local p = shell.resolve(name)
if not fs.exists(p) or fs.isDir(p) then printError("Datei nicht gefunden: " .. name) return end
local h = fs.open(p, "r")
textutils.pagedPrint(h.readAll() or "")
h.close()
