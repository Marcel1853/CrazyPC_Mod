-- Drehender Würfel: Antippen links/rechts ändert Tempo und Richtung, oben/unten die Neigung.
local tr = os.translate
if peripheral.getType("top") ~= "monitor" or gpu.getTier() == 0 then print(tr("Braucht einen Monitor oben auf dem Computer und eine Grafikkarte.")) return end
local mon = peripheral.wrap("top")
mon.setTextScale(1)
gpu.bind("top")
local W, H = gpu.getResolution()
local cx, cy, R = W / 2, H / 2, H * 0.27
local P, F = {}, {{1, 2, 4, 3}, {5, 6, 8, 7}, {1, 2, 6, 5}, {3, 4, 8, 7}, {1, 3, 7, 5}, {2, 4, 8, 6}}
for i = 0, 7 do P[i + 1] = {i % 2 * 2 - 1, math.floor(i / 2) % 2 * 2 - 1, math.floor(i / 4) * 2 - 1} end
local FARBE = {colors.red, colors.orange, colors.lime, colors.cyan, colors.blue, colors.purple}
local a, b, da, db = 0.5, 0.4, 0.06, 0.025
mon.clear()   -- Text vom letzten Lauf wegwischen
gpu.clear(colors.black)
for _ = 1, 60 do gpu.setPixel(math.random(W), math.random(H), colors.gray) end
mon.setCursorPos(2, 1) mon.write(tr("Antippen: drehen"))

-- Gefülltes Viereck, Zeile für Zeile
local function flaeche(p, farbe)
  local lo, hi = math.huge, -math.huge
  for i = 1, 4 do lo, hi = math.min(lo, p[i][2]), math.max(hi, p[i][2]) end
  for y = math.ceil(lo), math.floor(hi) do
    local x0, x1 = math.huge, -math.huge
    for i = 1, 4 do
      local q, r = p[i], p[i % 4 + 1]
      if (q[2] <= y) ~= (r[2] <= y) then
        local x = q[1] + (y - q[2]) / (r[2] - q[2]) * (r[1] - q[1])
        x0, x1 = math.min(x0, x), math.max(x1, x)
      end
    end
    if x1 >= x0 then gpu.fillRect(math.floor(x0), y, math.floor(x1) - math.floor(x0) + 1, 1, farbe) end
  end
end
local uhr = os.startTimer(0.1)
while true do
  local e = {os.pullEvent()}
  if e[1] == "monitor_touch" then
    da = da + (e[5] - cx) / W * 0.12
    db = db + (e[6] - cy) / H * 0.12
  elseif e[1] == "timer" and e[2] == uhr then
    uhr = os.startTimer(0.1)
    a, b = a + da, b + db
    local q = {}
    for i, p in ipairs(P) do
      local x, z = p[1] * math.cos(a) - p[3] * math.sin(a), p[1] * math.sin(a) + p[3] * math.cos(a)
      local y = p[2] * math.cos(b) - z * math.sin(b)
      z = p[2] * math.sin(b) + z * math.cos(b)
      local s = 4 / (4 + z) * R
      q[i] = {cx + x * s, cy + y * s, z}
    end
    local g = {}
    for i, f in ipairs(F) do
      local t = 0
      for _, k in ipairs(f) do t = t + q[k][3] end
      g[i] = {t, i}
    end
    table.sort(g, function(m, n) return m[1] > n[1] end)
    local m = math.floor(R * 2.1)
    gpu.fillRect(math.floor(cx) - m, math.max(1, math.floor(cy) - m), 2 * m, math.min(H, 2 * m), colors.black)
    for i = 4, 6 do   -- nur die drei vorderen Seiten sind zu sehen
      local p = {}
      for k, n in ipairs(F[g[i][2]]) do p[k] = q[n] end
      flaeche(p, FARBE[g[i][2]])
    end
  end
end
