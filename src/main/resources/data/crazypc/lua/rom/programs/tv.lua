-- Fernsehen über Funk: einfaches Grundgerüst zum Umbauen.
-- Senden:    tv senden <frequenz> [datei]    Empfangen: tv <frequenz> [monitor]
-- Filmdatei: Textdatei mit Bildzeilen (jedes Zeichen 0-f = eine Farbe), Leerzeile = nächstes Bild.
-- Ton dazu: vorher 'musik senden <frequenz>' und 'musik <datei>', beim Empfänger 'musik empfang <frequenz>'.
local tr = os.translate

local mode, arg2, arg3 = ...
local sending = mode == "senden" or mode == "send"
local freq = tonumber(sending and arg2 or mode)
if not freq or freq < 1 or freq > 99 then
  print(tr("tv senden <frequenz 1-99> [datei]"))
  print(tr("tv <frequenz 1-99> [monitor]"))
  return
end

-- Eingebauter Testfilm: Farbbalken mit springendem Ball
local W, H = 48, 27
local function testFrame(n)
  local bx, by = 4 + math.abs(n * 2 % 80 - 40), 5 + math.abs(n % 34 - 17)
  local rows = {}
  for y = 1, H do
    local row = {}
    for x = 1, W do
      local dx, dy = x - bx, y - by
      if dx * dx + dy * dy <= 12 then row[x] = "0"
      elseif y > H - 4 then row[x] = "f"
      else row[x] = ("%x"):format(1 + (x - 1) * 12 // W) end
    end
    rows[y] = table.concat(row)
  end
  return rows
end

local function loadFilm(path)
  local f = fs.open(path, "r")
  if not f then return nil end
  local frames, rows = {}, {}
  while true do
    local line = f.readLine()
    if line and line ~= "" then
      rows[#rows + 1] = line
    else
      if #rows > 0 then frames[#frames + 1] = rows rows = {} end
      if not line then break end
    end
  end
  f.close()
  return #frames > 0 and frames or nil
end

if sending then
  local film
  if arg3 then
    film = loadFilm(shell.resolve(arg3))
    if not film then printError(tr("Kein Film in ") .. arg3) return end
  end
  print(tr("Sende Bilder auf FM ") .. freq .. " (" .. broadcast.getBandwidth() .. tr(" Bytes/s). Strg+T beendet."))
  local _, line = term.getCursorPos()
  local n, start = 0, os.clock()
  while true do
    local ok, err = broadcast.send(freq, {bild = film and film[n % #film + 1] or testFrame(n)})
    if not ok then printError(err) return end
    n = n + 1
    if n % 10 == 0 then
      term.setCursorPos(1, line)
      term.clearLine()
      write((tr("%d Bilder, %.1f pro Sekunde")):format(n, n / math.max(0.05, os.clock() - start)))
    end
    sleep(0.05)
  end
end

if gpu.getTier() == 0 then printError(tr("Zum Anzeigen fehlt eine Grafikkarte.")) return end
if not broadcast.open(freq) then printError(tr("Kein Funkgerät mit Strom angeschlossen")) return end
local out = term
if arg2 then
  gpu.bind(arg2)
  out = peripheral.wrap(arg2)
end
out.setBackgroundColor(colors.black)
out.clear()
gpu.clear(colors.black)
local w, h = gpu.getResolution()
local _, rows = out.getSize()
local lastSize

local function status(text)
  out.setCursorPos(1, rows)
  out.clearLine()
  out.write(text)
end

status("FM " .. freq .. tr(": warte auf Bild ... (Q = Ende)"))
local timer = os.startTimer(3)
while true do
  local ev, a, data, quality = os.pullEvent()
  if ev == "key" and a == keys.q then break end
  if ev == "timer" and a == timer then
    status("FM " .. freq .. tr(": kein Signal (Q = Ende)"))
  elseif ev == "broadcast_message" and a == freq and type(data) == "table" and type(data.bild) == "table" and data.bild[1] then
    os.cancelTimer(timer)
    timer = os.startTimer(3)
    local img = data.bild
    local iw, ih = #img[1], #img
    local scale = math.max(1, math.floor(math.min(w / iw, h * (rows - 1) / rows / ih)))
    if lastSize ~= iw .. "x" .. ih then gpu.clear(colors.black) lastSize = iw .. "x" .. ih end
    gpu.drawImage((w - iw * scale) // 2 + 1, 1, img, scale)
    status((tr("FM %d  Signal %d %%  (Q = Ende)")):format(freq, quality * 100))
  end
end
broadcast.close(freq)
gpu.clear()
if arg2 then gpu.bind() end
out.clear()
out.setCursorPos(1, 1)
