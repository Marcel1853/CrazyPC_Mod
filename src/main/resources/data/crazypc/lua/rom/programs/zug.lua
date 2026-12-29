-- Züge an der Zugleitstelle: ansehen, losschicken und Fahrpläne geben.
local tr = os.translate
local z = peripheral.find("train_control")
if not z then printError(tr("Keine Zugleitstelle angeschlossen")) return end
local was, a, b = ...
local zustand = {derailed = tr("nicht auf Schienen"), no_power = tr("kein Strom"), waiting = tr("wartet"), driving = tr("fährt"), stopped = tr("steht"),
  unloaded = tr("Strecke nicht geladen"), blocked = tr("Lore im Weg"), rail_stop = tr("hält an der Halteschiene")}

local function hilfe()
  print(tr("zug - alle Züge und Bahnhöfe zeigen"))
  print(tr("zug nach <Bahnhof> [Zug] - hinfahren"))
  print(tr("zug stop [Zug] - anhalten"))
  print(tr("zug plan [Zug] - Fahrplan eingeben"))
  print(tr("zug name <Name> [Zug] - Lok benennen"))
end

local function versuche(f, ...)
  local ok, fehler = pcall(f, ...)
  if ok then print(tr("Fertig")) else printError(fehler) end
end

if not was then
  local zuege, orte = z.getTrains(), z.getStations()
  term.setTextColor(colors.yellow) print(tr("Züge: ") .. #zuege) term.setTextColor(colors.white)
  for _, t in ipairs(zuege) do
    print(t.name .. "  " .. (zustand[t.state] or t.state) .. (t.station ~= "" and "  " .. t.station or t.target ~= "" and "  > " .. t.target or ""))
    term.setTextColor(colors.lightGray)
    print("  " .. tr("Akku ") .. math.floor(t.energy / t.capacity * 100) .. " %  " .. tr("Loren ") .. #t.wagons .. "  " .. t.x .. " " .. t.y .. " " .. t.z)
    term.setTextColor(colors.white)
  end
  term.setTextColor(colors.yellow) print(tr("Bahnhöfe: ") .. #orte) term.setTextColor(colors.white)
  for _, o in ipairs(orte) do print(o.name .. "  " .. o.energy .. " FE" .. (o.train and "  " .. o.train or "")) end
  print(tr("Mehr mit: ") .. "zug hilfe")
elseif was == "nach" or was == "to" then
  if not a then hilfe() return end
  versuche(z.sendTo, b, a)
elseif was == "stop" then
  versuche(z.stop, a)
elseif was == "name" then
  if not a then hilfe() return end
  versuche(z.setName, b, a)
elseif was == "plan" then
  local plan = {}
  print(tr("Bahnhöfe der Reihe nach eingeben, leere Zeile beendet."))
  while #plan < 32 do
    write(#plan + 1 .. ": ")
    local ort = read()
    if ort == "" then break end
    write(tr("Warten (Sekunden, voll oder leer): "))
    local w = read()
    plan[#plan + 1] = {station = ort, wait = (w == "voll" or w == "full") and "full" or (w == "leer" or w == "empty") and "empty" or tonumber(w) or 5}
  end
  if #plan > 0 then versuche(z.setTimetable, a, plan) end
else
  hilfe()
end
