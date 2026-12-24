-- Schickt eine Datei an einen anderen Drucker. Ohne Nummer: die eigene Faxnummer anzeigen.
local tr = os.translate
local number, name = ...
local printer = peripheral.find("printer")
if not printer then printError(tr("Kein Drucker gefunden")) return end
if not number or not tonumber(number) or not name then
  print(tr("Benutzung: faxen <nummer> <datei>"))
  print(tr("Deine Faxnummer: ") .. printer.getNumber())
  return
end
local p = shell.resolve(name)
if not fs.exists(p) or fs.isDir(p) then printError(tr("Datei nicht gefunden: ") .. name) return end
local order = {title = tostring((fs.getName(p):gsub("%.%w+$", "")))}
if p:find("%.img$") then
  order.image = image.load(p)
else
  local h = fs.open(p, "r")
  order.text = h.readAll() or ""
  h.close()
end
local ok, why = printer.fax(tonumber(number), order)
local reasons = {unreachable = tr("Nicht erreichbar"), refused = tr("Der andere Drucker nimmt keine Faxe an"),
  busy = tr("Der andere Drucker hat zu viele Aufträge"), self = tr("Das ist deine eigene Nummer")}
if ok then print(tr("Fax gesendet")) else printError(reasons[why] or tostring(why)) end
