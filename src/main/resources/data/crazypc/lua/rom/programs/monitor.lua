local tr = os.translate
local side, prog = ...
if not side or not prog then print(tr("Benutzung: monitor <seite> <programm> [argumente]")) return end
-- Andere Wörter für die Seiten gehen auch
local seiten = {up = "top", oben = "top", down = "bottom", unten = "bottom", links = "left", rechts = "right",
  vorne = "front", vorn = "front", hinten = "back"}
side = seiten[side:lower()] or side
if peripheral.getType(side) ~= "monitor" then
  printError(tr("Kein Monitor an ") .. side)
  local da = {}
  for _, name in ipairs(peripheral.getNames()) do
    if peripheral.getType(name) == "monitor" then da[#da + 1] = name end
  end
  print(#da > 0 and tr("Gefunden: ") .. table.concat(da, ", ") or tr("Es ist kein Monitor angeschlossen."))
  return
end
local mon = peripheral.wrap(side)
local old = term.redirect(mon)
local ok, err = pcall(shell.run, table.concat({select(2, ...)}, " "))
term.redirect(old)
if not ok then printError(err) end
