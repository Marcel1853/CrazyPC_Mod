-- Einstellungen, die einen Neustart überleben, sobald settings.save() sie in die Datei .settings schreibt.
settings = {}
local values, defined = {}, {}

local function copy(v)
  if type(v) ~= "table" then return v end
  local t = {}
  for k, x in pairs(v) do t[k] = copy(x) end
  return t
end

local function check(name)
  if type(name) ~= "string" then error(os.translate("settings: Name muss Text sein"), 3) end
end

function settings.define(name, options)
  check(name)
  defined[name] = copy(options or {})
end
function settings.undefine(name) defined[name] = nil end

function settings.set(name, value)
  check(name)
  local want = defined[name] and defined[name].type
  if value == nil or want and type(value) ~= want then
    error(os.translate("settings: falscher Wert für ") .. name, 2)
  end
  values[name] = copy(value)
end

function settings.get(name, default)
  check(name)
  if values[name] ~= nil then return copy(values[name]) end
  if default ~= nil then return default end
  return defined[name] and copy(defined[name].default)
end

function settings.getDetails(name)
  check(name)
  local d = copy(defined[name] or {})
  d.value = settings.get(name)
  d.changed = values[name] ~= nil
  return d
end

function settings.unset(name) check(name); values[name] = nil end
function settings.clear() values = {} end

function settings.getNames()
  local names = {}
  for n in pairs(defined) do names[#names + 1] = n end
  for n in pairs(values) do if not defined[n] then names[#names + 1] = n end end
  table.sort(names)
  return names
end

function settings.load(path)
  path = path or ".settings"
  if not fs.exists(path) or fs.isDir(path) then return false end
  local f = fs.open(path, "r")
  local t = textutils.unserialize(f.readAll() or "")
  f.close()
  if type(t) ~= "table" then return false end
  for k, v in pairs(t) do
    local want = type(k) == "string" and defined[k] and defined[k].type
    if type(k) == "string" and (not want or type(v) == want) then values[k] = v end
  end
  return true
end

function settings.save(path)
  local text = textutils.serialize(values)
  local ok, f = pcall(fs.open, path or ".settings", "w")
  if not ok or not f then return false end
  f.write(text)
  f.close()
  return true
end

settings.load()
