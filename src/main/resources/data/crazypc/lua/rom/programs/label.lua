local cmd, name = ...
if cmd == "set" and name then
  os.setComputerLabel(table.concat({select(2, ...)}, " "))
  print("Name gesetzt.")
elseif cmd == "clear" then
  os.setComputerLabel(nil)
  print("Name gelöscht.")
elseif cmd == "get" or cmd == nil then
  print(os.getComputerLabel() or "Kein Name gesetzt.")
else
  print("Benutzung: label [get | set <name> | clear]")
end
