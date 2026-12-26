-- Leitstelle der Eisenbahn: Die Lore hält im Bahnhof, das Signal zeigt Rot, nach der Wartezeit geht es weiter.
-- Vor der Weiche zählt der Gleismelder mit und schickt sie abwechselnd auf Gleis 1 und Gleis 2.
local tr = os.translate
local ui = require("ui")
local warten = 5                   -- Aufenthalt in Sekunden, gern ändern
local mon = peripheral.wrap("top")
for groesse = 3, 0.5, -0.5 do
  mon.setTextScale(groesse)
  local w, h = mon.getSize()
  if w >= 34 and h >= 14 then break end
end
local app = ui.new("top")
local W, H = app.w, app.h
local function finde(art)
  local d = peripheral.find(art)
  while not d do sleep(1) d = peripheral.find(art) end
  return d
end
local melder, signal, halt = finde("rail_sensor"), finde("rail_signal"), finde("rail_stop")
finde("rail_switch")
local weiche                       -- die erste Weiche teilt, die zweite führt die Gleise nur wieder zusammen
for _, name in ipairs(peripheral.getNames()) do
  if peripheral.getType(name) == "rail_switch" and (not weiche or name < weiche) then weiche = name end
end
weiche = peripheral.wrap(weiche)

app:label{x = 2, y = 2, w = W - 2, text = tr("Eisenbahn-Leitstelle"), align = "center"}
local oben = app:label{x = 3, y = 4, w = W - 4, text = ""}
local unten = app:label{x = 3, y = 5, w = W - 4, text = ""}
-- Am Computer selbst steht mit, was gerade passiert
local function melde(text)
  print(string.format("[%s] %s", textutils.formatTime(os.time(), true), text))
end
local automatik, rest = true, warten
local function zeige()
  oben:set{text = tr("Runden: ") .. melder.getCount() .. tr("   Weiche: Gleis ") .. (weiche.isBranch() and "2" or "1")}
  unten:set{text = not halt.isWaiting() and tr("Lore ist unterwegs") or automatik and tr("Bahnhof, weiter in ") .. rest .. " s" or tr("Bahnhof, wartet auf Abfahrt")}
end
local function abfahrt()
  signal.setGreen(true)
  halt.send()
  melde(tr("Abfahrt, Signal grün"))
  zeige()
end
app:switch{x = 3, y = 7, text = tr("Automatik"), value = true, onChange = function(_, an) automatik, rest = an, warten zeige() end}
local b = math.floor((W - 5) / 2)
app:button{x = 3, y = 9, w = b, h = 3, text = tr("Weiche"), onClick = function() weiche.toggle() zeige() end}
app:button{x = 4 + b, y = 9, w = b, h = 3, text = tr("Abfahrt"), onClick = abfahrt}

app:on("rail_stopped", function() signal.setGreen(false) rest = warten melde(tr("Lore hält im Bahnhof, Signal rot")) zeige() end)
app:on("rail_cart", function() if automatik then weiche.toggle() end melde(tr("Runde ") .. melder.getCount()) zeige() end)
app:on("rail_switch", function() melde(tr("Weiche: Gleis ") .. (weiche.isBranch() and "2" or "1")) zeige() end)
app:every(1, function()
  if automatik and halt.isWaiting() then
    rest = rest - 1
    if rest <= 0 then return abfahrt() end
  end
  zeige()
end)
halt.stop()
signal.setGreen(false)
melde(tr("Leitstelle läuft, bedient wird am Bildschirm"))
zeige()
app:run()
