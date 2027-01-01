-- Öffnet und schließt den Bahnübergang im Wechsel, ändert dabei Preis und Bereich der Fahrscheine
local function geraet(art)
  local g = peripheral.find(art)
  while not g do sleep(1) g = peripheral.find(art) end
  return g
end
local uebergang, automat, schranke = geraet("rail_crossing"), geraet("ticket_machine"), geraet("ticket_gate")
uebergang.setBell(false)
local n = 0
while true do
  n = n + 1
  automat.setTicket("Einzelfahrt", "Zone " .. n % 3, "minecraft:emerald", 1 + n % 5)
  automat.setTicket("Tageskarte", "Zone " .. n % 3, "minecraft:diamond", 1 + n % 3, true)
  schranke.setAreas("Zone " .. n % 3)
  if n % 2 == 0 then uebergang.close() else uebergang.open() end
  sleep(6)
  print(n, uebergang.isDown() and "unten" or "oben")
end
