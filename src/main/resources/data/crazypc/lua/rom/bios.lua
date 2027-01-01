-- CrazyPC BIOS: grundlegende Funktionen, dann Start der Shell.
local tr = os.translate

local nativePull = os.pullEventRaw

function os.pullEventRaw(filter)
  while true do
    local ev
    if coroutine.isyieldable() then
      ev = table.pack(coroutine.yield(filter))
    else
      ev = table.pack(nativePull())
    end
    if filter == nil or ev[1] == filter then return table.unpack(ev, 1, ev.n) end
  end
end

function os.pullEvent(filter)
  while true do
    local ev = table.pack(os.pullEventRaw())
    if ev[1] == "terminate" then error(tr("Abgebrochen"), 0) end
    if filter == nil or ev[1] == filter then return table.unpack(ev, 1, ev.n) end
  end
end

function os.version() return "CrazyOS 1.0" end

function sleep(seconds)
  local id = os.startTimer(seconds or 0)
  repeat local _, t = os.pullEvent("timer") until t == id
end
os.sleep = sleep

-- ---------------------------------------------------------------
-- Terminal mit Umleitung (z. B. auf einen Monitor)
-- ---------------------------------------------------------------
local native = term
local current = native
term = {}
function term.native() return native end
function term.current() return current end
function term.redirect(target)
  if type(target) ~= "table" then error(tr("term.redirect: Tabelle erwartet"), 2) end
  local old = current
  current = target
  return old
end
setmetatable(term, {__index = function(_, k)
  local f = current[k]
  if f == nil then return nil end
  return function(...) return current[k](...) end
end})

-- ---------------------------------------------------------------
-- Ausgabe
-- ---------------------------------------------------------------
function write(text)
  text = tostring(text)
  local w, h = term.getSize()
  local x, y = term.getCursorPos()
  local lines = 0
  local function newline()
    if y + 1 <= h then
      term.setCursorPos(1, y + 1)
    else
      term.scroll(1)
      term.setCursorPos(1, h)
    end
    x, y = term.getCursorPos()
    lines = lines + 1
  end
  while #text > 0 do
    local ws = text:match("^[ \t]+")
    if ws then
      term.write(ws); x = x + #ws
      text = text:sub(#ws + 1)
    elseif text:sub(1, 1) == "\n" then
      newline()
      text = text:sub(2)
    else
      local word = text:match("^[^ \t\n]+")
      text = text:sub(#word + 1)
      local width = unicode.width(word)
      if width > w then
        while #word > 0 do
          local part = unicode.fit(word, w - x + 1)
          if part == "" then
            newline()
            part = unicode.fit(word, w)
            if part == "" then part = word end   -- schmaler als ein breites Zeichen
          end
          term.write(part); x = x + unicode.width(part)
          word = word:sub(#part + 1)
        end
      else
        if x + width - 1 > w then newline() end
        term.write(word); x = x + width
      end
    end
  end
  return lines
end

function print(...)
  local parts = {}
  for i = 1, select("#", ...) do parts[i] = tostring(select(i, ...)) end
  local n = write(table.concat(parts, "\t") .. "\n")
  return n
end

function printError(...)
  local old = term.getTextColor()
  if term.isColor() then term.setTextColor(colors.red) end
  print(...)
  term.setTextColor(old)
end

-- Zeile einlesen (mit Verlauf, Vorschlägen, Einfügen, Cursorbewegung).
-- complete(zeile): liefert Endungen, die zur Zeile passen. Der erste Vorschlag (zuerst aus dem Verlauf) steht grau dahinter;
-- Tab oder Pfeil rechts übernimmt ihn, noch einmal Tab blättert weiter.
-- acceptRun: Startbefehle aus dem Editor („Ausführen“) als Eingabe übernehmen (nur die Shell)
function read(replaceChar, history, complete, default, acceptRun)
  term.setCursorBlink(true)
  local line = default or ""
  local pos = #line
  local histIndex
  local tabs   -- beim Blättern mit Tab: {base = getippte Zeile, list = Endungen, at = Nummer}
  local w = term.getSize()
  local sx, sy = term.getCursorPos()

  local function suggestions()
    local out, seen = {}, {}
    if replaceChar or pos < #line or not line:find("%S") then return out end
    local function add(s)
      if type(s) == "string" and s ~= "" and not seen[s] then seen[s] = true; out[#out + 1] = s end
    end
    for i = history and #history or 0, 1, -1 do
      if history[i]:sub(1, #line) == line then add(history[i]:sub(#line + 1)) end
    end
    if complete then
      local ok, list = pcall(complete, line)
      if ok and type(list) == "table" then for _, s in ipairs(list) do add(s) end end
    end
    return out
  end

  local function redraw(plain)
    local scroll = math.max(0, sx + pos - w)
    if scroll > 0 then scroll = unicode.next(line, scroll - 1) end   -- kein Emoji zerschneiden
    while scroll < pos and unicode.width(line:sub(scroll + 1, pos)) > w - sx do scroll = unicode.next(line, scroll) end
    local room = w - sx + 1
    term.setCursorPos(sx, sy)
    local before, shown = line:sub(scroll + 1, pos), unicode.fit(line:sub(scroll + 1), room)
    if replaceChar then
      before, shown = string.rep(replaceChar, unicode.len(before)), string.rep(replaceChar, unicode.len(shown))
    end
    term.write(shown)
    local ghost = not plain and not tabs and suggestions()[1] or ""
    ghost = unicode.fit(ghost, room - unicode.width(shown))
    if ghost ~= "" then
      local old = term.getTextColor()
      term.setTextColor(colors.gray)
      term.write(ghost)
      term.setTextColor(old)
    end
    term.write(string.rep(" ", room - unicode.width(shown .. ghost)))
    term.setCursorPos(sx + unicode.width(before), sy)
  end

  local function accept()
    if not tabs then
      local list = suggestions()
      if #list == 0 then return end
      tabs = {base = line, list = list, at = 0}
    end
    tabs.at = tabs.at % #tabs.list + 1
    line = tabs.base .. tabs.list[tabs.at]
    pos = #line
  end

  while true do
    local ev, p1 = os.pullEvent()
    if ev == "char" or ev == "paste" or ev == "key" and p1 ~= keys.tab then
      local open = tabs ~= nil
      tabs = nil
      if open and ev == "key" then redraw() end
    end
    if ev == "char" then
      line = line:sub(1, pos) .. p1 .. line:sub(pos + 1)
      pos = pos + #p1
      redraw()
    elseif ev == "paste" then
      line = line:sub(1, pos) .. p1 .. line:sub(pos + 1)
      pos = pos + #p1
      redraw()
    elseif ev == "key" then
      if p1 == keys.enter or p1 == keys.numPadEnter then break
      elseif p1 == keys.left then if pos > 0 then pos = unicode.prev(line, pos); redraw() end
      elseif p1 == keys.right then if pos < #line then pos = unicode.next(line, pos) else accept(); tabs = nil end redraw()
      elseif p1 == keys.tab then accept(); redraw()
      elseif p1 == keys.home then pos = 0; redraw()
      elseif p1 == keys["end"] then pos = #line; redraw()
      elseif p1 == keys.backspace then
        if pos > 0 then
          local before = unicode.prev(line, pos)
          line = line:sub(1, before) .. line:sub(pos + 1)
          pos = before
          redraw()
        end
      elseif p1 == keys.delete then
        if pos < #line then line = line:sub(1, pos) .. line:sub(unicode.next(line, pos) + 1); redraw() end
      elseif (p1 == keys.up or p1 == keys.down) and history and #history > 0 then
        if p1 == keys.up then
          histIndex = histIndex and math.max(1, histIndex - 1) or #history
        else
          histIndex = histIndex and histIndex + 1 or nil
          if histIndex and histIndex > #history then histIndex = nil end
        end
        line = histIndex and history[histIndex] or ""
        pos = #line
        redraw()
      end
    elseif ev == "term_resize" then
      w = term.getSize()
      redraw()
    elseif ev == "crazyos_run" and acceptRun and type(p1) == "string" then
      line = p1
      pos = #line
      redraw()
      break
    end
  end
  redraw(true)
  -- Lange Zeilen am Ende ganz zeigen, damit man sie lesen und kopieren kann
  local room = w - sx + 1
  if unicode.width(line) > room and room > 1 and not replaceChar then
    local rest, _, h = line, term.getSize()
    term.setCursorPos(sx, sy)
    while true do
      local part = unicode.fit(rest, room)
      term.write(part)
      rest, room = rest:sub(#part + 1), w
      if rest == "" then break end
      local _, y = term.getCursorPos()
      if y >= h then term.scroll(1) else y = y + 1 end
      term.setCursorPos(1, y)
    end
  end
  term.setCursorBlink(false)
  local _, cy = term.getCursorPos()
  local _, h = term.getSize()
  if cy >= h then term.scroll(1); term.setCursorPos(1, h) else term.setCursorPos(1, cy + 1) end
  return line
end

-- ---------------------------------------------------------------
-- Laden und Ausführen
-- ---------------------------------------------------------------
function loadfile(path, env)
  if not fs.exists(path) or fs.isDir(path) then return nil, tr("Datei nicht gefunden: ") .. path end
  local h = fs.open(path, "r")
  local src = h.readAll() or ""
  h.close()
  -- Sprachen aus Zusatzmods, erkannt an der Dateiendung
  local program = os.loadProgram(path, src, env or _G)
  if program then return program end
  return load(src, "@" .. fs.getName(path), "t", env or _G)
end

function dofile(path)
  local f, err = loadfile(path)
  if not f then error(err, 2) end
  return f()
end

function os.run(env, path, ...)
  setmetatable(env, {__index = _G})
  local f, err = loadfile(path, env)
  if not f then printError(err); return false end
  -- jedes Programm lädt seine Module frisch (geänderte Dateien wirken sofort)
  local outerLoaded = package and package.loaded
  if package then package.loaded = {} end
  local ok, e = pcall(f, ...)
  if package then package.loaded = outerLoaded end
  if not ok then
    if e and e ~= "" then printError(e) end
    return false
  end
  return true
end

function os.loadAPI(path)
  local name = fs.getName(path):gsub("%.lua$", "")
  local env = setmetatable({}, {__index = _G})
  local f, err = loadfile(path, env)
  if not f then printError(err); return false end
  local ok, e = pcall(f)
  if not ok then printError(e); return false end
  local api = {}
  for k, v in pairs(env) do api[k] = v end
  _G[name] = api
  return true
end

function os.unloadAPI(name)
  name = fs.getName(name):gsub("%.lua$", "")
  if name ~= "_G" and type(_G[name]) == "table" then _G[name] = nil end
end

-- Module: require("name") sucht name.lua im aktuellen Ordner, in /, in /lib und in /rom/lib.
-- Gibt ein Modul nichts zurück, liefert require seine globalen Werte als Tabelle (wie os.loadAPI).
-- Während des Ladens ist package.requiring gesetzt – Blueprints starten dann ihre Ereignisschleife nicht.
package = {loaded = {}, path = {"%s.lua", "%s", "lib/%s.lua", "lib/%s", "rom/lib/%s.lua"}}
for extension in pairs(os.languages()) do
  package.path[#package.path + 1] = "%s." .. extension
  package.path[#package.path + 1] = "lib/%s." .. extension
end
local LOADING = {}

function require(name)
  if type(name) ~= "string" then error(tr("require: Modulname muss Text sein"), 2) end
  local cached = package.loaded[name]
  if cached == LOADING then error("require: '" .. name .. tr("' lädt sich selbst (Kreis)"), 2) end
  if cached ~= nil then return cached end
  local rel = (name:gsub("%.lua$", ""):gsub("%.", "/"))
  local bases = {""}
  if shell and shell.dir and shell.dir() ~= "" then table.insert(bases, 1, shell.dir() .. "/") end
  for _, base in ipairs(bases) do
    for _, pattern in ipairs(package.path) do
      local path = base .. pattern:format(rel)
      if fs.exists(path) and not fs.isDir(path) then
        local env = setmetatable({}, {__index = _G})
        local f, err = loadfile(path, env)
        if not f then error(err, 2) end
        package.loaded[name] = LOADING
        local previous = package.requiring
        package.requiring = name
        local ok, result = pcall(f, name, path)
        package.requiring = previous
        if not ok then
          package.loaded[name] = nil
          error(result, 2)
        end
        if result == nil then
          result = {}
          for k, v in pairs(env) do result[k] = v end
        end
        package.loaded[name] = result
        return result
      end
    end
  end
  error(tr("require: Modul '") .. name .. tr("' nicht gefunden (gesucht in ./, / und /lib)"), 2)
end

-- Peripherie-Hilfen
local wrap = peripheral.wrap
function peripheral.wrap(side)
  local p = wrap(side)
  return p and setmetatable(p, {name = side})
end

function peripheral.getName(device)
  local m = type(device) == "table" and getmetatable(device)
  return type(m) == "table" and m.name or nil
end

function peripheral.find(kind, filter)
  local found = {}
  for _, side in ipairs(peripheral.getNames()) do
    if peripheral.hasType(side, kind) then
      local p = peripheral.wrap(side)
      if not filter or filter(side, p) then found[#found + 1] = p end
    end
  end
  return table.unpack(found)
end

-- Standard-APIs aus /rom/apis laden
for _, file in ipairs(fs.list("rom/apis")) do
  local f, err = loadfile("rom/apis/" .. file, _G)
  if f then f() else printError(err) end
end

-- Dateien suchen: * steht für beliebig viele Zeichen, ? für eins, z. B. fs.find("programme/*.lua")
function fs.find(pattern)
  local found = {""}
  for part in pattern:gmatch("[^/]+") do
    local wild = part:find("[*?]")
    local match = "^" .. part:gsub("[^%w*?]", "%%%0"):gsub("%*", ".*"):gsub("%?", ".") .. "$"
    local next = {}
    for _, dir in ipairs(found) do
      if not wild then
        local p = fs.combine(dir, part)
        if fs.exists(p) then next[#next + 1] = p end
      elseif fs.isDir(dir) then
        for _, f in ipairs(fs.list(dir)) do if f:find(match) then next[#next + 1] = fs.combine(dir, f) end end
      end
    end
    found = next
  end
  return found
end

-- Selten gebrauchte Bibliotheken lädt erst der erste Zugriff; das spart Arbeitsspeicher und Zeit beim Start
setmetatable(_G, {__index = function(_, name)
  local path = type(name) == "string" and name:find("^%w+$") and "rom/bedarf/" .. name .. ".lua"
  if not path or not fs.exists(path) then return nil end
  loadfile(path, _G)()
  return rawget(_G, name)
end})

-- Roboter, Automatik-Lok und Technik-Rüstung: kein CrazyOS, nur robot.lua, train.lua oder suit.lua vom Medium. Die Ausgaben bleiben danach stehen
if robot or train or suit then
  local name, api = robot and "robot" or train and "train" or "suit", robot or train or suit
  local finish = api.finish
  api.finish = nil
  local path = name .. ".lua"
  for extension in pairs(os.languages()) do
    if not fs.exists(path) and fs.exists(name .. "." .. extension) then path = name .. "." .. extension end
  end
  local ok = false
  if fs.exists(path) then ok = os.run({}, path)
  elseif robot then printError(tr("Auf dem Medium fehlt die Datei robot.lua"))
  elseif train then printError(tr("Auf dem Medium fehlt die Datei train.lua"))
  else printError(tr("Auf der NVMe fehlt die Datei suit.lua")) end
  finish(ok)
  term.setTextColor(colors.lightGray)
  if ok then print(tr("Programm beendet")) end
  os.shutdown()
  return
end

-- Shell starten
term.setTextColor(colors.white)
term.setBackgroundColor(colors.black)
term.clear()
term.setCursorPos(1, 1)
local ok, err = pcall(function() os.run({}, "rom/programs/shell.lua") end)
if not ok then printError(err); sleep(3) end
os.shutdown()
