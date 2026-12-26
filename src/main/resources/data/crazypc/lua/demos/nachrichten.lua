-- Nachrichten: grüßt alle Computer im Netzwerk. Der Zähler liegt im Netzwerkspeicher.
-- Aufruf: nachrichten [links|rechts]
local tr = os.translate
local rechts = ... == "rechts"
local ui = require("ui")
local mon = peripheral.wrap("top")
for scale = 3, 0.5, -0.5 do
  mon.setTextScale(scale)
  local w, h = mon.getSize()
  if w >= 30 and h >= 12 then break end
end
local app = ui.new("top")
local W, H = app.w, app.h

sleep(1)
local function nas()
  for _, name in ipairs(fs.list("/")) do if name:find("^nas_") then return "/" .. name .. "/zaehler.txt" end end
end
local function lies()
  local p = nas()
  if not p then return tr("kein Speicher") end
  if not fs.exists(p) then return 0 end
  local f = fs.open(p, "r") local n = tonumber(f.readAll()) or 0 f.close()
  return n
end
app:label{x = 2, y = 2, w = W - 2, text = rechts and tr("Nachrichten: rechts") or tr("Nachrichten: links"), align = "center"}
local text = app:label{x = 2, y = 4, w = W - 2, text = tr("Noch keine Nachricht"), align = "center"}
local summe = app:label{x = 2, y = H - 1, w = W - 2, text = "", align = "center"}
local function zeige() summe:set{text = tr("Im Speicher gezählt: ") .. tostring(lies())} end
app:button{x = 3, y = 6, w = W - 4, h = 4, text = tr("Gruß senden"), onClick = function(_, spieler)
  network.broadcast(spieler or "?", "gruss")
  text:set{text = tr("Gesendet!")}
  local n, p = lies(), nas()
  if p and type(n) == "number" then local f = fs.open(p, "w") f.write(tostring(n + 1)) f.close() end
  zeige()
end}
app:on("network_message", function(_, wer, protokoll)
  if protokoll == "gruss" then text:set{text = tr("Gruß von ") .. tostring(wer)} end
end)
app:every(1, zeige)
zeige()
app:run()
