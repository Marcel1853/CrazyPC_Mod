-- Rundfahrt durch die vier Bahnhöfe des eigenen Ovals
sleep(2)
local runde = 0
while true do
  for i = 1, 4 do
    local da, grund = train.goTo("@OVAL@-" .. i, 100)
    if not da then print(grund) sleep(2) end
    sleep(2)
  end
  runde = runde + 1
  local _, voll = train.getCargo()
  print("Runde " .. runde .. ", Ladung " .. voll .. " %")
end
