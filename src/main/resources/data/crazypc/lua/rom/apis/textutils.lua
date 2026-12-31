local tr = os.translate
textutils = {}

function textutils.slowWrite(text, rate)
  local delay = 1 / (rate or 20)
  for i = 1, unicode.len(text) do write(unicode.sub(text, i, i)); sleep(delay) end
end

function textutils.slowPrint(text, rate) textutils.slowWrite(text, rate); print() end

function textutils.formatTime(t, h24)
  local hour, min = math.floor(t), math.floor((t % 1) * 60)
  if h24 then return string.format("%d:%02d", hour, min) end
  local suffix = hour >= 12 and "PM" or "AM"
  hour = hour % 12
  if hour == 0 then hour = 12 end
  return string.format("%d:%02d %s", hour, min, suffix)
end

local function serializeImpl(v, indent, seen)
  local t = type(v)
  if t == "string" then return string.format("%q", v)
  elseif t == "number" then return v ~= v and "0/0" or v == math.huge and "1/0" or v == -math.huge and "-1/0" or tostring(v)
  elseif t == "boolean" or t == "nil" then return tostring(v)
  elseif t == "table" then
    if seen[v] then error(tr("Kann Tabelle mit Zyklus nicht serialisieren"), 0) end
    seen[v] = true
    local out, n = {}, #v
    for i = 1, n do out[#out + 1] = indent .. "  " .. serializeImpl(v[i], indent .. "  ", seen) end
    for k, val in pairs(v) do
      if not (type(k) == "number" and k >= 1 and k <= n and k % 1 == 0) then
        local key = (type(k) == "string" and k:match("^[%a_][%w_]*$")) and k or "[" .. serializeImpl(k, "", seen) .. "]"
        out[#out + 1] = indent .. "  " .. key .. " = " .. serializeImpl(val, indent .. "  ", seen)
      end
    end
    seen[v] = nil
    if #out == 0 then return "{}" end
    return "{\n" .. table.concat(out, ",\n") .. ",\n" .. indent .. "}"
  end
  error(tr("Kann Typ ") .. t .. tr(" nicht serialisieren"), 0)
end

function textutils.serialize(v) return serializeImpl(v, "", {}) end
textutils.serialise = textutils.serialize

function textutils.unserialize(s)
  local f = load("return " .. s, "unserialize", "t", {})
  if not f then return nil end
  local ok, r = pcall(f)
  if ok then return r end
  return nil
end
textutils.unserialise = textutils.unserialize

local function jsonImpl(v)
  local t = type(v)
  if t == "string" then
    return '"' .. v:gsub('[%c"\\]', function(c)
      local m = {['"'] = '\\"', ['\\'] = '\\\\', ['\n'] = '\\n', ['\r'] = '\\r', ['\t'] = '\\t'}
      return m[c] or string.format("\\u%04x", c:byte())
    end) .. '"'
  elseif t == "number" or t == "boolean" then return tostring(v)
  elseif t == "nil" then return "null"
  elseif t == "table" then
    if #v > 0 or next(v) == nil then
      local out = {}
      for i = 1, #v do out[i] = jsonImpl(v[i]) end
      return "[" .. table.concat(out, ",") .. "]"
    end
    local out = {}
    for k, val in pairs(v) do out[#out + 1] = jsonImpl(tostring(k)) .. ":" .. jsonImpl(val) end
    return "{" .. table.concat(out, ",") .. "}"
  end
  error(tr("Kann Typ ") .. t .. tr(" nicht als JSON ausgeben"), 0)
end
textutils.serializeJSON = jsonImpl
textutils.serialiseJSON = jsonImpl

function textutils.tabulate(...)
  local rows, w = {}, 0
  for _, t in ipairs({...}) do
    if type(t) == "table" then for _, s in ipairs(t) do rows[#rows + 1] = tostring(s); w = math.max(w, #tostring(s)) end end
  end
  local tw = term.getSize()
  local cols = math.max(1, math.floor(tw / (w + 2)))
  for i, s in ipairs(rows) do
    write(s .. string.rep(" ", w + 2 - #s))
    if i % cols == 0 then print() end
  end
  if #rows % cols ~= 0 then print() end
end

function textutils.pagedPrint(text)
  local _, h = term.getSize()
  local lines = 0
  for line in (text .. "\n"):gmatch("(.-)\n") do
    print(line)
    lines = lines + 1
    if lines >= h - 2 then
      write(tr("Weiter mit beliebiger Taste ..."))
      os.pullEvent("key")
      term.clearLine(); local _, y = term.getCursorPos(); term.setCursorPos(1, y)
      lines = 0
    end
  end
end
