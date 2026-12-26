-- Apfelmännchen: Antippen vergrößert die Stelle, oben links antippen geht zurück an den Anfang. 256 Farben, Grafikkarte Stufe 3.
if peripheral.getType("top") ~= "monitor" or gpu.getTier() == 0 then print(os.translate("Braucht einen Monitor oben auf dem Computer und eine Grafikkarte.")) return end
local mon = peripheral.wrap("top")
mon.setTextScale(1)
gpu.bind("top")
local W, H = gpu.getResolution()
local viele = gpu.getTier() >= 3
if viele then
  for i = 0, 199 do
    local t = i / 200 * 2 * math.pi
    gpu.setPaletteColor(gpu.color(i + 16), math.floor(128 + 127 * math.sin(t)), math.floor(110 + 110 * math.sin(t + 2)), math.floor(140 + 110 * math.sin(t + 4)))
  end
end
local START = {-0.6, 0, 3.0}
local mx, my, breite = table.unpack(START)
local tiefe = 60

local function farbe(n)
  if n >= tiefe then return colors.black end
  return viele and gpu.color(n * 7 % 200 + 16) or 2 ^ (n % 15)
end
local function punkt(cx, cy)
  local x, y, n = 0, 0, 0
  while x * x + y * y < 4 and n < tiefe do
    x, y, n = x * x - y * y + cx, 2 * x * y + cy, n + 1
  end
  return n
end
-- Erst grob, dann fein: So sieht man sofort etwas. Wird unterwegs getippt, bricht das Zeichnen ab
local function male()
  local tipp
  for _, k in ipairs({8, 4, 2}) do
    for y = 1, H, k do
      for x = 1, W, k do
        if k == 8 or (x - 1) % (k * 2) ~= 0 or (y - 1) % (k * 2) ~= 0 then
          local n = punkt(mx + (x - W / 2) / W * breite, my + (y - H / 2) / W * breite)
          gpu.fillRect(x, y, math.min(k, W - x + 1), math.min(k, H - y + 1), farbe(n))
        end
      end
      os.queueEvent("weiter")
      while true do
        local e = {os.pullEvent()}
        if e[1] == "monitor_touch" then tipp = e end
        if e[1] == "weiter" then break end
      end
      if tipp then return tipp end
    end
  end
end
while true do
  local e = male() or {os.pullEvent("monitor_touch")}
  local px, py = e[5], e[6]
  if px < W * 0.12 and py < H * 0.2 or breite < 1e-9 then mx, my, breite, tiefe = START[1], START[2], START[3], 60
  else
    mx, my = mx + (px - W / 2) / W * breite, my + (py - H / 2) / W * breite
    breite, tiefe = breite / 3, math.min(200, tiefe + 15)
  end
end
