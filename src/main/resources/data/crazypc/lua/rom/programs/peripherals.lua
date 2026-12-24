local tr = os.translate
local names = peripheral.getNames()
if #names == 0 then print(tr("Keine Geräte angeschlossen.")) return end
for _, side in ipairs(names) do print(side .. ": " .. peripheral.getType(side)) end
