-- Flattervogel: Monitor antippen, klicken oder Leertaste = flattern. Weiche den Rohren aus!
-- Läuft auf dem Monitor über dem Computer, ohne Monitor auf dem eigenen Bildschirm. Braucht eine Grafikkarte.
local tr = os.translate
if gpu.getTier() == 0 then print(tr("Braucht eine Grafikkarte.")) return end
local mon = peripheral.getType("top") == "monitor" and peripheral.wrap("top")
local out = mon or term
if mon then mon.setTextScale(1) gpu.bind("top") end
local W, H = gpu.getResolution()
local TW, TH = out.getSize()
local box = peripheral.find("speaker")

-- Zum Ausprobieren: Diese Werte darfst du ändern
local SCHWERKRAFT = H * 0.0040
local SPRUNG      = H * 0.0290
local LUECKE      = math.floor(H * 0.40)
local TEMPO       = 2
local ABSTAND     = math.floor(W * 0.46)

local HIMMEL, ROHR, RAND = colors.lightBlue, colors.lime, colors.green
local BODEN = H - 11
local BREIT = 18
local VOGEL = {
  "   44444    ",
  "  4444400f  ",
  " 44444400f1 ",
  "0004444441111",
  "00004444111 ",
  " 000444444  ",
  "  4444444   ",
  "    444     ",
}
local BW, BH = 13, #VOGEL
local bx = math.floor(W * 0.25)

local rekord, meister = 0, ""
if fs.exists("/rekord.txt") then
  local f = fs.open("/rekord.txt", "r")
  rekord, meister = tonumber(f.readLine()) or 0, f.readLine() or ""
  f.close()
end

local zustand, y, v, rohre, punkte, spieler, pause, lauf = "start", 0, 0, {}, 0, nil, 0, 0

local function text(zeile, s, farbe)
  out.setBackgroundColor(colors.black)
  out.setTextColor(farbe or colors.white)
  out.setCursorPos(math.max(1, math.floor((TW - unicode.len(s)) / 2) + 1), zeile)
  out.write(s)
end
local function leer(von, bis)
  out.setBackgroundColor(colors.black)
  for z = von, bis do out.setCursorPos(1, z) out.clearLine() end
end
local function ton(art, note) if box then pcall(box.playNote, art, 0.6, note) end end

-- Rohr zeichnen, aber nur den Streifen von x0 bis x1
local function rohrTeil(r, x0, x1)
  local function stueck(x, b, oben, hoch, farbe)
    local a, e = math.max(x, x0, 1), math.min(x + b - 1, x1, W)
    if e >= a and hoch > 0 then gpu.fillRect(a, oben, e - a + 1, hoch, farbe) end
  end
  local u = r.oben + LUECKE
  for _, t in ipairs({{1, r.oben}, {u + 1, BODEN - u - 1}}) do
    stueck(r.x, BREIT, t[1], t[2], ROHR)
    stueck(r.x, 2, t[1], t[2], RAND)
    stueck(r.x + BREIT - 4, 4, t[1], t[2], RAND)
  end
  stueck(r.x, BREIT, math.max(1, r.oben - 4), 5, RAND)
  stueck(r.x, BREIT, u + 1, 5, RAND)
end
local function boden()
  gpu.fillRect(1, BODEN, W, 3, colors.green)
  gpu.fillRect(1, BODEN + 3, W, H - BODEN - 2, colors.brown)
  for x = -(lauf % 12), W, 12 do
    if x >= 1 then gpu.fillRect(x, BODEN + 4, math.min(6, W - x + 1), 2, colors.orange) end
  end
end
local function vogel() gpu.drawImage(bx, math.floor(y), VOGEL) end

local function rohrNeu(x)
  local rand = math.floor(H * 0.1)
  rohre[#rohre + 1] = {x = x, oben = math.random(rand, BODEN - LUECKE - rand)}
end
local function neu()
  zustand, y, v, rohre, punkte, lauf = "start", H * 0.4, 0, {}, 0, 0
  gpu.clear(HIMMEL)
  for _, w in ipairs({{0.12, 0.2}, {0.5, 0.27}, {0.8, 0.18}}) do   -- Wolken, solange das Spiel wartet
    local x, h = math.floor(W * w[1]), math.floor(H * w[2])
    gpu.drawCircle(x, h, 6, colors.white, true) gpu.drawCircle(x + 8, h - 2, 8, colors.white, true) gpu.drawCircle(x + 17, h, 6, colors.white, true)
  end
  boden() vogel()
  leer(1, TH)
  text(2, tr("FLATTERVOGEL"), colors.red)
  text(TH - 5, tr("Tippen zum Flattern"), colors.black)
  if rekord > 0 then text(TH - 4, tr("Rekord: ") .. rekord .. " (" .. meister .. ")", colors.black) end
end
local function start()
  zustand = "spiel"
  leer(1, TH)
  gpu.fillRect(1, 1, W, BODEN - 1, HIMMEL)
  rohrNeu(W + 1)
  text(2, "0", colors.black)
end
local function ende()
  zustand, pause = "ende", 14
  if box then pcall(box.playNote, "bass", 1, 4) end
  local cw, ch = gpu.getCellSize()
  gpu.fillRect(math.floor(W / 2) - 15 * cw, 2 * ch, 30 * cw, 8 * ch, colors.white)
  if punkte > rekord then
    rekord, meister = punkte, spieler or "?"
    local f = fs.open("/rekord.txt", "w") f.write(rekord .. "\n" .. meister) f.close()
    text(5, tr("Neuer Rekord!"), colors.purple)
  end
  text(4, tr("Vorbei! Punkte: ") .. punkte, colors.red)
  text(7, tr("Rekord: ") .. rekord .. " (" .. meister .. ")", colors.black)
  text(9, tr("Tippen: noch einmal"), colors.black)
end

local function flattern(wer)
  if zustand == "ende" then
    if pause <= 0 then neu() end
    return
  end
  spieler = wer or spieler
  if zustand == "start" then start() end
  v = -SPRUNG
  ton("hat", 14)
end

local function schritt()
  if zustand == "ende" then pause = pause - 1 return end
  if zustand == "start" then return end
  -- Vogel wegwischen
  local alt = math.floor(y)
  gpu.fillRect(bx, math.max(1, alt), BW, math.min(BH, BODEN - alt), HIMMEL)
  -- Rohre wandern: hinten wegwischen, vorne neu malen
  for i = #rohre, 1, -1 do
    local r = rohre[i]
    r.x = r.x - TEMPO
    local a = math.max(1, r.x + BREIT)
    if r.x + BREIT + TEMPO - 1 >= 1 and a <= W then gpu.fillRect(a, 1, math.min(TEMPO, W - a + 1), BODEN - 1, HIMMEL) end
    if r.x + BREIT < 1 then table.remove(rohre, i) else rohrTeil(r, r.x, r.x + BREIT - 1) end
    if not r.durch and r.x + BREIT < bx then
      r.durch, punkte = true, punkte + 1
      text(2, tostring(punkte), colors.black)
      ton("bell", math.min(24, 8 + punkte))
    end
  end
  if rohre[#rohre].x < W - ABSTAND then rohrNeu(W + 1) end
  lauf = lauf + TEMPO
  boden()
  -- Fliegen und Zusammenstoß; die Ränder des Vogels zählen nicht
  v = v + SCHWERKRAFT
  y = math.max(1, y + v)
  local tot = y + BH >= BODEN
  if tot then y = BODEN - BH end
  for _, r in ipairs(rohre) do
    if r.x < bx + BW - 2 and r.x + BREIT > bx + 2 and (y + 1 < r.oben or y + BH - 1 > r.oben + LUECKE) then tot = true end
  end
  vogel()
  if tot then ende() end
end

math.randomseed(os.epoch and os.epoch() or math.floor(os.clock() * 1000))
neu()
local uhr = os.startTimer(0.05)
while true do
  local e = {os.pullEvent()}
  if e[1] == "timer" and e[2] == uhr then
    uhr = os.startTimer(0.05)
    schritt()
  elseif e[1] == "monitor_touch" or e[1] == "mouse_click" then flattern(e[7])
  elseif e[1] == "char" and e[2] == " " then flattern(tr("Tastatur"))
  elseif e[1] == "monitor_resize" then os.reboot() end
end
