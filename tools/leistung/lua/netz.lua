-- Ruft fünfmal je Sekunde ins Netzwerkkabel und zählt, was von den anderen ankommt
local n = 0
parallel.waitForAll(function()
  while true do network.broadcast({von = os.getComputerID(), zeit = os.clock()}, "last") sleep(0.2) end
end, function()
  while true do
    network.receive("last")
    n = n + 1
    if n % 100 == 0 then print(n .. " Nachrichten") end
  end
end)
