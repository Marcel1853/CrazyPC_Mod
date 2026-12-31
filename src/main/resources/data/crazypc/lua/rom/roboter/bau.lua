-- Baut den eingesteckten Bauplan auf. Mit Absicht einfach und langsam: ein schnelles Programm schreibst du selbst.
-- Aufbau: Kiste mit dem Material, davor der Roboter mit dem Gesicht zur Kiste, beide neben dem Bauplatz.
-- Ein Stromkabel oder eine Powercell neben dem Roboter lädt ihn zwischendurch auf.
-- Fehlt Material, lässt er die Blöcke aus. Leg es nach und starte ihn neu, dann holt er sie nach.
local merken = "bau.txt"   -- hier steht, wo die Kiste ist, falls er mittendrin neu startet

local tr = os.translate
local plan, problem = robot.getPlan()
if not plan then print(problem) return end

-- ------------------------------------------------------------------ Fahren
local seiten = {north = 0, east = 1, south = 2, west = 3}
local function drehen(ziel)
  local n = (seiten[ziel] - seiten[robot.getFacing()]) % 4
  if n == 3 then robot.turnLeft() else for _ = 1, n do robot.turnRight() end end
end

local function strom()
  if robot.getEnergy() >= 500 then return end
  print(tr("Warte auf Strom"))
  while robot.getEnergy() < 500 do sleep(5) end
end

local function schritt(was, seite)
  local ok, grund
  for _ = 1, 5 do
    strom()
    ok, grund = robot[was]()
    if ok then return true end
    if robot.inspect(seite) then break end
    sleep(1)   -- da steht nur jemand
  end
  return false, grund
end

-- Er merkt sich seinen Weg: Steckt er unter einem Dach fest, fährt er zurück, bis er wieder steigen kann.
local oben, spur, gegen = plan.height + 2, {}, {up = "down", down = "up"}

local function gehen(was, seite)
  local ok, grund = schritt(was, seite)
  if ok then
    spur[#spur + 1] = was == "forward" and robot.getFacing() or was
    if #spur > 500 then table.remove(spur, 1) end
  end
  return ok, grund
end

local function zurueck()
  while #spur > 0 do
    local s, ok = table.remove(spur), nil
    if gegen[s] then ok = schritt(gegen[s], gegen[s])
    else
      drehen(s)
      ok = schritt("back", "back")
      if ok then return true end
    end
    if not ok then return false end
  end
  return false
end

local function freikommen()
  while true do
    local p = robot.getPlan()
    if not p then return false end
    if p.y >= oben then return true end
    if not gehen("up", "up") and not zurueck() then return false end
  end
end

-- Koordinaten zählen im Bauplan ab 1. Hindernisse überfliegt er.
local function fahren(x, y, z)
  local befreit = false
  while true do
    local p = robot.getPlan()
    if not p then return false, tr("Kein Bauplan eingesteckt") end
    local ok, grund = true, nil
    if p.y < y then ok, grund = gehen("up", "up")
    elseif p.x ~= x or p.z ~= z then
      drehen(p.x < x and "east" or p.x > x and "west" or p.z < z and "south" or "north")
      ok, grund = gehen("forward", "front")
      if not ok and p.y < oben + 64 then ok = gehen("up", "up") end
    elseif p.y > y then
      ok, grund = gehen("down", "down")
      if not ok then return false, grund end
    else return true end
    if not ok then
      if befreit or not freikommen() then return false, grund end
      befreit = true
    end
  end
end

-- ------------------------------------------------------------------ Kiste
local function drin(x, y, z)
  return x >= 1 and y >= 1 and z >= 1 and x <= plan.width and y <= plan.height and z <= plan.length
end

local zuhause
local kiste = peripheral.wrap("front")
if kiste and kiste.list and not drin(plan.x, plan.y, plan.z) then
  zuhause = {x = plan.originX + plan.x, y = plan.originY + plan.y, z = plan.originZ + plan.z, seite = robot.getFacing()}
  local f = fs.open(merken, "w")
  f.write(textutils.serialize(zuhause))
  f.close()
elseif fs.exists(merken) then
  local f = fs.open(merken, "r")
  zuhause = textutils.unserialize(f.readAll())
  f.close()
end
if not zuhause then
  print(tr("Stell den Roboter neben den Bauplatz, mit dem Gesicht zu einer Kiste"))
  return
end

local vorrat, fehlt = {}, {}

local function zaehlen()
  vorrat = {}
  for i = 1, 16 do
    local s = robot.getItem(i)
    if s then vorrat[s.name] = (vorrat[s.name] or 0) + s.count end
  end
end

local function heim()
  local ok, grund = fahren(zuhause.x - plan.originX, zuhause.y - plan.originY, zuhause.z - plan.originZ)
  if ok then drehen(zuhause.seite) end
  return ok, grund
end

-- Geht der Strom zur Neige, lädt er neben der Kiste. Dort braucht er ein Kabel oder eine Powercell.
local function laden()
  if robot.getEnergy() >= 10000 then return true end
  local ok, grund = heim()
  if not ok then return false, grund end
  local ziel = robot.getMaxEnergy() * 0.9
  if robot.getEnergy() < ziel then print(tr("Lädt neben der Kiste")) end
  while robot.getEnergy() < ziel do sleep(5) end
  return true
end

-- Räumt alles in die Kiste und nimmt mit, was ab hier in dieser Schicht gebraucht wird.
local function nachschub(offen, ab)
  local ok, grund = heim()
  if not ok then return false, grund end
  for i = 1, 16 do
    robot.select(i)
    if robot.getItem() then robot.put("front") end
  end
  local liste, menge = {}, {}
  for i = ab, #offen do
    for name, n in pairs(offen[i].items) do
      if not menge[name] then liste[#liste + 1] = name end
      menge[name] = (menge[name] or 0) + n
    end
  end
  for i = 1, math.min(#liste, 12) do
    local name = liste[i]
    if not fehlt[name] and not robot.take("front", math.min(menge[name], 256), name) and robot.getStatus().usedSlots < 16 then
      fehlt[name] = 0
      print(tr("Nicht in der Kiste: ") .. name)
    end
  end
  zaehlen()
  return true
end

-- ------------------------------------------------------------------ Bauen
local function reicht(block)
  for name, n in pairs(block.items) do if (vorrat[name] or 0) < n then return false end end
  return true
end

local function aussichtslos(block)
  for name, n in pairs(block.items) do if fehlt[name] and (vorrat[name] or 0) < n then return true end end
  return false
end

-- Von oben steht ihm nichts Gebautes im Weg. Ist dort schon etwas, versucht er es von den Seiten und von unten.
local wege = {{0, 0, 2, "down", 2}}
for weit = 2, 1, -1 do
  for _, w in ipairs({{0, 1, "north"}, {0, -1, "south"}, {1, 0, "west"}, {-1, 0, "east"}}) do
    wege[#wege + 1] = {w[1] * weit, w[2] * weit, 0, "front", weit, w[3]}
  end
end
wege[#wege + 1] = {0, 0, -1, "up", 1}

local function setzen(block, versuche)
  local erster
  for i = 1, versuche do
    local w = wege[i]
    local ok, grund = fahren(block.x + w[1], block.y + w[3], block.z + w[2])
    if ok then
      if w[6] then drehen(w[6]) end
      ok, grund = robot.build(w[4], w[5])
    end
    if ok then return true end
    erster = erster or grund
  end
  return false, erster
end

local gebaut, probleme, heimweg = 0, {}, nil
zaehlen()
print(tr("Baue: ") .. plan.name)
for y = 1, plan.height do
  local runde, schlecht, fertig = 1, nil, {}
  while true do   -- noch einmal, solange etwas dazukommt: Manches hält erst mit seinen Nachbarn
    local offen, grund = robot.getPlanLayer(y)
    if not offen then print(grund) return end
    local nochmal, vorher = false, gebaut
    schlecht = {}
    for i, block in ipairs(offen) do
      local ok, warum = false, tr("Das kann der Roboter nicht bauen: ") .. block.displayName
      local stelle = block.x .. " " .. block.z
      if fertig[stelle] then warum = tr("Der Block verschwindet wieder: ") .. block.displayName   -- nicht noch mehr Material verbrauchen
      elseif block.possible then
        ok, heimweg = laden()
        if ok and not reicht(block) and not aussichtslos(block) then ok, heimweg = nachschub(offen, i) end
        if not ok then print(tr("Der Weg zur Kiste ist versperrt: ") .. tostring(heimweg)) return end
        if reicht(block) then
          ok, warum = setzen(block, runde == 1 and 1 or #wege)
          if ok then
            gebaut, fertig[stelle] = gebaut + 1, true
            for name, n in pairs(block.items) do vorrat[name] = vorrat[name] - n end
          else nochmal = true end
        else
          ok, warum = false, nil
          if runde == 1 then
            for name, n in pairs(block.items) do if (vorrat[name] or 0) < n then fehlt[name] = (fehlt[name] or 0) + n end end
          end
        end
      end
      if not ok and warum then
        schlecht[#schlecht + 1] = (plan.originX + block.x - 1) .. " " .. (plan.originY + y - 1) .. " " .. (plan.originZ + block.z - 1) .. ": " .. warum
      end
    end
    if not nochmal or runde > 1 and gebaut == vorher then break end
    runde = runde + 1
  end
  for _, p in ipairs(schlecht) do probleme[#probleme + 1] = p end
  print(tr("Schicht ") .. y .. "/" .. plan.height)
end
heim()

-- ------------------------------------------------------------------ Bericht
print(tr("Gebaut: ") .. gebaut)
for name, n in pairs(fehlt) do if n > 0 then print(tr("Fehlt: ") .. n .. " x " .. name) end end
if #probleme > 0 then
  local tab = robot.tab(tr("Probleme"))
  for _, p in ipairs(probleme) do tab.print(p) end
  print(tr("Nicht gebaut, siehe Tab „Probleme“: ") .. #probleme)
end
