-- Gräbt einen Gang, 1 breit und 2 hoch, kommt zurück und leert sich in die Kiste.
-- Aufbau: Kiste, davor der Roboter mit dem Rücken zur Kiste, Spitzhacke links oder rechts.
local laenge = 16

local tr = os.translate
local weit = 0

local function frei(richtung)
  for _ = 1, 20 do
    if robot.isFree(richtung) then return true end
    local ok, grund = robot.dig(richtung)   -- Kies fällt nach, darum mehrmals
    if not ok then
      if not robot.inspect(richtung) then sleep(1)   -- da steht jemand
      else return false, grund end
    end
  end
  return false, tr("Der Weg bleibt versperrt")
end

local function genug()
  local s = robot.getStatus()
  if s.usedSlots >= 15 then return false, tr("Die Fächer sind voll") end
  if s.energy < (weit + 5) * 60 + 2000 then return false, tr("Der Strom reicht nur noch für den Rückweg") end
  return true
end

for _ = 1, laenge do
  local ok, grund = genug()
  if ok then ok, grund = frei("front") end
  if ok then ok, grund = robot.forward() end
  if not ok then print(grund) break end
  weit = weit + 1
  if robot.inspect("up") then robot.dig("up") end
end
print(tr("Gegraben: ") .. weit)

robot.turnRight()
robot.turnRight()
while weit > 0 do
  robot.collect()   -- nachgerutschter Kies liegt am Boden
  if robot.forward() then weit = weit - 1
  elseif not frei("front") then sleep(2) end
end
for i = 1, 16 do
  robot.select(i)
  if robot.getItem() then
    local ok, grund = robot.put("front")
    if not ok then print(grund) break end
  end
end
robot.select(1)
robot.turnRight()
robot.turnRight()
