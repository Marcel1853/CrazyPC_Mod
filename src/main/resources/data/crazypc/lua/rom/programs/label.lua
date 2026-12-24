local tr = os.translate
local cmd, name = ...
if cmd == "set" and name then
  os.setComputerLabel(table.concat({select(2, ...)}, " "))
  print(tr("Name gesetzt."))
elseif cmd == "clear" then
  os.setComputerLabel(nil)
  print(tr("Name gelöscht."))
elseif cmd == "get" or cmd == nil then
  print(os.getComputerLabel() or tr("Kein Name gesetzt."))
else
  print(tr("Benutzung: label [get | set <name> | clear]"))
end
