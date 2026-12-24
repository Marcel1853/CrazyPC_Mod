-- Diamant-Finder – durchsucht den Boden unter dir mit modernster Technik.
local tr = os.translate
local function color(c) if term.isColor() then term.setTextColor(c) end end

local function center(y, text, c)
  local w = term.getSize()
  term.setCursorPos(1, y)
  term.clearLine()
  term.setCursorPos(math.max(1, (w - #text) // 2 + 1), y)
  color(c or colors.white)
  term.write(text)
end

-- Radarbild mit Grafikkarte: Kreise, laufender Zeiger, zufällige Punkte
local function radar()
  local w, h = gpu.getResolution()
  local _, ch = gpu.getCellSize()
  local cx, cy = w // 2, h // 2
  local r = math.floor(math.min(w, h - 6 * ch) / 2) - 2
  local oldX, oldY
  for i = 0, 120 do
    if oldX then gpu.drawLine(cx, cy, oldX, oldY, colors.black) end
    for ring = 1, 3 do gpu.drawCircle(cx, cy, r * ring // 3, colors.green) end
    local a = i * math.pi / 20
    oldX, oldY = math.floor(cx + math.cos(a) * (r - 2)), math.floor(cy + math.sin(a) * (r - 2))
    gpu.drawLine(cx, cy, oldX, oldY, colors.lime)
    if i % 15 == 7 then
      local b, d = math.random() * 6.28, math.random() * r * 0.8
      gpu.fillRect(math.floor(cx + math.cos(b) * d), math.floor(cy + math.sin(b) * d), 3, 3, colors.cyan)
    end
    sleep(0.05)
  end
end

local function main()
  term.clear()
  center(1, "DIAMANT-FINDER PRO", colors.cyan)
  center(2, tr("Suche läuft, bitte nicht bewegen ..."), colors.lightGray)
  if gpu.getTier() > 0 then radar()
  else
    for i = 1, 24 do
      center(5, tr("Tiefe ") .. i * 5 .. " m " .. ("."):rep(i % 4))
      sleep(0.25)
    end
  end
  center(2, "DIAMANTEN GEFUNDEN!", colors.lime)
  sleep(1.5)
  local _, h = term.getSize()
  center(h - 2, tr("Genaue Position: irgendwo unter dir."))
  sleep(1.5)
  center(h - 1, tr("Entfernung: ein Stück. Richtung: runter."), colors.lightGray)
  sleep(3)
end

local ok, err = pcall(main)
gpu.clear()
color(colors.white)
local _, h = term.getSize()
term.setCursorPos(1, h)
print()
if not ok and not tostring(err):find(tr("Abgebrochen")) then printError(err) end
