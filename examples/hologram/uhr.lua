-- Uhr als Hologramm: Minecraft-Zeit mit Zeigern. Strg+T beendet. / Clock: Minecraft time with hands. Ctrl+T stops it.
local h = assert(peripheral.find("hologram"), "Kein Hologramm-Tisch oder -Beamer / no hologram table or projector")
local Y = 7

local function point(turn, r)   -- 0 = oben / top
  local a = math.pi * 2 * turn
  return math.sin(a) * r, Y + math.cos(a) * r
end

h.hold()
h.clear()
h.setSpin(15)
for i = 0, 59 do
  local x1, y1 = point(i / 60, i % 5 == 0 and 5.2 or 5.8)
  local x2, y2 = point(i / 60, 6.3)
  h.line(x1, y1, 0, x2, y2, 0, i % 15 == 0 and 0xFFFFFF or 0x3B6CFF)
end
local label = h.text(0, 15, 0, "", 0xFFD271, 2)
local hands = {}
while true do
  local now = os.time()
  h.hold()
  for _, id in ipairs(hands) do h.remove(id) end
  local hx, hy = point(now / 12, 3.2)
  local mx, my = point(now % 1, 5)
  hands = {h.line(0, Y, 0, hx, hy, 0, 0xB266E5), h.line(0, Y, 0, mx, my, 0, 0x59D9FF)}
  h.setText(label, textutils.formatTime(now, true))
  h.show()
  sleep(0.5)
end
