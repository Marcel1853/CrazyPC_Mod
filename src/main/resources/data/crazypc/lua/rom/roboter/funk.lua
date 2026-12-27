-- Funksteuerung: Der Roboter nimmt Befehle an und schickt Daten zurück. Braucht ein Funkmodul.
-- Am PC: roboter steuern
local schluessel = nil   -- gleicher Text wie am PC, zum Beispiel "geheim"
local melden = 10        -- alle so viele Sekunden von selbst melden, 0 = nur auf Anfrage

local tr = os.translate
local erlaubt = {}
for _, name in ipairs({"forward", "back", "up", "down", "turnLeft", "turnRight", "dig", "place", "attack",
  "put", "take", "drop", "collect", "select", "inspect", "scan", "getItem", "getEntities"}) do erlaubt[name] = true end

enet.setKey(schluessel)
while not enet.open() do
  print(tr("Kein Funkmodul gefunden"))
  sleep(5)
end
local id = os.getComputerID()
enet.host("roboter", "roboter" .. id)
print(tr("Bereit. Meine Nummer: ") .. id)

local chef   -- wer zuletzt etwas wollte, bekommt die Meldungen
local function senden(an, daten)
  daten.status = robot.getStatus()
  pcall(enet.send, an, daten, "roboter")
end

local uhr = melden > 0 and os.startTimer(melden)
while true do
  local e = {os.pullEvent()}
  if e[1] == "timer" and e[2] == uhr then
    if chef then senden(chef, {art = "meldung"}) end
    uhr = os.startTimer(melden)
  elseif e[1] == "enet_message" and e[4] == "roboter" and type(e[3]) == "table" then
    local von, b = e[2], e[3]
    if b.art == "abfrage" then
      if b.dauernd then chef = von end
      senden(von, {art = "antwort", nummer = b.nummer, ok = true})
    elseif b.art == "befehl" and erlaubt[b.befehl] then
      chef = von
      local lief, ergebnis, grund = pcall(robot[b.befehl], b.a, b.b)
      if not lief then ergebnis, grund = false, ergebnis end
      print(b.befehl .. ": " .. (ergebnis == false and tostring(grund) or "ok"))
      senden(von, {art = "antwort", nummer = b.nummer, ok = ergebnis ~= false, ergebnis = ergebnis, grund = grund})
    end
  end
end
