-- Stromanzeige: liest den Stromzähler übers Netzwerkkabel aus und schaltet ihn.
local tr = os.translate
local ui = require("ui")
local mon = peripheral.wrap("top")
for groesse = 3, 0.5, -0.5 do
  mon.setTextScale(groesse)
  local w, h = mon.getSize()
  if w >= 34 and h >= 13 then break end
end
local app = ui.new("top")
local W, H = app.w, app.h
local z = peripheral.find("power_meter")
while not z do sleep(1) z = peripheral.find("power_meter") end

app:label{x = 2, y = 2, w = W - 2, text = tr("Stromzähler"), align = "center"}
local jetzt = app:label{x = 3, y = 4, w = W - 4, text = ""}
local summe = app:label{x = 3, y = 5, w = W - 4, text = ""}
local balken = app:progress{x = 3, y = 7, w = W - 4, value = 0}
local hoch = 1
local function zeige()
  local f = z.getFlow()
  hoch = math.max(hoch, f)
  jetzt:set{text = string.format(tr("Jetzt: %d FE/t (höchstens %d)"), math.floor(f), math.floor(hoch))}
  summe:set{text = string.format(tr("Gezählt: %d FE"), math.floor(z.getTotal()))}
  balken:set{value = f / hoch}
end
app:switch{x = 3, y = 9, text = tr("Strom an"), value = z.isEnabled(), onChange = function(_, an) z.setEnabled(an) zeige() end}
local b = math.floor((W - 5) / 2)
app:button{x = 3, y = 11, w = b, h = 3, text = tr("Grenze 50"), onClick = function() z.setLimit(50) hoch = 1 zeige() end}
app:button{x = 4 + b, y = 11, w = b, h = 3, text = tr("ohne Grenze"), onClick = function() z.setLimit(nil) hoch = 1 zeige() end}
app:every(1, zeige)
zeige()
app:run()
