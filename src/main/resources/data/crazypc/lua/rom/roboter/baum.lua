-- Baumfarm: pflanzt vor sich einen Setzling, wartet, fällt den Baum und legt alles in die Kiste.
-- Aufbau: Kiste, davor der Roboter mit dem Rücken zur Kiste, davor ein Block Erde. Setzlinge in ein Fach, Axt links oder rechts.
local pause = 10   -- Sekunden zwischen zwei Blicken

local tr = os.translate

local function stamm(richtung)
  local b = robot.inspect(richtung)
  return b and (b.name:find("_log") or b.name:find("_stem")) and true or false
end

local function setzling(item)
  return item and (item.name:find("_sapling") or item.name:find("propagule") or item.name:find("_fungus"))
end

local function faellen()
  if not robot.dig() or not robot.forward() then return false end
  local hoch = 0
  while stamm("up") and robot.dig("up") and robot.up() do hoch = hoch + 1 end
  robot.collect()
  while hoch > 0 do
    if robot.down() then hoch = hoch - 1 else sleep(1) end
  end
  while not robot.back() do sleep(1) end
  return true
end

local function pflanzen()
  for i = 1, 16 do
    if setzling(robot.getItem(i)) then
      robot.select(i)
      return robot.place()
    end
  end
  return false, tr("Keine Setzlinge mehr")
end

local function ausladen()
  for i = 1, 16 do
    local item = robot.getItem(i)
    if item and not setzling(item) then
      robot.select(i)
      robot.put("back")
    end
  end
end

local baeume, gemeldet = 0, nil
while true do
  if stamm("front") and faellen() then
    baeume = baeume + 1
    print(tr("Bäume gefällt: ") .. baeume)
    ausladen()
  end
  if robot.isFree("front") then
    local ok, grund = pflanzen()
    if not ok and grund ~= gemeldet then print(grund) end
    gemeldet = not ok and grund or nil
  end
  robot.collect()
  sleep(pause)
end
