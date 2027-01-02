-- Hologramme der Ausstellung: sonne, uhr, haus oder werte, zum Beispiel: hologramm uhr
local tr = os.translate
local was = ... or "sonne"
local h = peripheral.find("hologram")
while not h do sleep(1) h = peripheral.find("hologram") end
local sin, cos, pi = math.sin, math.cos, math.pi

local function sonne()
  local planeten = {{2.6, 0.35, 1.6, 0xB8A58C}, {3.7, 0.5, 1.2, 0xE8C27A}, {4.9, 0.55, 1, 0x4C9BFF}, {6, 0.45, 0.8, 0xE0603A}, {7.3, 0.9, 0.45, 0xD9B48A}}
  h.setSpin(6)
  h.ball(0, 8, 0, 1.6, 0xFFC233, true)
  for _, p in ipairs(planeten) do
    for i = 0, 22, 2 do
      local a, b = pi * i / 12, pi * (i + 1) / 12
      h.line(cos(a) * p[1], 8, sin(a) * p[1], cos(b) * p[1], 8, sin(b) * p[1], 0x2A4A78)
    end
    p.id = h.ball(p[1], 8, 0, p[2], p[4], true)
  end
  return 0.05, function(t)
    for i, p in ipairs(planeten) do h.move(p.id, cos(t * p[3] + i * 2) * p[1], 8, sin(t * p[3] + i * 2) * p[1]) end
  end
end

local function uhr()
  local function punkt(teil, r) return sin(2 * pi * teil) * r, 7 + cos(2 * pi * teil) * r end
  h.setSpin(15)
  for i = 0, 59 do
    local x1, y1 = punkt(i / 60, i % 5 == 0 and 5.2 or 5.8)
    local x2, y2 = punkt(i / 60, 6.3)
    h.line(x1, y1, 0, x2, y2, 0, i % 15 == 0 and 0xFFFFFF or 0x3B6CFF)
  end
  local text, zeiger = h.text(0, 15, 0, "", 0xFFD271, 2), {}
  return 0.5, function()
    local jetzt = os.time()
    for _, id in ipairs(zeiger) do h.remove(id) end
    local x1, y1 = punkt(jetzt / 12, 3.2)
    local x2, y2 = punkt(jetzt % 1, 5)
    zeiger = {h.line(0, 7, 0, x1, y1, 0, 0xB266E5), h.line(0, 7, 0, x2, y2, 0, 0x59D9FF)}
    h.setText(text, textutils.formatTime(jetzt, true))
  end
end

local function haus()
  local function block(x, y, z, name) h.block(x * 2.4, y * 2.4 + 1.2, z * 2.4, "minecraft:" .. name, 2.4) end
  h.setSpin(25)
  for x = -2, 2 do for z = -2, 2 do
    block(x, 0, z, "grass_block")
    if math.abs(x) < 2 and math.abs(z) < 2 then
      if x ~= 0 or z ~= 0 then
        block(x, 1, z, (x ~= 0 and z ~= 0) and "oak_log" or "glass")
        block(x, 2, z, (x ~= 0 and z ~= 0) and "oak_log" or "oak_planks")
      end
      block(x, 3, z, "bricks")
    end
  end end
  block(0, 4, 0, "bricks")
  return 60, function() end
end

local function werte()
  local saeulen = {
    {"CPU", 0x57C26A, function() return hw.getCpuUsage(), 100, "%" end},
    {"RAM", 0xB48CFF, function() return hw.getRamUsage(), 100, "%" end},
    {"°C", 0xF2A65A, function() return hw.getTemperature(), hw.getMaxTemperature(), "°" end},
  }
  h.setSpin(0)
  return 1, function()
    h.clear()
    h.box(0, 0.1, 0, 15, 0.2, 5, 0x3B6CFF)
    for i, s in ipairs(saeulen) do
      local wert, hoechstens, einheit = s[3]()
      local x, hoch = (i - 2) * 5, math.max(0.2, math.min(1, wert / hoechstens) * 9)
      h.box(x, hoch / 2 + 0.2, 0, 3, hoch, 3, s[2], true)
      h.text(x, hoch + 1.7, 0, math.floor(wert + 0.5) .. einheit, 0xFFFFFF, 1.8)
      h.text(x, 13.5, 0, s[1], s[2], 1.8)
    end
  end
end

h.hold()
h.clear()
local pause, schritt = (({sonne = sonne, uhr = uhr, haus = haus, werte = werte})[was] or sonne)()
print(tr("Hologramm läuft. Strg+T beendet es."))
while true do
  h.hold()
  schritt(os.clock())
  h.show()
  sleep(pause)
end
