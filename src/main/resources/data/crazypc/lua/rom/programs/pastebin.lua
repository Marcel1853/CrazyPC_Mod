-- Wie bei CC:Tweaked: pastebin get <code> <datei>, pastebin run <code> [werte]
local tr = os.translate
local args = {...}
local command = table.remove(args, 1)
if command == "get" and args[1] then
  shell.run("import", args[1], args[2] or "")
elseif command == "run" and args[1] then
  shell.run("import", "run", table.unpack(args))
elseif command == "put" then
  print(tr("Hochladen geht nicht, nur herunterladen."))
else
  print(tr("Benutzung: pastebin get <code> [datei]"))
  print(tr("Ohne Speichern starten: pastebin run <code> [werte]"))
end
