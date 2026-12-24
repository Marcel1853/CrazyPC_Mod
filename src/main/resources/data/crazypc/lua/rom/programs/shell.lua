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

function shell.resolveProgram(name)
  local candidates = {}
  if name:find("/") then
    candidates = {shell.resolve(name), shell.resolve(name) .. ".lua"}
  else
    candidates = {shell.resolve(name), shell.resolve(name) .. ".lua"}
    for p in path:gmatch("[^:]+") do
      candidates[#candidates + 1] = fs.combine(p, name)
      candidates[#candidates + 1] = fs.combine(p, name .. ".lua")
    end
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
        local n = f:gsub("%.lua$", "")
        if not seen[n] then seen[n] = true; list[#list + 1] = n end
      end
    end
  end
  table.sort(list)
  return list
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
  print("  " .. os.version():gsub("^CrazyOS%s*", "") .. "  ·  Computer #" .. os.getComputerID())
  local parts = hw.getParts()
  print("CPU " .. tostring(parts.cpu) .. "  ·  RAM " .. #parts.ram .. "×  ·  " .. tostring(parts.storage or tr("kein Speicher")))
  if c then term.setTextColor(colors.lightGray) end
  print(tr("Tippe 'help' für Hilfe."))
  term.setTextColor(colors.white)
  print()
end

banner()

-- Autostart
for _, s in ipairs({"startup.lua", "startup", "disk/startup.lua", "disk/startup"}) do
  if fs.exists(s) and not fs.isDir(s) then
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
  local okRead, line = pcall(read, nil, history, nil, nil, true)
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
