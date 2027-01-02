-- Bequeme Funktionen über den Grundfunktionen aus Java. Wer was darf, prüft allein Java.
local tr = os.translate
local raw = web
web = {allowed = raw.allowed, left = raw.left, encode = raw.encode, guest = raw.guest}

local function need(v, name) if type(v) ~= "string" then error(tr("Adresse fehlt: ") .. name, 3) end end

-- Hängt Werte an eine Adresse: web.link("beispiel.de/suche", {q = "roter Stein"})
function web.link(address, values)
  need(address, "web.link")
  local keys, out = {}, {}
  for k in pairs(values or {}) do keys[#keys + 1] = k end
  table.sort(keys, function(a, b) return tostring(a) < tostring(b) end)
  for _, k in ipairs(keys) do out[#out + 1] = raw.encode(tostring(k)) .. "=" .. raw.encode(tostring(values[k])) end
  if #out == 0 then return address end
  return address .. (address:find("?", 1, true) and "&" or "?") .. table.concat(out, "&")
end

-- Tabellen gehen als JSON hinaus
local function pack(options)
  local o = {}
  for k, v in pairs(options or {}) do o[k] = v end
  if type(o.data) == "table" then
    o.data = textutils.serializeJSON(o.data)
    local h, known = {}, false
    for k, v in pairs(o.headers or {}) do
      h[k] = v
      known = known or tostring(k):lower() == "content-type"
    end
    if not known then h["Content-Type"] = "application/json" end
    o.headers = h
  elseif o.data ~= nil then
    o.data = tostring(o.data)
  end
  return o
end

local binary = {}

-- Fragt an, ohne zu warten: Nummer oder nil und Grund. Später kommt das Ereignis "web_answer", Nummer
function web.start(address, options)
  need(address, "web.start")
  local o = pack(options)
  local id, err = raw.start(address, o)
  if id and o.binary then binary[id] = true end
  return id, err
end

-- Antwort abholen: Tabelle, nil und Grund, oder false, solange sie noch unterwegs ist
function web.answer(id)
  local a, err = raw.take(id, binary[id] == true)
  if a == false then return false end
  binary[id] = nil
  if a then a.json = function() return textutils.unserializeJSON(a.text) end end
  return a, err
end

local function wait(id, err)
  if not id then return nil, err end
  while true do
    local a, e = web.answer(id)
    if a ~= false then return a, e end
    os.pullEvent()
  end
end

-- Lesen und auf die Antwort warten
function web.get(address, options)
  need(address, "web.get")
  return wait(web.start(address, options))
end

-- Daten schicken (Text oder Tabelle) und auf die Antwort warten
function web.send(address, data, options)
  need(address, "web.send")
  local o = {method = "POST"}
  for k, v in pairs(options or {}) do o[k] = v end
  o.data = data
  return wait(web.start(address, o))
end

-- Antwort als Datei speichern: true oder nil und Grund
function web.save(address, path, options)
  need(address, "web.save")
  if type(path) ~= "string" then error(tr("web.save: Datei fehlt"), 2) end
  local a, err = web.get(address, options)
  if not a then return nil, err end
  if not a.ok then return nil, tr("Seite antwortet mit Fehler ") .. a.code end
  local f, e = fs.open(path, "w")
  if not f then return nil, e end
  f.write(a.text)
  f.close()
  return true
end

-- Dauerverbindung (WebSocket): Verbindung oder nil und Grund
function web.connect(address, headers)
  need(address, "web.connect")
  local id, err = raw.connect(address, headers)
  if not id then return nil, err end
  local link = {id = id}

  -- Nächste Nachricht; ohne Zeitangabe wird gewartet. nil und Grund, wenn nichts kam oder die Verbindung zu ist
  function link.receive(seconds)
    local timer = seconds and seconds > 0 and os.startTimer(seconds)
    while true do
      local text, info = raw.poll(id)
      if text ~= false then
        if timer then os.cancelTimer(timer) end
        return text, info
      end
      if seconds and seconds <= 0 then return nil, tr("Nichts da") end
      local ev, a = os.pullEvent()
      if timer and ev == "timer" and a == timer then return nil, tr("Zeit abgelaufen") end
    end
  end

  function link.send(data, bin)
    if type(data) == "table" then data = textutils.serializeJSON(data) end
    return raw.transmit(id, tostring(data), bin == true)
  end

  function link.isOpen() return raw.state(id) == "open" end

  function link.close() return raw.hangup(id) end

  while true do
    local state, why = raw.state(id)
    if state == "open" then return link end
    if state ~= "wait" then return nil, why end
    os.pullEvent()
  end
end
