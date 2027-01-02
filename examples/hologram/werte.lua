-- Messwerte dieses Computers als Säulen. Strg+T beendet. / Readings of this computer as columns. Ctrl+T stops it.
local h = assert(peripheral.find("hologram"), "Kein Hologramm-Tisch oder -Beamer / no hologram table or projector")
local COLUMNS = {
  {"CPU", 0x57C26A, function() return hw.getCpuUsage(), 100, "%" end},
  {"RAM", 0xB48CFF, function() return hw.getRamUsage(), 100, "%" end},
  {"°C", 0xF2A65A, function() return hw.getTemperature(), hw.getMaxTemperature(), "°" end},
  {"FE/t", 0xFF7B7B, function() return hw.getEnergyUsage(), 200, "" end},
}

h.clear()
h.setSpin(0)   -- steht still, damit man alles lesen kann / stands still so everything stays readable
while true do
  h.hold()
  h.clear()
  h.box(0, 0.1, 0, 15, 0.2, 5, 0x3B6CFF)
  for i, c in ipairs(COLUMNS) do
    local value, max, unit = c[3]()
    local x, tall = (i - 2.5) * 3.8, math.max(0.2, math.min(1, value / max) * 9)
    h.box(x, tall / 2 + 0.2, 0, 2.4, tall, 2.4, c[2], true)
    h.text(x, tall + 1.6, 0, math.floor(value + 0.5) .. unit, 0xFFFFFF, 1.4)
    h.text(x, 13, 0, c[1], c[2], 1.4)
  end
  h.show()
  sleep(1)
end
