-- Server im Rechenzentrum: rechnet zufällige Aufgaben, damit Strom und Kühlung etwas zu tun haben.
-- Aufruf: arbeiter [nummer]. Der Leitstand (Programm rechenzentrum) schickt pause, normal oder voll.
local tr = os.translate
local nummer = tonumber((...)) or os.getComputerID()
os.setComputerLabel("Server " .. nummer)
math.randomseed(os.getComputerID() * 7919 + math.floor(os.clock() * 1000))

local aufgaben = {
  {name = tr("Primzahlen"), tu = function()
    local n, bis = 0, math.random(3000, 6000)
    for i = 2, bis do
      local prim = true
      for t = 2, math.floor(math.sqrt(i)) do if i % t == 0 then prim = false break end end
      if prim then n = n + 1 end
    end
    return n
  end},
  {name = tr("Sortieren"), tu = function()
    local t = {}
    for i = 1, 1500 do t[i] = math.random(1, 100000) end
    table.sort(t)
    return t[1]
  end},
  {name = tr("Apfelmännchen"), tu = function()
    local sum = 0
    for _ = 1, 300 do
      local a, b, x, y = math.random() * 3 - 2, math.random() * 2 - 1, 0, 0
      for i = 1, 60 do
        x, y = x * x - y * y + a, 2 * x * y + b
        if x * x + y * y > 4 then sum = sum + i break end
      end
    end
    return sum
  end},
  {name = tr("Prüfsummen"), tu = function()
    local s = 0
    for i = 1, 9000 do s = (s * 31 + i) % 1000003 end
    return s
  end},
}

local modus, heiss, zuletzt = "normal", false, ""
while true do
  local temp = hw.getTemperature()
  -- Notbremse: zu heiß heißt Pause, bis die Kühlung wieder nachkommt
  if temp > 85 then heiss = true elseif temp < 60 then heiss = false end
  local ruht = modus == "pause" or heiss
  local name = heiss and tr("zu heiß, Pause") or tr("Pause")
  if not ruht then
    local a = aufgaben[math.random(#aufgaben)]
    name = a.name
    local ende = os.clock() + math.random(1, 3)
    repeat a.tu() until os.clock() >= ende
  end
  if name ~= zuletzt then print(name) zuletzt = name end
  local ziel = network.lookup("leitstand")
  if ziel then
    network.send(ziel, {nr = nummer, last = hw.getCpuUsage() / 100, strom = hw.getEnergyUsage(), temp = hw.getTemperature(),
      ruht = ruht, kuehlung = network.getCooling()}, "rz")
  end
  local wartet = ruht and 2 or modus == "voll" and 0.05 or math.random(2, 20) / 10
  local _, befehl = network.receive("rz_befehl", wartet)
  if befehl then modus = befehl end
end
