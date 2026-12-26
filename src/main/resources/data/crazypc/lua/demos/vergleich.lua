-- Vergleich Wasser gegen Kühlflüssigkeit: rechnet mit voller Last und zeigt, wie warm der Computer dabei wird.
local tr = os.translate
local ui = require("ui")
local mon = peripheral.wrap("top")
for scale = 3, 0.5, -0.5 do
  mon.setTextScale(scale)
  local w, h = mon.getSize()
  if w >= 30 and h >= 13 then break end
end
local app = ui.new("top")
local W, H = app.w, app.h
local titel = app:label{x = 2, y = 2, w = W - 2, text = "", align = "center"}
local temp = app:label{x = 3, y = 4, w = W - 4, text = ""}
local balken = app:progress{x = 3, y = 5, w = W - 4, value = 0}
local cpu = app:label{x = 3, y = 7, w = W - 4, text = ""}
local kraft = app:label{x = 3, y = 8, w = W - 4, text = ""}
local last, heiss = true, false

local function zeige()
  local t, k = hw.getTemperature(), network.getCooling()
  if t > 85 then heiss = true elseif t < 60 then heiss = false end   -- Notbremse, falls die Kühlung fehlt
  local laeuft = k and k.runningPumps > 0
  titel:set{text = not laeuft and tr("Keine Kühlung") or k.coolant and tr("Mit Kühlflüssigkeit") or tr("Mit Wasser")}
  temp:set{text = string.format(tr("Temperatur: %.1f °C"), t)}
  balken:set{value = math.min(1, t / 100)}
  cpu:set{text = heiss and tr("Zu heiß, macht Pause") or string.format(tr("Last: %.0f %%"), hw.getCpuUsage())}
  kraft:set{text = string.format(tr("Kühlleistung: %.1f"), k and k.capacity or 0)}
end
app:switch{x = 3, y = 10, text = tr("Volllast"), value = true, onChange = function(_, an) last = an end}
app:every(1, zeige)
app:every(0.05, function()
  if not last or heiss then return end
  local s = 0
  for i = 1, 12000 do s = (s * 31 + i) % 1000003 end
end)
zeige()
app:run()
