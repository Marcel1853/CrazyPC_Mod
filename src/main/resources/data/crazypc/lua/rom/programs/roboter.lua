-- Roboter: fertige Programme auf ein Medium legen, Daten abfragen und fernsteuern.
local tr = os.translate
local was, a, b = ...

local function hilfe()
  print(tr("roboter neu tunnel|baum|funk|bau [Laufwerk] - Programm auf ein Medium legen"))
  print(tr("roboter status [Nummer] [Schlüssel] - Strom, Fächer und Standort abfragen"))
  print(tr("roboter steuern [Nummer] [Schlüssel] - mit den Tasten fahren"))
end

if was == "neu" or was == "new" then
  a = ({tree = "baum", radio = "funk", build = "bau"})[a] or a
  local quelle, ziel = "/rom/roboter/" .. tostring(a) .. ".lua", (b or "disk") .. "/robot.lua"
  if not a or not fs.exists(quelle) then hilfe() return end
  if not fs.isDir(b or "disk") then printError(tr("Kein Medium im Laufwerk")) return end
  if fs.exists(ziel) then printError(tr("Diese Datei gibt es schon: ") .. ziel) return end
  fs.copy(quelle, ziel)
  print(tr("Fertig: ") .. ziel)
  print(tr("Oben in der Datei stehen die Einstellungen: ") .. "edit " .. ziel)
  return
elseif was ~= "status" and was ~= "steuern" and was ~= "drive" then
  hilfe()
  return
end

-- ------------------------------------------------------------------ Funk
if not enet.open() then printError(tr("Kein Funkgerät mit Strom angeschlossen")) return end
enet.setKey(b)
local ziel = tonumber(a)
if not ziel then
  local alle = {enet.lookup("roboter")}
  if #alle == 0 then printError(tr("Kein Roboter in Reichweite. Läuft dort das Programm funk?")) return end
  if #alle > 1 then print(tr("Gefunden: ") .. table.concat(alle, ", ")) end
  ziel = alle[1]
end

local nummer, status = 0, {}
local function schicken(daten)
  nummer = nummer + 1
  daten.nummer = nummer
  return enet.send(ziel, daten, "roboter")
end

local function strom()
  return status.maxEnergy and math.floor(status.energy / status.maxEnergy * 100) .. " %" or "?"
end

local function standort()
  if not status.x then return tr("unbekannt (kein GPS)") end
  local ungenau = status.error and status.error > 0 and " (+-" .. status.error .. ")" or ""
  return status.x .. " " .. status.y .. " " .. status.z .. ungenau
end

if was == "status" then
  schicken({art = "abfrage"})
  local bis = os.startTimer(5)
  while true do
    local e = {os.pullEvent()}
    if e[1] == "timer" and e[2] == bis then printError(tr("Der Roboter antwortet nicht")) break end
    if e[1] == "enet_message" and e[2] == ziel and type(e[3]) == "table" and type(e[3].status) == "table" then
      status = e[3].status
      print(tr("Roboter ") .. ziel)
      print(tr("Strom: ") .. strom())
      print(tr("Volle Fächer: ") .. status.usedSlots .. " / 16")
      print(tr("Blickrichtung: ") .. status.facing)
      print(tr("Standort: ") .. standort())
      break
    end
  end
  return
end

-- ------------------------------------------------------------------ Fernsteuerung
local tasten = {
  [keys.up] = {"forward"}, [keys.w] = {"forward"}, [keys.down] = {"back"}, [keys.s] = {"back"},
  [keys.left] = {"turnLeft"}, [keys.a] = {"turnLeft"}, [keys.right] = {"turnRight"}, [keys.d] = {"turnRight"},
  [keys.r] = {"up"}, [keys.f] = {"down"}, [keys.space] = {"dig"}, [keys.t] = {"dig", "up"}, [keys.g] = {"dig", "down"},
  [keys.p] = {"place"}, [keys.k] = {"attack"}, [keys.c] = {"collect"},
}
local wartet, frist, zeilen = nil, nil, {}

local function zeile(farbe, text)
  zeilen[#zeilen + 1] = {farbe, text}
  if #zeilen > 8 then table.remove(zeilen, 1) end
end

local function malen()
  term.setBackgroundColor(colors.black)
  term.clear()
  local y = 1
  local function schreibe(farbe, text)
    term.setCursorPos(1, y)
    term.setTextColor(farbe)
    term.write(text)
    y = y + 1
  end
  schreibe(colors.lightBlue, tr("Roboter ") .. ziel .. (wartet and "  ..." or ""))
  schreibe(colors.white, tr("Strom: ") .. strom() .. "   " .. tr("Volle Fächer: ") .. (status.usedSlots or "?") .. " / 16")
  schreibe(colors.white, tr("Standort: ") .. standort() .. "   " .. tr("Blickrichtung: ") .. (status.facing or "?"))
  y = y + 1
  schreibe(colors.lightGray, tr("Pfeiltasten oder WASD: fahren und drehen   R/F: hoch, runter"))
  schreibe(colors.lightGray, tr("Leertaste: abbauen   T/G: über und unter ihm abbauen   P: setzen"))
  schreibe(colors.lightGray, tr("K: zuschlagen   C: aufheben   Q: beenden"))
  y = y + 1
  for _, z in ipairs(zeilen) do schreibe(z[1], z[2]) end
end

schicken({art = "abfrage", dauernd = true})
malen()
while true do
  local e = {os.pullEvent()}
  if e[1] == "key" then
    if e[2] == keys.q then sleep(0.1) break end   -- das q selbst soll nicht in der Shell landen
    local t = tasten[e[2]]
    if t and not wartet then
      wartet = schicken({art = "befehl", befehl = t[1], a = t[2]}) and nummer or nil
      if wartet then frist = os.startTimer(30) else zeile(colors.red, tr("Keine Verbindung")) end
      malen()
    end
  elseif e[1] == "timer" and e[2] == frist then
    wartet, frist = nil, nil
    zeile(colors.red, tr("Der Roboter antwortet nicht"))
    malen()
  elseif e[1] == "enet_message" and e[2] == ziel and e[4] == "roboter" and type(e[3]) == "table" then
    local m = e[3]
    if type(m.status) == "table" then status = m.status end
    if m.nummer and m.nummer == wartet then
      if frist then os.cancelTimer(frist) end
      wartet, frist = nil, nil
      if m.ok == false then zeile(colors.orange, tostring(m.grund)) end
    end
    malen()
  end
end
term.setTextColor(colors.white)
term.clear()
term.setCursorPos(1, 1)
