-- Zeigt, was die Grafikkarte kann. Aufruf: grafik [seite]   (z. B. "grafik right" für einen Monitor)
local tr = os.translate
local side = ...
local tier = gpu.getTier()
if tier == 0 then
  printError(tr("Keine Grafikkarte eingebaut."))
  print(tr("Schleichen + Rechtsklick auf den Computer und eine GPU in den GPU-Slot legen."))
  return
end

local out = term
if side then
  if peripheral.getType(side) ~= "monitor" then printError(tr("Kein Monitor an ") .. side) return end
  out = peripheral.wrap(side)
  gpu.bind(side)
end

local w, h = gpu.getResolution()
local cw, ch = gpu.getCellSize()
out.setBackgroundColor(colors.black)
out.clear()
gpu.clear()

-- Rahmen und Farbleiste mit den 16 Grundfarben
gpu.drawRect(1, 1, w, h, colors.lightBlue)
local band = math.max(1, math.floor((w - 4) / 16))
for i = 0, 15 do
  gpu.fillRect(3 + i * band, 3, band, math.max(2, math.floor(h / 8)), 2 ^ i)
end

-- Kreise und Linien
local cy = math.floor(h * 0.55)
local r = math.max(2, math.floor(math.min(w, h) / 6))
gpu.drawCircle(math.floor(w * 0.2), cy, r, colors.orange, true)
gpu.drawCircle(math.floor(w * 0.2), cy, r + 2, colors.yellow)
for i = 0, 8 do
  gpu.drawLine(math.floor(w * 0.4), h - 3, math.floor(w * 0.4) + i * math.floor(w / 40), cy - r, colors.lime)
end

-- Ab Stufe 3: Farbverlauf aus der 256er-Palette
if tier >= 3 then
  local x0, y0 = math.floor(w * 0.62), cy - r
  for i = 0, 35 do
    local c = gpu.color(16 + i * 6)
    gpu.fillRect(x0 + (i % 6) * 6, y0 + math.floor(i / 6) * 5, 6, 5, c)
  end
elseif tier >= 2 then
  -- Ab Stufe 2: eigene Farbe in der Palette
  gpu.setPaletteColor(colors.pink, 255, 120, 30)
  gpu.fillRect(math.floor(w * 0.62), cy - r, math.floor(w / 4), r * 2, colors.pink)
end

-- Text über der Grafik
out.setTextColor(colors.white)
out.setCursorPos(2, math.floor(h / ch) - 1)
out.write((tr("GPU Stufe %d · %dx%d Pixel (%dx%d pro Zeichen)")):format(tier, w, h, cw, ch))

if side then
  gpu.bind()
  print(tr("Demo läuft auf dem Monitor ") .. side .. tr(". Taste drücken zum Löschen."))
else
  out.setCursorPos(2, math.floor(h / ch))
  out.write(tr("Taste drücken zum Beenden"))
end
os.pullEvent("key")
if side then gpu.bind(side) end
gpu.clear()
gpu.resetPalette()
if side then gpu.bind() out.clear() end
term.setCursorPos(1, 1)
term.clear()
