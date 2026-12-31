-- Druckt eine Datei: Bilder (.img) als Bild, alles andere als Text.
local tr = os.translate
local name, copies = ...
if not name then print(tr("Benutzung: drucken <datei> [kopien]")) return end
local printer = peripheral.find("printer")
if not printer then printError(tr("Kein Drucker gefunden")) return end
local p = shell.resolve(name)
if not fs.exists(p) or fs.isDir(p) then printError(tr("Datei nicht gefunden: ") .. name) return end

local order = {title = tostring((fs.getName(p):gsub("%.%w+$", ""))), copies = tonumber(copies) or 1}
if p:find("%.img$") then
  order.image = image.load(p)
else
  local h = fs.open(p, "r")
  order.text = h.readAll() or ""
  h.close()
end
local pages, err = printer.print(order)
if not pages then printError(err == "busy" and tr("Der Drucker hat zu viele Aufträge") or err) return end
print(tr("Seiten: ") .. pages * math.max(1, math.min(16, order.copies)))
local state = printer.getState()
if state == "no_paper" then print(printer.getPaper() > 0 and tr("Weißes Papier fehlt") or tr("Papier fehlt")) elseif state == "no_ink" then print(tr("Tinte fehlt")) end
