-- Setzt rundum Blöcke und baut sie wieder ab
local n = 0
while true do
  local ok, grund = robot.place("front")
  if ok then n = n + 1 else print(grund) sleep(1) end
  robot.dig("front")
  robot.turnRight()
  if n % 20 == 0 then print(n .. " Blöcke, Erze: " .. #(robot.scan(6, "#c:ores") or {})) end
end
