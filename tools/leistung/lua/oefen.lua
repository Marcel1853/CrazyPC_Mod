-- Ein PC steuert 15 Reihen mit je 20 Schmelzöfen: füllen von West nach Ost, einschalten, Barren zurück ins Lager
local RUNDEN, JE_PLATZ = 2, 12
local ERZ = {"minecraft:raw_iron", "minecraft:raw_copper"}
local BARREN = {"minecraft:iron_ingot", "minecraft:copper_ingot"}
local function sag(t)
  print(t)
  local f = fs.open("log.txt", "a") f.write(string.format("%.1f %s\n", os.clock(), t)) f.close()
end
fs.delete("log.txt")
sleep(2)
local mon, reihen, stand, lage = peripheral.find("monitor"), {}, {}, "Ich suche die Oefen ..."
if mon then mon.setTextScale(1) end
-- Anzeige: oben, was der PC gerade macht, darunter je Reihe Stufe, Runde, Balken und Barren
local function zeige()
  if not mon then return end
  local w = mon.getSize()
  local function zeile(y, t, f)
    f = f or colors.white
    if stand[y] == t .. f then return end   -- jeder Aufruf kostet den PC einen Tick: nur Neues schreiben
    stand[y] = t .. f
    mon.setCursorPos(1, y) mon.setTextColor(f) mon.write((t .. string.rep(" ", w)):sub(1, w))
  end
  zeile(1, "Schmelzofen-Steuerung", colors.cyan)
  zeile(2, lage, colors.yellow)
  for i, r in ipairs(reihen) do
    local soll = RUNDEN * r.menge * #r.oefen
    local teil = math.floor(10 * (r.da or 0) / soll)
    zeile(i + 3, string.format("%2d St.%d R%d ", i, r.stufe, r.runde) .. string.rep("#", teil) .. string.rep("-", 10 - teil) .. " " .. (r.da or 0),
      r.fertig and colors.lime or r.runde > 0 and colors.orange or colors.lightGray)
  end
end
zeige()
local pipes, oefen = {peripheral.find("item_pipe")}, {peripheral.find("smelter")}
local function nummer(p) return tonumber(peripheral.getName(p):match("%d+$")) end
table.sort(pipes, function(a, b) return nummer(a) < nummer(b) end)
table.sort(oefen, function(a, b) return nummer(a) < nummer(b) end)
sag("GEFUNDEN " .. #pipes .. " Reihen, " .. #oefen .. " Oefen")

for _, p in ipairs(pipes) do
  local r = {pipe = p, oefen = {}, erz = {}, raus = {}, runde = 0}
  for _, o in ipairs(p.getPlaces()) do
    local stufe = o.block:match("smelter_port_(%d)")
    if stufe then
      r.stufe = tonumber(stufe)
      r.oefen[#r.oefen + 1] = o.name
    elseif not o.extract then r.raus[#r.raus + 1] = o.name
    else
      for _, e in pairs(p.list(o.name)) do
        if e.name == "minecraft:coal" then r.kohle = o.name else r.erz[e.name] = o.name end
        break
      end
    end
  end
  table.sort(r.oefen, function(a, b) return tonumber(a:match("%d+$")) < tonumber(b:match("%d+$")) end)
  r.menge = r.stufe * 2 * JE_PLATZ
  reihen[#reihen + 1] = r
  sag("REIHE " .. #reihen .. " Stufe " .. r.stufe .. ": " .. #r.oefen .. " Oefen, Lager " .. #r.raus)
end

local function schicke(r, von, nach, was, n)
  local versuche = 0
  while n > 0 do
    local k = r.pipe.move(von, nach, was, n)
    n = n - k
    if k == 0 then
      versuche = versuche + 1
      if versuche > 40 then sag("FEHLER " .. was .. " geht nicht nach " .. nach) return end
      sleep(0.25)
    end
  end
end

local function fuelle(r)
  r.runde = r.runde + 1
  zeige()
  for i, o in ipairs(r.oefen) do
    if r.kohle then schicke(r, r.kohle, o, "minecraft:coal", r.menge / 8) end
    local e = ERZ[(i + r.runde) % 2 + 1]
    schicke(r, r.erz[e], o, e, r.menge)
  end
end

local function alle(an) for _, o in ipairs(oefen) do o.setEnabled(an) end end
lage = "Alle Oefen ausschalten" zeige()
alle(false) sag("AUS")
for i, r in ipairs(reihen) do lage = "Fuelle Reihe " .. i zeige() fuelle(r) end
sag("GEFUELLT")
lage = "Alle Oefen einschalten" zeige()
alle(true) sag("AN")
lage = "Schmelzen und einsammeln"

local fertig = 0
while fertig < #reihen do
  for i, r in ipairs(reihen) do
    if not r.fertig then
      local da = 0
      for k, b in ipairs(BARREN) do
        r.pipe.move("*", r.raus[k], b)
        da = da + r.pipe.count(b, r.raus[k])
      end
      r.da = da
      zeige()
      if da >= r.runde * r.menge * #r.oefen then
        sag("REIHE " .. i .. " Runde " .. r.runde .. ": " .. da .. " Barren")
        if r.runde < RUNDEN then fuelle(r) else r.fertig = true fertig = fertig + 1 end
      end
    end
  end
end
local summe = 0
for _, r in ipairs(reihen) do for k, b in ipairs(BARREN) do summe = summe + r.pipe.count(b, r.raus[k]) end end
lage = "Fertig: " .. summe .. " Barren" zeige()
sag("FERTIG " .. summe .. " Barren")
