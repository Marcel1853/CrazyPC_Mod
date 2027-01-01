-- Fahrscheine: links der Automat, rechts die Schranke. VIP-Fahrscheine lässt sie nicht durch.
local tr = os.translate
local a, s = peripheral.find("ticket_machine"), peripheral.find("ticket_gate")
while not a or not s do sleep(1) a, s = peripheral.find("ticket_machine"), peripheral.find("ticket_gate") end
a.setTicket(tr("Rundgang"), tr("Ausstellung"))
a.setTicket(tr("Ganzer Tag"), tr("Ausstellung"), nil, 1, true)
a.setTicket("VIP", "VIP", "minecraft:emerald", 3)
s.setAreas(tr("Ausstellung"))
while true do
  local _, ok, wer, name, _, grund = os.pullEvent("ticket_gate")
  print(wer, ok and "+" or "-", name, grund)
end
