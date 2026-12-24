local tr = os.translate
local cmd, side, value = ...
if cmd == "probe" or cmd == nil then
  for _, s in ipairs(redstone.getSides()) do
    print(string.format(tr("%-7s Eingang %2d  Ausgang %2d"), s, redstone.getAnalogInput(s), redstone.getAnalogOutput(s)))
  end
elseif cmd == "set" and side then
  local v = tonumber(value)
  if v then redstone.setAnalogOutput(side, v) else redstone.setOutput(side, value ~= "false" and value ~= "off") end
elseif cmd == "pulse" and side then
  local n = tonumber(value) or 1
  for _ = 1, n do redstone.setOutput(side, true); sleep(0.5); redstone.setOutput(side, false); sleep(0.5) end
else
  print(tr("Benutzung: redstone [probe | set <seite> <wert> | pulse <seite> <anzahl>]"))
end
