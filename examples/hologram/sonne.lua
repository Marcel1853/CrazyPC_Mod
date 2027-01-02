-- Sonnensystem als Hologramm. Strg+T beendet. / Solar system as a hologram. Ctrl+T stops it.
local h = assert(peripheral.find("hologram"), "Kein Hologramm-Tisch oder -Beamer / no hologram table or projector")
local PLANETS = {   -- Abstand, Größe, Tempo, Farbe / distance, size, speed, color
  {2.6, 0.35, 1.6, 0xB8A58C}, {3.7, 0.5, 1.2, 0xE8C27A}, {4.9, 0.55, 1, 0x4C9BFF}, {6, 0.45, 0.8, 0xE0603A}, {7.3, 0.9, 0.45, 0xD9B48A},
}

h.hold()
h.clear()
h.setSpin(6)
h.ball(0, 8, 0, 1.6, 0xFFC233, true)
for _, p in ipairs(PLANETS) do
  for i = 0, 23 do   -- Bahn / orbit
    local a, b = math.pi * i / 12, math.pi * (i + 1) / 12
    if i % 2 == 0 then h.line(math.cos(a) * p[1], 8, math.sin(a) * p[1], math.cos(b) * p[1], 8, math.sin(b) * p[1], 0x2A4A78) end
  end
  p.id = h.ball(p[1], 8, 0, p[2], p[4], true)
end
local moon = h.ball(0, 8, 0, 0.18, 0xE8E8E8, true)
h.show()

while true do
  local t = os.clock()
  h.hold()
  for i, p in ipairs(PLANETS) do
    local a = t * p[3] + i * 2
    local x, z = math.cos(a) * p[1], math.sin(a) * p[1]
    h.move(p.id, x, 8, z)
    if i == 3 then h.move(moon, x + math.cos(t * 5), 8.3, z + math.sin(t * 5)) end
  end
  h.show()
  sleep(0.05)
end
