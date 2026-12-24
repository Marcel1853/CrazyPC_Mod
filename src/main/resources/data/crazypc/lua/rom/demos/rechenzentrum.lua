-- Leitstand im Rechenzentrum: zeigt Last, Strom, Temperatur und Kühlung aller Server und gibt ihnen Befehle.
local tr = os.translate
local ui = require("ui")
os.setComputerLabel("leitstand")          -- unter diesem Namen finden ihn die Server
local mon = peripheral.wrap("top")
for scale = 3, 0.5, -0.5 do
  mon.setTextScale(scale)
  local w, h = mon.getSize()
  if w >= 40 and h >= 17 then break end
end
local app = ui.new("top")
local W, H = app.w, app.h
local server = {}

app:label{x = 2, y = 2, w = W - 2, text = tr("Rechenzentrum"), align = "center"}
local last = app:label{x = 3, y = 4, w = W - 4, text = tr("Warte auf die Server ...")}
local lastbalken = app:progress{x = 3, y = 5, w = W - 4, value = 0}
local strom = app:label{x = 3, y = 7, w = W - 4, text = ""}
local strombalken = app:progress{x = 3, y = 8, w = W - 4, value = 0}
local temp = app:label{x = 3, y = 10, w = W - 4, text = ""}
local wasser = app:label{x = 3, y = 11, w = W - 4, text = ""}

local function speicher()
  local voll, platz = 0, 0
  for _, name in ipairs(peripheral.getNames()) do
    if peripheral.hasType(name, "energy_storage") then
      local c = peripheral.call(name, "getEnergyCapacity")
      if c > platz then voll, platz = peripheral.call(name, "getEnergy"), c end
    end
  end
  return platz > 0 and voll / platz or 0
end

local function zeige()
  local n, cpu, fe, summe, max, wer, pumpen, radiatoren = 0, 0, 0, 0, -1, 0, 0, 0
  for nr, s in pairs(server) do
    if os.clock() - s.zeit > 15 then server[nr] = nil
    else
      n, cpu, fe, summe = n + 1, cpu + s.last, fe + s.strom, summe + s.temp
      if s.temp > max then max, wer = s.temp, nr end
      if s.kuehlung then pumpen, radiatoren = s.kuehlung.runningPumps, s.kuehlung.radiators end
    end
  end
  if n == 0 then return end
  local r = math.floor
  last:set{text = r(n) .. tr(" Server, Auslastung ") .. r(cpu / n * 100) .. " %"}
  lastbalken:set{value = cpu / n}
  local voll = speicher()
  strom:set{text = r(fe) .. tr(" FE/t, Powercells ") .. r(voll * 100) .. " %"}
  strombalken:set{value = voll}
  temp:set{text = tr("Im Schnitt ") .. r(summe / n) .. tr(" °C, höchstens ") .. r(max) .. tr(" °C (Server ") .. r(wer) .. ")"}
  wasser:set{text = r(pumpen) .. tr(" Pumpen laufen, ") .. r(radiatoren) .. tr(" Radiatoren")}
end

local b = math.floor((W - 6) / 3)
for i, k in ipairs({{"pause", tr("Pause")}, {"normal", tr("Normal")}, {"voll", tr("Volllast")}}) do
  app:button{x = 3 + (i - 1) * (b + 1), y = 13, w = b, h = 3, text = k[2], onClick = function()
    network.broadcast(k[1], "rz_befehl")
    print(tr("Befehl an alle Server: ") .. k[2])
  end}
end
app:on("network_message", function(_, m, protokoll)
  if protokoll ~= "rz" or type(m) ~= "table" then return end
  m.zeit = os.clock()
  server[m.nr] = m
end)
app:every(1, zeige)
app:run()
