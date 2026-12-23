-- Testbench: Nachrichten (rechts). Startet von selbst; mit Strg+T beenden, mit "startup" wieder starten.
local ui = require("ui")
local mon = peripheral.wrap("top")
for scale = 3, 0.5, -0.5 do
  mon.setTextScale(scale)
  local w, h = mon.getSize()
  if w >= 30 and h >= 12 then break end
end
local app = ui.new("top")
local W, H = app.w, app.h

-- Zwei Computer an verschiedenen Kabelfarben, verbunden über den Switch; der Zähler liegt im Netzwerkspeicher
sleep(1)
local function nas()
  for _, name in ipairs(fs.list("/")) do if name:find("^nas_") then return "/" .. name .. "/zaehler.txt" end end
end
local function lies()
  local p = nas()
  if not p then return "kein Speicher" end
  if not fs.exists(p) then return 0 end
  local f = fs.open(p, "r") local n = tonumber(f.readAll()) or 0 f.close()
  return n
end
app:label{x = 2, y = 2, w = W - 2, text = "Nachrichten: rechts", align = "center"}
local text = app:label{x = 2, y = 4, w = W - 2, text = "Noch keine Nachricht", align = "center"}
local summe = app:label{x = 2, y = H - 1, w = W - 2, text = "", align = "center"}
local function zeige() summe:set{text = "Im Speicher gezählt: " .. tostring(lies())} end
app:button{x = 3, y = 6, w = W - 4, h = 4, text = "Gruß senden", onClick = function(_, spieler)
  local ok = network.send(4003, spieler or "?", "gruss")
  text:set{text = ok and "Gesendet!" or "Nicht verbunden"}
  local n, p = lies(), nas()
  if p and type(n) == "number" then local f = fs.open(p, "w") f.write(tostring(n + 1)) f.close() end
  zeige()
end}
app:on("network_message", function(_, wer, protokoll)
  if protokoll == "gruss" then text:set{text = "Gruß von " .. tostring(wer)} end
end)
app:every(1, zeige)
zeige()
app:run()
