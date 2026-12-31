-- Dauerrechner: Primzahlen ohne Pause
local runde = 0
while true do
  local n = 0
  for i = 2, 4000 do
    local prim = true
    for t = 2, math.floor(math.sqrt(i)) do if i % t == 0 then prim = false break end end
    if prim then n = n + 1 end
  end
  runde = runde + 1
  print(runde .. ": " .. n)
  sleep(0)
end
