-- Bewegte Grafik auf dem Bildschirm, 20 Bilder je Sekunde
sleep(1)
gpu.bind("top")
local w, h = gpu.getResolution()
local i = 0
while true do
  i = i + 5
  gpu.clear(colors.black)
  for k = 1, 8 do gpu.fillRect((i * k) % w + 1, (i + k * 23) % h + 1, 20, 14, 2 ^ k) end
  gpu.drawCircle(w // 2, h // 2, i % math.max(4, h // 2), colors.red)
  sleep(0.05)
end
