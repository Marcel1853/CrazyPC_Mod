-- Zugleitstelle: zeigt alle Züge, hält sie an und bringt die Kohle vom Entlader zurück zum Belader.
local tr = os.translate
local ui = require("ui")
local mon = peripheral.wrap("top")
for groesse = 3, 0.5, -0.5 do
  mon.setTextScale(groesse)
  local w, h = mon.getSize()
  if w >= 34 and h >= 14 then break end
end
local app = ui.new("top")
local W = app.w
local function finde(art)
  local d = peripheral.find(art)
  while not d do sleep(1) d = peripheral.find(art) end
  return d
end
local leitstelle, pipe = finde("train_control"), finde("item_pipe")
local belader, entlader            -- beide hängen an der Item-Pipe mit Mini-PC
while not (belader and entlader) do
  for _, ort in ipairs(pipe.getPlaces()) do
    if ort.block:find("cart_loader") then belader = ort.name end
    if ort.block:find("cart_unloader") then entlader = ort.name end
  end
  sleep(0.5)
end
local zustand = {waiting = tr("wartet"), driving = tr("fährt"), stopped = tr("steht"), no_power = tr("kein Strom")}

app:label{x = 2, y = 2, w = W - 2, text = tr("Zugleitstelle"), align = "center"}
local zeilen, balken = {}, {}
for i = 1, 2 do
  zeilen[i] = app:label{x = 3, y = 1 + i * 3, w = W - 4, text = ""}
  balken[i] = app:progress{x = 3, y = 2 + i * 3, w = W - 4, value = 0}
end
local fahrplan = {{station = "Mine", wait = 8}, {station = "Depot", wait = "empty"}}

local function zeige()
  local zuege = leitstelle.getTrains()
  for i = 1, 2 do
    local z = zuege[i]
    zeilen[i]:set{text = z and string.format("%s: %s %s", z.name, zustand[z.state] or z.state, z.station ~= "" and z.station or z.target) or ""}
    balken[i]:set{value = z and z.energy / z.capacity or 0}
  end
end
local function alle(tu)
  for _, z in ipairs(leitstelle.getTrains()) do tu(z) end
  zeige()
end
local b = math.floor((W - 5) / 2)
app:button{x = 3, y = 11, w = b, h = 3, text = tr("Losfahren"), onClick = function()
  alle(function(z) if #z.wagons > 0 then leitstelle.setTimetable(z.id, fahrplan) else leitstelle.shuttle(z.id, 5) end end)
end}
app:button{x = 4 + b, y = 11, w = b, h = 3, text = tr("Anhalten"), onClick = function() alle(function(z) leitstelle.stop(z.id) end) end}
app:on("train_arrived", function(zug, bahnhof) print(zug .. " -> " .. bahnhof) zeige() end)
app:every(1, function()
  pipe.move(entlader, belader, "*", 64)
  zeige()
end)
zeige()
app:run()
