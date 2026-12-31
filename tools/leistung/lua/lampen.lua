-- Redstone im schnellen Takt an allen Seiten, dazu Dateien schreiben und lesen
local an, n = false, 0
while true do
  an, n = not an, n + 1
  for _, s in ipairs({"left", "right", "back"}) do redstone.setOutput(s, an) end
  if n % 20 == 0 then
    local f = fs.open("/zaehler.txt", "w") f.write(tostring(n)) f.close()
    f = fs.open("/zaehler.txt", "r") print(f.readAll()) f.close()
  end
  sleep(0.1)
end
