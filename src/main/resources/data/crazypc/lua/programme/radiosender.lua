-- Radiosender mit Oberfläche: Liederliste, Klangregler, Sendeknopf. Bedienung mit Maus oder Touch.
-- Aufruf: radiosender [monitor]     (z. B. "radiosender right" für einen erweiterten Monitor)
-- Zum Umbauen auf den Computer kopieren: cp disk/radiosender.lua meinsender.lua
local tr = os.translate
local ui = require("ui")
local monitor = ...
local CONFIG = "/radiosender.cfg"

if music.getTier() == 0 then printError(tr("Keine Soundkarte eingebaut.")) return end
if gpu.getTier() == 0 then printError(tr("Keine Grafikkarte eingebaut.")) return end
if monitor then
  -- größte Schrift nehmen, bei der alles auf den Monitor passt
  local m = peripheral.wrap(monitor)
  if not m or peripheral.getType(monitor) ~= "monitor" then printError(tr("Kein Monitor an ") .. monitor) return end
  for scale = 3, 0.5, -0.5 do
    m.setTextScale(scale)
    local w, h = m.getSize()
    if w >= 46 and h >= 18 then break end
  end
end

-- Einstellungen und Lieder laden
local cfg = {freq = 42, volume = 80, bass = 50, treble = 50, shuffle = false}
if fs.exists(CONFIG) then
  local f = fs.open(CONFIG, "r")
  for k, v in pairs(textutils.unserialize(f.readAll()) or {}) do cfg[k] = v end
  f.close()
end
local function save()
  local f = fs.open(CONFIG, "w")
  f.write(textutils.serialize(cfg))
  f.close()
end

local songs, names = {}, {}
local function search(dir, depth)
  for _, name in ipairs(fs.list(dir)) do
    local path = fs.combine(dir, name)
    if fs.isDir(path) then
      if path ~= "rom" and depth < 3 then search(path, depth + 1) end
    elseif music.isMusic(path) then
      songs[#songs + 1], names[#names + 1] = path, (name:gsub("%.%w+$", ""))
    end
  end
end
search("", 0)

local app = ui.new(monitor)
if app.w < 46 or app.h < 18 then
  printError(tr("Der Bildschirm ist zu klein (mindestens 46 x 18 Zeichen, z. B. 3 x 2 Monitore)."))
  return
end

-- ---------------- Aufbau: links die Lieder, rechts die Regler, unten die Steuerung ----------------
local right = app.w - 27          -- erste Spalte der rechten Seite
local bottom = app.h - 5
app:label{x = 2, y = 1, text = "RADIOSENDER", color = colors.orange}
local status = app:label{x = right, y = 1, w = 27, align = "right"}
local list = app:list{x = 2, y = 3, w = right - 4, h = bottom - 4, items = names}
if #songs == 0 then app:label{x = 3, y = 4, text = tr("Keine Lieder gefunden")} end
local title = app:label{x = 2, y = bottom, w = app.w - 16}
local time = app:label{x = app.w - 13, y = bottom, w = 13, align = "right"}
local bar = app:progress{x = 2, y = bottom + 1, w = app.w - 2}

local current, playing

local function message(text)
  title:set{text = text, color = colors.red}
end

local function refresh()
  local st = music.getState()
  if st.playing or st.paused then
    title:set{text = names[current] or st.title, color = colors.white}
    time:set{text = ("%d:%02d / %d:%02d"):format(st.position // 60, math.floor(st.position % 60), st.length // 60, math.floor(st.length % 60))}
    bar:set{value = st.length > 0 and st.position / st.length or 0}
  else
    time:set{text = ""}
    bar:set{value = 0}
  end
  if st.broadcast and st.playing then status:set{text = "AUF SENDUNG  FM " .. st.broadcast, color = colors.red}
  elseif st.broadcast then status:set{text = "bereit  FM " .. st.broadcast, color = colors.yellow}
  else status:set{text = tr("Sender aus"), color = colors.lightGray} end
end

local function play(n)
  if #songs == 0 then return end
  current = (n - 1) % #songs + 1
  list:set{selected = current}
  if current < list.first or current >= list.first + list.h then list:scrollTo(current - 1) end
  local ok, err = music.play(songs[current])
  playing = ok
  if ok then refresh() else message(err) end
end

local function nextSong(step)
  if cfg.shuffle and #songs > 1 then
    local n
    repeat n = math.random(#songs) until n ~= current
    play(n)
  else play((current or 0) + step) end
end

list.onSelect = function(_, n) play(n) end

-- Drehregler
for i, k in ipairs{{tr("Laut"), "volume", music.setVolume}, {"Bass", "bass", music.setBass}, {tr("Höhen"), "treble", music.setTreble}} do
  k[3](cfg[k[2]])
  app:knob{x = right + (i - 1) * 9, y = 3, w = 9, h = 5, text = k[1], value = cfg[k[2]], step = 5, onChange = function(_, v)
    cfg[k[2]] = v
    k[3](v)
  end}
end

-- Frequenz und Sender
local sendSwitch
local function send(on)
  local ok, err = music.broadcast(on and cfg.freq or nil)
  if not ok then
    sendSwitch:set{value = false}
    message(err)
  else refresh() end
end
local freq = app:label{x = right + 5, y = 9, w = 8, align = "center", text = "FM " .. cfg.freq}
local function tune(step)
  cfg.freq = (cfg.freq - 1 + step) % 99 + 1
  freq:set{text = "FM " .. cfg.freq}
  if sendSwitch.value then send(true) end
end
app:button{x = right, y = 9, w = 4, text = "-", onClick = function() tune(-1) end}
app:button{x = right + 14, y = 9, w = 4, text = "+", onClick = function() tune(1) end}
sendSwitch = app:switch{x = right, y = 11, text = tr("Senden"), onChange = function(_, on) send(on) end}
app:switch{x = right + 13, y = 11, text = tr("Zufall"), value = cfg.shuffle, onChange = function(_, on) cfg.shuffle = on end}

-- Steuerung unten
local pause
local function button(x, w, text, fn, color)
  return app:button{x = x, y = bottom + 3, w = w, h = 3, text = text, onClick = fn, color = color}
end
button(2, 7, "<<", function() nextSong(-1) end)
pause = button(10, 12, "Start", function()
  if music.pause() then return end
  if not music.resume() then play(current or 1) end
end, ui.theme.accent)
button(23, 7, ">>", function() nextSong(1) end)
button(31, 9, tr("Stopp"), function() music.stop() playing = false title:set{text = ""} end)
button(app.w - 5, 5, "x", function() app:stop() end, ui.theme.bad)

app:on("music_end", function() if playing then nextSong(1) end end)
app:every(0.5, function()
  refresh()
  local st = music.getState()
  pause:set{text = st.playing and "Pause" or st.paused and tr("Weiter") or "Start"}
end)
refresh()

local ok, err = pcall(app.run, app)
music.stop()
music.broadcast()
save()
if not ok then printError(err) end
