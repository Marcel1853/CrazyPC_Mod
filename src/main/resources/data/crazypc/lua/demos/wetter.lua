-- Wetterstation: liest die Sensor-Station aus. Zeigt Uhrzeit, Wetter, Mond und wer in der Nähe ist.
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
local s = peripheral.find("sensor_station")
while not s do sleep(1) s = peripheral.find("sensor_station") end

local WETTER = {clear = tr("klar"), rain = tr("Regen"), thunder = tr("Gewitter")}
app:label{x = 2, y = 2, w = W - 2, text = tr("Wetterstation"), align = "center"}
local uhr = app:label{x = 2, y = 4, w = W - 2, text = "", align = "center"}
local zeilen = {}
for i = 1, 4 do zeilen[i] = app:label{x = 3, y = 5 + i, w = W - 4, text = ""} end
local tag = app:progress{x = 3, y = H - 1, w = W - 4, value = 0}
local letzter = "–"

local function zeige()
  local t = s.getTime()
  local h = (t + 6000) % 24000
  uhr:set{text = string.format(tr("%02d:%02d Uhr, %s"), math.floor(h / 1000), math.floor(h % 1000 * 60 / 1000), s.isDay() and tr("Tag") or tr("Nacht"))}
  zeilen[1]:set{text = tr("Wetter: ") .. (WETTER[s.getWeather()] or "?") .. tr("   Licht: ") .. s.getLight()}
  zeilen[2]:set{text = tr("Biom: ") .. s.getBiome():gsub("minecraft:", "")}
  local namen = {}
  for _, p in ipairs(s.getPlayers(16)) do namen[#namen + 1] = p.name end
  zeilen[3]:set{text = tr("Hier: ") .. (#namen > 0 and table.concat(namen, ", ") or tr("niemand"))}
  zeilen[4]:set{text = tr("Zuletzt: ") .. letzter}
  tag:set{value = h / 24000}
end
app:on("player_enter", function(name) letzter = tostring(name) .. tr(" kam") zeige() end)
app:on("player_leave", function(name) letzter = tostring(name) .. tr(" ging") zeige() end)
app:every(1, zeige)
zeige()
app:run()
