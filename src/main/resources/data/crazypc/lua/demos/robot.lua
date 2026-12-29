-- Rundgang: Der Roboter fährt am Zaun entlang. Steht jemand im Weg, wartet er und fährt dann weiter.
local tr = os.translate
local runde = 0
print(tr("Rundgang gestartet"))
while true do
  local ok, grund = robot.forward()
  if ok then
    robot.face("auto")
  elseif robot.inspect() then
    robot.turnRight()          -- ein Block: hier geht es um die Ecke
    runde = runde + 1
    if runde % 4 == 0 then print(tr("Runde ") .. runde // 4) end
  else
    robot.face("tired")        -- jemand steht im Weg oder der Akku ist leer
    print(grund or tr("Es geht nicht weiter"))
    sleep(1)
  end
  sleep(0.3)
end
