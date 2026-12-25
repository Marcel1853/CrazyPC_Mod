-- Liest JSON, z. B. Antworten aus dem Internet. Liefert den Wert oder nil und den Grund.
local tr = os.translate
local ESCAPE = {b = "\b", f = "\f", n = "\n", r = "\r", t = "\t", ['"'] = '"', ["\\"] = "\\", ["/"] = "/"}
local WORDS = {["true"] = true, ["false"] = false}

local function fail(pos) error({json = tr("Fehler im JSON an Stelle ") .. pos}, 0) end

local function text(s, pos)
  local out = {}
  while true do
    local stop = s:find('["\\]', pos)
    if not stop then fail(#s) end
    out[#out + 1] = s:sub(pos, stop - 1)
    if s:sub(stop, stop) == '"' then return table.concat(out), stop + 1 end
    local c = s:sub(stop + 1, stop + 1)
    if c == "u" then
      local hex = s:match("^%x%x%x%x", stop + 2)
      if not hex then fail(stop) end
      local n = tonumber(hex, 16)
      pos = stop + 6
      -- Emojis stehen als zwei Hälften da
      local low = n >= 0xD800 and n < 0xDC00 and s:match("^\\u([dD][c-fC-F]%x%x)", pos)
      if low then n, pos = 0x10000 + (n - 0xD800) * 0x400 + tonumber(low, 16) - 0xDC00, pos + 6 end
      out[#out + 1] = unicode.char(n)
    else
      if not ESCAPE[c] then fail(stop) end
      out[#out + 1] = ESCAPE[c]
      pos = stop + 2
    end
  end
end

local value

local function skip(s, pos) return s:find("[^ \t\r\n]", pos) or #s + 1 end

-- Liste oder Objekt: Einträge mit Komma bis zum Endzeichen
local function entries(s, pos, close, depth, add)
  if depth > 50 then fail(pos) end
  pos = skip(s, pos)
  if s:sub(pos, pos) == close then return pos + 1 end
  while true do
    pos = skip(s, add(skip(s, pos)))
    local c = s:sub(pos, pos)
    if c == close then return pos + 1 end
    if c ~= "," then fail(pos) end
    pos = pos + 1
  end
end

function value(s, pos, depth)
  local c = s:sub(pos, pos)
  if c == '"' then return text(s, pos + 1) end
  if c == "{" or c == "[" then
    local t, n = {}, 0
    if c == "[" then
      return t, entries(s, pos + 1, "]", depth, function(p)
        n = n + 1
        t[n], p = value(s, p, depth + 1)
        return p
      end)
    end
    return t, entries(s, pos + 1, "}", depth, function(p)
      if s:sub(p, p) ~= '"' then fail(p) end
      local key
      key, p = text(s, p + 1)
      p = skip(s, p)
      if s:sub(p, p) ~= ":" then fail(p) end
      t[key], p = value(s, skip(s, p + 1), depth + 1)
      return p
    end)
  end
  local word = s:match("^%a+", pos)
  if word == "null" then return nil, pos + 4 end
  if WORDS[word] ~= nil then return WORDS[word], pos + #word end
  local number = s:match("^-?%d+%.?%d*[eE]?[+-]?%d*", pos)
  local n = number and tonumber(number)
  if not n then fail(pos) end
  return n, pos + #number
end

function textutils.unserializeJSON(s)
  if type(s) ~= "string" then error(tr("unserializeJSON: Text erwartet"), 2) end
  local ok, v, pos = pcall(value, s, skip(s, 1), 1)
  if ok and skip(s, pos) <= #s then ok, v = false, {json = tr("Fehler im JSON an Stelle ") .. pos} end
  if ok then return v end
  return nil, type(v) == "table" and v.json or tostring(v)
end
textutils.unserialiseJSON = textutils.unserializeJSON
