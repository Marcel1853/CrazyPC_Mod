-- Musik-Player: einfaches Grundgerüst zum Umbauen.
-- Kopieren mit: cp /rom/programs/musik.lua /meinplayer.lua
-- Tasten: Pfeile = wählen, Enter = spielen, Leertaste = Pause, S = Stopp, Z = Zufall, Q = Ende
--         F = auf einer Frequenz senden, E = eine Frequenz empfangen (beides braucht ein Funkgerät)
-- Ohne Oberfläche: musik <datei>  |  musik stopp  |  musik senden <frequenz>  |  musik empfang <frequenz>
local tr = os.translate

local arg1, arg2 = ...
if music.getTier() == 0 then
  printError(tr("Keine Soundkarte eingebaut (Schleichen + Rechtsklick auf den Computer)."))
  return
end
if arg1 == "stopp" or arg1 == "stop" then music.stop() return end
if arg1 == "send" then arg1 = "senden" elseif arg1 == "receive" then arg1 = "empfang" end
if arg1 == "senden" or arg1 == "empfang" then
  local f = tonumber(arg2)   -- ohne Frequenz: ausschalten
  local ok, err = (arg1 == "senden" and music.broadcast or music.tune)(f)
  if not ok then printError(err) else print(f and tr("Frequenz ") .. f or tr("Aus")) end
  return
end
if arg1 then
  local ok, err = music.play(shell.resolve(arg1))
  if not ok then printError(err) end
  return
end

-- Lieder suchen: Festplatte, Disketten/Sticks und der Musikordner der Welt (/musik)
local songs = {}
local function search(dir, depth)
  for _, name in ipairs(fs.list(dir)) do
    local path = fs.combine(dir, name)
    if fs.isDir(path) then
      if path ~= "rom" and depth < 3 then search(path, depth + 1) end
    elseif music.isMusic(path) then
      songs[#songs + 1] = path
    end
  end
end
search("", 0)
if #songs == 0 then
  print(tr("Keine Lieder gefunden (mp3, ogg, wav)."))
  print(tr("Lege Dateien auf die Festplatte, einen USB-Stick oder in den Musikordner der Welt."))
  return
end

local w, h = term.getSize()
local sel, playing, shuffle, message = 1, nil, false, nil

local function play(n)
  sel = (n - 1) % #songs + 1
  local ok, err = music.play(songs[sel])
  playing, message = ok and sel or nil, err
end

local function nextSong()
  play(shuffle and math.random(#songs) or (playing or sel) + 1)
end

-- Fragt unten nach einer Frequenz; leere Eingabe schaltet aus
local function radio(label, action)
  term.setCursorPos(1, h - 2)
  term.clearLine()
  term.setTextColor(colors.white)
  write(label .. tr(" auf Frequenz (1-99, leer = aus): "))
  local f = tonumber(read())
  if f and (f < 1 or f > 99) then message = tr("Nur 1 bis 99") return end
  local ok, err = action(f and math.floor(f))
  if not ok then message = err end
end

local function clock(s)
  return string.format("%d:%02d", s // 60, math.floor(s % 60))
end

local function draw()
  local st = music.getState()
  term.setBackgroundColor(colors.black)
  term.clear()
  term.setCursorPos(1, 1)
  term.setTextColor(colors.orange)
  write(tr("Musik") .. (shuffle and tr("  (Zufall)") or "") .. (st.broadcast and tr("  sendet auf FM ") .. st.broadcast or "")
    .. (st.tuned and tr("  Empfang FM ") .. st.tuned .. ": " .. (st.playing and st.title or tr("kein Sender")) or ""))
  local rows = h - 5
  local first = math.max(1, math.min(sel - rows // 2, #songs - rows + 1))
  for i = 0, rows - 1 do
    local n = first + i
    if songs[n] then
      term.setCursorPos(1, 2 + i)
      term.setTextColor(n == playing and colors.lime or n == sel and colors.white or colors.lightGray)
      write((n == sel and "> " or "  ") .. songs[n]:sub(1, w - 3))
    end
  end
  term.setCursorPos(1, h - 2)
  term.setTextColor(message and colors.red or colors.white)
  if message then
    write(message)
  elseif st.playing or st.paused then
    local width = w - 16
    local done = st.length > 0 and math.floor(math.min(1, st.position / st.length) * width) or 0
    write(clock(st.position) .. " [" .. string.rep("=", done) .. string.rep("-", width - done) .. "] " .. clock(st.length))
    term.setCursorPos(1, h - 1)
    write((st.paused and "Pause" or tr("Läuft")) .. tr(" auf ") .. st.speakers .. tr(" Boxen, ") .. st.subwoofers .. tr(" Subwoofer"))
  end
  term.setCursorPos(1, h)
  term.setTextColor(colors.gray)
  write(tr("Enter=Start Leer=Pause S=Stopp Z=Zufall F=Senden E=Empfang Q=Ende"))
end

local timer = os.startTimer(1)
while true do
  draw()
  local ev, a = os.pullEvent()
  if ev == "timer" and a == timer then
    timer = os.startTimer(1)
  elseif ev == "music_end" and playing then
    nextSong()
  elseif ev == "key" then
    message = nil
    if a == keys.up then sel = (sel - 2) % #songs + 1
    elseif a == keys.down then sel = sel % #songs + 1
    elseif a == keys.enter then play(sel)
    elseif a == keys.space then if not music.pause() then music.resume() end
    elseif a == keys.s then music.stop() playing = nil
    elseif a == keys.z then shuffle = not shuffle
    elseif a == keys.f or a == keys.e then
      os.pullEvent("char")   -- der Buchstabe selbst soll nicht im Eingabefeld landen
      if a == keys.f then radio(tr("Senden"), music.broadcast) else playing = nil radio(tr("Empfang"), music.tune) end
      timer = os.startTimer(1)
    elseif a == keys.q then break end
  end
end
music.stop()
music.broadcast()
term.setTextColor(colors.white)
term.clear()
term.setCursorPos(1, 1)
