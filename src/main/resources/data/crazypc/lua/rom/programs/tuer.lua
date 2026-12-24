-- Türsteuerung: öffnet bei bekannter Karte oder richtigem Code, lehnt alles andere ab.
-- Eigene Regeln? Kopieren mit 'cp /rom/programs/tuer.lua /meinetuer.lua' und 'erlaubt' ändern.
local tr = os.translate
local arg = ...
if arg == "autostart" then
  if fs.exists("/startup.lua") then printError(tr("startup.lua gibt es schon. Schreib dort hinein: shell.run('tuer')")) return end
  local h = fs.open("/startup.lua", "w")
  h.write("shell.run('tuer')\n")
  h.close()
  print(tr("Die Türsteuerung startet jetzt mit dem Computer."))
elseif arg then
  print(tr("Benutzung: tuer [autostart]"))
  return
end

-- passt = Karte ist angelernt oder Code stimmt; wert = Kartennummer oder Code
local function erlaubt(art, wert, spieler, passt)
  return passt
end

if not peripheral.find("card_reader") and not peripheral.find("keypad") then
  printError(tr("Kein Kartenleser oder Nummernpad gefunden"))
  return
end
print(tr("Türsteuerung läuft. Beenden mit Strg+T."))
while true do
  local e = {os.pullEvent()}
  local wert, spieler, passt, name
  if e[1] == "keycard" then
    wert, spieler, passt, name = e[2], e[4], e[5], e[6]
  elseif e[1] == "keypad" then
    wert, spieler, passt, name = e[2], e[3], e[4], e[5]
  end
  local schloss = name and peripheral.wrap(name)
  if schloss then
    local ok = erlaubt(e[1], wert, spieler, passt)
    pcall(function()
      if not ok then schloss.deny()
      elseif schloss.getTime() == 0 and schloss.isOpen() then schloss.close()
      else schloss.open() end
    end)
    print(spieler .. ": " .. (ok and tr("offen") or tr("abgelehnt")))
  end
end
