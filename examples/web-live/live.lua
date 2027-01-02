-- CrazyPC live: verbindet diesen Computer mit der Browserseite aus diesem Ordner.
-- Start: live <adresse> <schlüssel>   danach genügt: live
-- Passt auf einen Monitor am Computer, sonst auf den eigenen Bildschirm. Lampen an die linke und rechte Seite stellen.
local args = {...}
local de = (os.getLanguage() or "en"):sub(1, 2) == "de"
local function T(german, english) return de and german or english end

local CONFIG, GRID_W, GRID_H = "live.cfg", 24, 14
local LAMPS = {"left", "right"}

-- ------------------------------------------------------------------ Zugang
local cfg = {}
if args[1] and args[2] then
  cfg = {address = args[1]:gsub("^%a+://", ""):gsub("/+$", ""), key = args[2]}
  local f = assert(fs.open(CONFIG, "w"))
  f.write(textutils.serialize(cfg)) f.close()
elseif fs.exists(CONFIG) then
  local f = fs.open(CONFIG, "r")
  cfg = textutils.unserialize(f.readAll() or "") or {}
  f.close()
end
if not cfg.address or not cfg.key then
  print(T("Benutzung: live <adresse> <schlüssel>", "Usage: live <address> <key>"))
  print(T("Beides zeigt server.py beim Start an.", "server.py prints both when it starts."))
  return
end

-- ------------------------------------------------------------------ Zustand
local screen, speaker
local PALETTE = {blue = colors.blue, red = colors.red, green = colors.green, purple = colors.purple, orange = colors.orange}
local TABS = {{"start", "Start"}, {"draw", T("Malen", "Draw")}, {"piano", T("Klavier", "Piano")}, {"weather", T("Wetter", "Weather")}, {"stats", T("Werte", "Stats")}}
local BLACK_KEYS = {[0] = true, [2] = true, [4] = true, [7] = true, [9] = true}   -- Note 0 ist Fis
local s = {tab = "start", light = false, color = "blue", text = T("Warte auf den Browser ...", "Waiting for the browser ..."), info = "", pen = "e", weather = nil}
local canvas, buttons, link = {}, {}, nil
for y = 1, GRID_H do canvas[y] = ("f"):rep(GRID_W) end

-- Sucht Monitor und Lautsprecher, auch wenn man sie erst später anschließt oder wegnimmt
local function devices()
  screen, speaker = peripheral.find("monitor") or term, peripheral.find("speaker")
  if not screen.setTextScale then return end
  for scale = 5, 0.5, -0.5 do   -- größte Schrift, bei der alles passt
    screen.setTextScale(scale)
    local w, h = screen.getSize()
    if w >= GRID_W * 2 and h >= GRID_H + 4 then return end
  end
end

local function send(message) if link then link.send(message) end end

local function stats()
  return {type = "state", light = s.light, color = s.color, tab = s.tab, time = textutils.formatTime(os.time(), true), computer = os.getComputerID(), speaker = speaker ~= nil,
    cpu = math.floor(hw.getCpuUsage()), ram = math.floor(hw.getRamUsage()), temperature = math.floor(hw.getTemperature() * 10) / 10, usage = math.floor(hw.getEnergyUsage() * 10) / 10}
end

-- ------------------------------------------------------------------ Anzeige
local function put(x, y, text, front, back)
  screen.setCursorPos(x, y)
  screen.setTextColor(front or colors.white)
  screen.setBackgroundColor(back or colors.black)
  screen.write(text)
end

local function button(x, y, text, action, back)
  put(x, y, " " .. text .. " ", colors.white, back or PALETTE[s.color])
  local right = x + unicode.width(text) + 1
  buttons[#buttons + 1] = {x, right, y, y, action}
  return right + 2
end

local function bar(y, name, value, max, unit, color)
  local w = screen.getSize()
  put(2, y, name, colors.lightGray)
  put(w - 10, y, tostring(value) .. " " .. unit)
  local full = math.max(0, math.min(w - 2, math.floor((w - 2) * value / max)))
  put(2, y + 1, (" "):rep(full), nil, color)
  put(2 + full, y + 1, (" "):rep(w - 2 - full), nil, colors.gray)
end

local views = {}

function views.start(w, h)
  put(2, 4, T("Aus dem Browser:", "From the browser:"), colors.gray)
  local rest, y = s.text, 5
  while rest ~= "" and y < h - 3 do
    local part = unicode.fit(rest, w - 2)
    if part == "" then break end
    put(2, y, part, colors.yellow)
    rest, y = rest:sub(#part + 1), y + 1
  end
  put(2, h - 2, unicode.fit(s.info, w - 2), colors.orange)
  local x = button(2, h, T("Gruß", "Hello"), "hello")
  x = button(x, h, s.light and T("Licht aus", "Light off") or T("Licht an", "Light on"), "light")
  button(x, h, T("Heimnetz?", "Home network?"), "protect")
end

function views.draw(w, h)
  for y = 1, GRID_H do
    screen.setCursorPos(1, y + 2)
    local back = canvas[y]:gsub(".", "%0%0")
    screen.blit((" "):rep(#back), ("0"):rep(#back), back)
  end
  buttons[#buttons + 1] = {1, GRID_W * 2, 3, GRID_H + 2, "paint"}
  local x = 1
  for _, c in ipairs({"e", "1", "4", "5", "3", "b", "a", "0", "f"}) do
    put(x, h, c == s.pen and "><" or "  ", c == "0" and colors.black or colors.white, colors.fromBlit(c))
    buttons[#buttons + 1] = {x, x + 1, h, h, "pen " .. c}
    x = x + 3
  end
  button(x + 1, h, T("Leeren", "Clear"), "clear")
end

function views.piano(w, h)
  put(2, 4, speaker and T("Tippe auf die Tasten", "Tap the keys") or T("Ohne Lautsprecher spielt nur der Browser", "Without a speaker only the browser plays"), colors.gray)
  local kw = math.max(2, math.floor((w - 2) / 25))
  for n = 0, 24 do
    local black = BLACK_KEYS[n % 12]
    for y = 6, black and h - 5 or h - 1 do put(2 + n * kw, y, (" "):rep(kw), nil, s.key == n and PALETTE[s.color] or black and colors.gray or (n % 2 == 0 and colors.white or colors.lightGray)) end
    buttons[#buttons + 1] = {2 + n * kw, 1 + (n + 1) * kw, 6, h - 1, "note " .. n}
  end
end

function views.weather(w, h)
  local d = s.weather
  if not d then put(2, 5, T("Gib im Browser einen Ort ein.", "Enter a place in the browser."), colors.gray) put(2, 7, unicode.fit(s.info, w - 2), colors.orange) return end
  put(2, 4, unicode.fit(d.place, w - 2), colors.yellow)
  put(2, 6, d.temperature .. " °C   " .. d.sky, colors.white)
  put(2, 7, T("Wind ", "Wind ") .. d.wind .. " km/h", colors.lightGray)
  for i, day in ipairs(d.days) do put(2, 8 + i * 2, day.date .. "   " .. day.min .. " " .. T("bis", "to") .. " " .. day.max .. " °C   " .. day.sky, colors.lightBlue) end
  put(2, h, "open-meteo.com", colors.gray)
end

function views.stats()
  local v = stats()
  bar(4, "CPU", v.cpu, 100, "%", colors.green)
  bar(7, "RAM", v.ram, 100, "%", colors.purple)
  bar(10, T("Temperatur", "Temperature"), v.temperature, hw.getMaxTemperature(), "°C", colors.orange)
  bar(13, T("Strom", "Power"), v.usage, 200, "FE/t", colors.red)
end

local function paintScreen()
  local w, h = screen.getSize()
  buttons = {}
  screen.setBackgroundColor(colors.black)
  screen.clear()
  put(1, 1, (" "):rep(w), nil, PALETTE[s.color])
  local x = 1
  for _, t in ipairs(TABS) do x = button(x, 1, t[2], "tab " .. t[1], t[1] == s.tab and colors.black or nil) - 1 end
  put(w, 1, " ", nil, link and colors.lime or colors.red)
  views[s.tab](w, h)
end

-- Ist der Monitor gerade weg, geht es auf dem eigenen Bildschirm weiter
local function show()
  if not pcall(paintScreen) then devices() pcall(paintScreen) end
end

-- ------------------------------------------------------------------ Aktionen
local function light(on)
  s.light = on == true
  for _, side in ipairs(LAMPS) do redstone.setOutput(side, s.light) end
end

local function note(n)
  s.key = n
  if speaker then pcall(speaker.playNote, "harp", 1, n) end
end

local function paint(x, y, c)
  if canvas[y] and x >= 1 and x <= GRID_W then canvas[y] = canvas[y]:sub(1, x - 1) .. c .. canvas[y]:sub(x + 1) end
end

local function clear() for y = 1, GRID_H do canvas[y] = ("f"):rep(GRID_W) end end

-- Zeigt, dass die Mod das Heimnetz nicht anrührt
local function protect()
  local ok, why = web.allowed("https://192.168.178.1/")
  s.info = ok and T("Heimnetz offen!", "Home network open!") or T("Heimnetz: gesperrt", "Home network: blocked")
  send({type = "protect", blocked = not ok, reason = why})
end

-- Nachrichten aus dem Browser. Alles wird geprüft, denn sie kommen von draußen
local function receive(m)
  if m.type == "hello" then
    send(stats()) send({type = "canvas", rows = canvas}) if s.weather then send(s.weather) end
    return
  elseif m.type == "ping" then send({type = "pong", at = m.at}) return
  elseif m.type == "light" then light(m.on)
  elseif m.type == "color" and PALETTE[m.color] then s.color = m.color
  elseif m.type == "text" and type(m.text) == "string" then s.text, s.tab = m.text:sub(1, 400), "start"
  elseif m.type == "tab" and views[m.tab] then s.tab = m.tab
  elseif m.type == "note" and type(m.note) == "number" then s.tab = "piano" note(math.max(0, math.min(24, math.floor(m.note))))
  elseif m.type == "clear" then clear() s.tab = "draw"
  elseif m.type == "protect" then protect()
  elseif m.type == "weather" and type(m.place) == "string" then s.tab = "weather" os.queueEvent("live_weather", m.place:sub(1, 60)) return
  elseif m.type == "draw" and type(m.cells) == "table" then
    for _, c in ipairs(m.cells) do
      if type(c) == "table" and type(c[1]) == "number" and type(c[2]) == "number" and tostring(c[3]):match("^[0-9a-f]$") then paint(math.floor(c[1]), math.floor(c[2]), c[3]) end
    end
    s.tab = "draw"
    return
  end
  send(stats())
end

local function touch(x, y)
  for i = #buttons, 1, -1 do
    local b = buttons[i]
    if x >= b[1] and x <= b[2] and y >= b[3] and y <= b[4] then
      local action, value = b[5]:match("^(%S+) ?(.*)$")
      if action == "tab" then s.tab = value
      elseif action == "light" then light(not s.light)
      elseif action == "hello" then s.info = T("Gruß gesendet", "Hello sent") send({type = "chat", text = T("Grüße aus Minecraft!", "Hello from Minecraft!")})
      elseif action == "protect" then protect()
      elseif action == "pen" then s.pen = value
      elseif action == "clear" then clear() send({type = "canvas", rows = canvas})
      elseif action == "note" then note(tonumber(value)) send({type = "note", note = tonumber(value)}) return
      elseif action == "paint" then
        local cx, cy = math.floor((x + 1) / 2), y - 2
        paint(cx, cy, s.pen) send({type = "draw", cells = {{cx, cy, s.pen}}})
        return
      end
      send(stats())
      return
    end
  end
end

-- ------------------------------------------------------------------ Wetter: der Computer fragt selbst eine fremde Seite
local function sky(code)
  if code == 0 then return T("klar", "clear") elseif code <= 3 then return T("wolkig", "cloudy") elseif code <= 48 then return T("Nebel", "fog")
  elseif code <= 67 then return T("Regen", "rain") elseif code <= 77 then return T("Schnee", "snow") elseif code <= 82 then return T("Schauer", "showers")
  elseif code <= 86 then return T("Schneeschauer", "snow showers") end
  return T("Gewitter", "thunderstorm")
end

local function ask(address, values)
  local a, err = web.get(web.link(address, values))
  if not a then return nil, err end
  local d = a.ok and a.json()
  if type(d) ~= "table" then return nil, T("Wetterdienst antwortet mit ", "Weather service answers with ") .. a.code end
  return d
end

local function forecast(name)
  local found, err = ask("https://geocoding-api.open-meteo.com/v1/search", {name = name, count = 1, language = de and "de" or "en"})
  if not found then return nil, err end
  local p = found.results and found.results[1]
  if not p then return nil, T("Ort nicht gefunden: ", "Place not found: ") .. name end
  local d, problem = ask("https://api.open-meteo.com/v1/forecast", {latitude = p.latitude, longitude = p.longitude, timezone = "auto", forecast_days = 3,
    current = "temperature_2m,weather_code,wind_speed_10m", daily = "weather_code,temperature_2m_max,temperature_2m_min"})
  if not d then return nil, problem end
  local out = {type = "weather", place = p.name .. (p.country and ", " .. p.country or ""), temperature = d.current.temperature_2m, wind = d.current.wind_speed_10m, sky = sky(d.current.weather_code), days = {}}
  for i, date in ipairs(d.daily.time) do
    out.days[i] = {date = date, min = d.daily.temperature_2m_min[i], max = d.daily.temperature_2m_max[i], sky = sky(d.daily.weather_code[i])}
  end
  return out
end

local function weather()
  while true do
    local _, place = os.pullEvent("live_weather")
    local d, err = forecast(place)
    s.weather, s.info = d, err or ""
    send(d or {type = "error", text = err})
    show()
  end
end

-- ------------------------------------------------------------------ Verbindung
local function connect()
  local l, err = web.connect("wss://" .. cfg.address .. "/minecraft", {["X-Key"] = cfg.key})
  link, s.info = l, err or ""
  if l then receive({type = "hello"}) end
end

local function main()
  devices()
  light(false)
  show()
  connect()
  show()
  local tick, n = os.startTimer(1), 0
  while true do
    local ev = {os.pullEvent()}
    local changed = false
    while link do
      local text, err = link.receive(0)
      if not text then
        if not link.isOpen() then link, s.info, changed = nil, err or "", true end
        break
      end
      local m = textutils.unserializeJSON(text)
      if type(m) == "table" then receive(m) changed = changed or m.type ~= "ping" end
    end
    if ev[1] == "monitor_touch" or ev[1] == "mouse_click" then touch(ev[3], ev[4]) changed = true
    elseif ev[1] == "peripheral" or ev[1] == "peripheral_detach" or ev[1] == "monitor_resize" then devices() changed = true
    elseif ev[1] == "timer" and ev[2] == tick then
      n = n + 1
      if not link and n % 5 == 0 then connect() changed = true end
      if s.key then s.key, changed = nil, true end
      if n % 3 == 0 then send(stats()) changed = changed or s.tab == "stats" end
      tick = os.startTimer(1)
    end
    if changed then show() end
  end
end

term.clear()
term.setCursorPos(1, 1)
print(T("CrazyPC live läuft. Strg+T beendet.", "CrazyPC live is running. Ctrl+T stops it."))
local ok, err = pcall(parallel.waitForAny, main, weather)
if link then link.close() end
if not ok then printError(err) end
