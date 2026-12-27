-- GPS: Position zeigen oder die Signale der angeschlossenen Stationen über Funk senden.
local tr = os.translate
local was, wie = ...

if not was or was == "locate" then
  local x, y, z, genau = gps.locate()
  if not x then printError(genau or tr("Kein GPS-Empfang")) return end
  print(x .. " " .. y .. " " .. z .. (genau > 0 and " (+-" .. genau .. ")" or ""))
  print(tr("Empfangene Stationen: ") .. gps.getStations())
  return
elseif was ~= "senden" and was ~= "send" then
  print(tr("gps - Position zeigen"))
  print(tr("gps senden [autostart] - Stationen am Kabel über Funk senden"))
  return
end

if wie == "autostart" then
  if fs.exists("/startup.lua") then printError(tr("startup.lua gibt es schon. Schreib dort hinein: shell.run('gps', 'senden')")) return end
  local h = fs.open("/startup.lua", "w")
  h.write("shell.run('gps', 'senden')\n")
  h.close()
  print(tr("Der Computer sendet jetzt nach jedem Start."))
end

local zustand = {running = tr("läuft"), warming = tr("Atomuhr wärmt auf"), no_power = tr("kein Strom"), no_sky = tr("kein freier Himmel"), missing = tr("Bauteile fehlen"), other = tr("Hier steht schon ein Steuerpult")}
local function malen()
  local ok, grund = gps.broadcast(true)   -- jedes Mal neu: Stationen und Funkgeräte können dazukommen
  local s, laufen = {peripheral.find("gps_station")}, 0
  term.setBackgroundColor(colors.black)
  term.clear()
  term.setCursorPos(1, 1)
  local zeilen = {}
  for i, d in ipairs(s) do
    local da, st = pcall(d.getStatus)
    st = da and st or "missing"
    if st == "running" then laufen = laufen + 1 end
    zeilen[i] = {st == "running" and colors.lime or colors.orange, i .. ": " .. (zustand[st] or st) .. (st == "warming" and " " .. d.getWarmth() .. " %" or "")}
  end
  term.setTextColor(ok and laufen > 0 and colors.lime or colors.orange)
  print(ok and laufen > 0 and tr("GPS wird gesendet") or tr("GPS wird nicht gesendet"))
  if not ok then print(grund) end
  term.setTextColor(colors.white)
  print(tr("Stationen am Kabel: ") .. #s)
  for _, z in ipairs(zeilen) do term.setTextColor(z[1]) print(z[2]) end
  term.setTextColor(colors.lightGray)
  print(tr("Beenden mit Strg+T."))
end

local _, fehler = pcall(function()
  while true do malen() sleep(3) end
end)
gps.broadcast(false)
term.setTextColor(colors.white)
print(tr("GPS wird nicht gesendet"))
if not tostring(fehler):find(tr("Abgebrochen"), 1, true) then printError(fehler) end
