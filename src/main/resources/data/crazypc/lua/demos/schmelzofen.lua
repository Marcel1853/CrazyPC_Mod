-- Schmelzofen: zeigt Zustand, Hitze und alle Reihen und schaltet den Ofen ein und aus.
local tr = os.translate
local ui = require("ui")
local mon = peripheral.wrap("top")
for groesse = 3, 0.5, -0.5 do
  mon.setTextScale(groesse)
  local w, h = mon.getSize()
  if w >= 34 and h >= 13 then break end
end
local app = ui.new("top")
local W = app.w
local ofen = peripheral.find("smelter")
while not ofen do sleep(1) ofen = peripheral.find("smelter") end

local namen = {working = tr("Schmilzt"), heating = tr("Heizt auf"), idle = tr("Leer: neues Erz liegt im Fass"), full = tr("Ausgang ist voll"),
  no_power = tr("Kein Strom"), no_fuel = tr("Kein Brennstoff"), off = tr("Ausgeschaltet"), redstone = tr("Redstone hält ihn an"), incomplete = tr("Es fehlen Blöcke")}
app:label{x = 2, y = 1, w = W - 2, text = tr("Schmelzofen"), align = "center"}
local status = app:label{x = 3, y = 3, w = W - 4, text = ""}
local hitze = app:progress{x = 3, y = 4, w = W - 4, value = 0}
local zeilen = {}
for i = 1, #ofen.getRows() do
  zeilen[i] = {app:label{x = 3, y = 5 + i, w = 18, text = ""}, app:progress{x = 22, y = 5 + i, w = W - 23, value = 0}}
end
local function zeige()
  local s, t = ofen.getStatus(), ofen.getTemperature()
  status:set{text = (namen[s] or s) .. " · " .. math.floor(t) .. " °C"}
  hitze:set{value = t / ofen.getMaxTemperature()}
  for i, r in ipairs(ofen.getRows()) do
    zeilen[i][1]:set{text = string.format(tr("Reihe %d: %d übrig"), i, r.input and r.input.count or 0)}
    zeilen[i][2]:set{value = r.progress or 0}
  end
end
app:switch{x = 3, y = 13, text = tr("Ofen an"), value = ofen.isEnabled(), onChange = function(_, an) ofen.setEnabled(an) zeige() end}
app:every(0.5, zeige)
zeige()
app:run()
