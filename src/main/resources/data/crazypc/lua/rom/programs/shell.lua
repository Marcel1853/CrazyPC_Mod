-- CrazyOS-Shell
local tr = os.translate
local dir = ""
local running = true
local history = {}
local path = "rom/programs:programs"

shell = {}

function shell.dir() return dir end
function shell.setDir(d) dir = fs.combine(d, "") end
function shell.path() return path end
function shell.setPath(p) path = p end
function shell.exit() running = false end

function shell.resolve(p)
  if p:sub(1, 1) == "/" then return fs.combine(p, "") end
  return fs.combine(dir, p)
end

-- Endungen von Programmen: Lua und die Sprachen aus Zusatzmods
local endings = {".lua"}
for extension in pairs(os.languages()) do endings[#endings + 1] = "." .. extension end
table.sort(endings, function(a, b) return a == ".lua" and b ~= ".lua" or b ~= ".lua" and a < b end)

function shell.resolveProgram(name)
  local candidates = {}
  local function add(file)
    candidates[#candidates + 1] = file
    for _, ending in ipairs(endings) do candidates[#candidates + 1] = file .. ending end
  end
  add(shell.resolve(name))
  if not name:find("/") then
    for p in path:gmatch("[^:]+") do add(fs.combine(p, name)) end
  end
  for _, c in ipairs(candidates) do
    if fs.exists(c) and not fs.isDir(c) then return c end
  end
  return nil
end

function shell.programs()
  local list, seen = {}, {}
  for p in path:gmatch("[^:]+") do
    if fs.exists(p) and fs.isDir(p) then
      for _, f in ipairs(fs.list(p)) do
        local n = f
        for _, ending in ipairs(endings) do
          if f:sub(-#ending) == ending then n = f:sub(1, -#ending - 1) break end
        end
        if not seen[n] then seen[n] = true; list[#list + 1] = n end
      end
    end
  end
  table.sort(list)
  return list
end

function shell.history() return history end

-- Dateien und Ordner, die zum angefangenen Pfad passen (nur die fehlenden Enden)
local function completePath(word, onlyDirs)
  local folder, start = word:match("^(.*/)([^/]*)$")
  if not folder then folder, start = "", word end
  local base = shell.resolve(folder)
  local out = {}
  if not fs.exists(base) or not fs.isDir(base) then return out end
  for _, f in ipairs(fs.list(base)) do
    if f:sub(1, #start) == start and not f:find("%s") and (start ~= "" or f:sub(1, 1) ~= ".") then
      local isDir = fs.isDir(fs.combine(base, f))
      if isDir or not onlyDirs then out[#out + 1] = f:sub(#start + 1) .. (isDir and "/" or "") end
    end
  end
  table.sort(out)
  return out
end

-- Eigene Vorschläge für ein Programm: fn(wort, zeile) liefert die Enden, die passen
local completions = {
  cd = function(word) return completePath(word, true) end,
}
function shell.setCompletion(program, fn) completions[program] = fn end

function shell.complete(line)
  local program, rest = line:match("^%s*(%S+)%s+(.*)$")
  if program then
    local word = rest:match("%S*$")
    if completions[program] then return completions[program](word, line) end
    return completePath(word)
  end
  local start = line:match("^%s*(%S*)$") or ""
  local out = {}
  if not start:find("/") then
    for _, n in ipairs(shell.programs()) do
      if n:sub(1, #start) == start then out[#out + 1] = n:sub(#start + 1) end
    end
  end
  for _, f in ipairs(completePath(start)) do out[#out + 1] = f end
  return out
end

local function tokenize(line)
  local words = {}
  local i = 1
  while i <= #line do
    local c = line:sub(i, i)
    if c:match("%s") then
      i = i + 1
    elseif c == '"' then
      local j = line:find('"', i + 1, true) or (#line + 1)
      words[#words + 1] = line:sub(i + 1, j - 1)
      i = j + 1
    else
      local j = line:find("%s", i) or (#line + 1)
      words[#words + 1] = line:sub(i, j - 1)
      i = j
    end
  end
  return words
end

function shell.run(...)
  local words = tokenize(table.concat({...}, " "))
  if #words == 0 then return false end
  local prog = shell.resolveProgram(words[1])
  if not prog then
    printError(tr("Unbekanntes Programm: ") .. words[1])
    return false
  end
  local env = {shell = shell, arg = {[0] = prog, table.unpack(words, 2)}}
  return os.run(env, prog, table.unpack(words, 2))
end

-- Willkommen
local function banner()
  local c = term.isColor()
  if c then term.setTextColor(colors.lightBlue) end
  write("CrazyOS")
  if c then term.setTextColor(colors.gray) end
  print("  " .. os.version():gsub("^CrazyOS%s*", "") .. "  ·  Computer #" .. os.getComputerID()
    .. (os.getDriveID() and "  ·  " .. tr("Laufwerk") .. " #" .. os.getDriveID() or ""))
  local parts = hw.getParts()
  print("CPU " .. tostring(parts.cpu) .. "  ·  RAM " .. #parts.ram .. "×  ·  " .. tostring(parts.storage or tr("kein Speicher")))
  if c then term.setTextColor(colors.lightGray) end
  print(tr("Tippe 'help' für Hilfe."))
  term.setTextColor(colors.white)
  print()
end

banner()

-- Autostart
local starts = {}
for _, file in ipairs({"startup", "disk/startup"}) do
  for _, ending in ipairs(endings) do starts[#starts + 1] = file .. ending end
  table.insert(starts, #starts - #endings + 2, file)
end
for _, s in ipairs(starts) do
  if fs.exists(s) and not fs.isDir(s) then
    if term.isColor() then term.setTextColor(colors.lime) end
    print(tr("Autostart läuft: ") .. s)
    if term.isColor() then term.setTextColor(colors.gray) end
    print(tr("Strg+T beendet das Programm."))
    term.setTextColor(colors.white)
    shell.run(s)
    break
  end
end

while running do
  if term.isColor() then term.setTextColor(colors.lightBlue) end
  write("~/" .. dir)
  if term.isColor() then term.setTextColor(colors.purple) end
  write(" ❯ ")
  term.setTextColor(colors.white)
  local okRead, line = pcall(read, nil, history, shell.complete, nil, true)
  if not okRead then
    print()
    line = ""
  end
  if line:match("%S") then
    if history[#history] ~= line then history[#history + 1] = line end
    if #history > 50 then table.remove(history, 1) end
    local ok, err = pcall(shell.run, line)
    if not ok then printError(err) end
  end
end
