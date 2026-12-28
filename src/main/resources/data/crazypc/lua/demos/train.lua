-- Beispiel für die Automatik-Lok: alle Bahnhöfe der Reihe nach, an jedem kurz warten.
-- Stick in die Lok stecken (Rechtsklick, Programm öffnen) und Start drücken. Gern ändern!
local tr = os.translate
local warten = 5      -- Sekunden je Bahnhof
local tempo = 60      -- Prozent

print(tr("Angekuppelt: ") .. train.couple())
while true do
  local ziele = train.getStations()
  if #ziele == 0 then print(tr("Kein Bahnhof gefunden")) sleep(5) end
  for _, bahnhof in ipairs(ziele) do
    print("-> " .. bahnhof.name)
    local da, grund = train.goTo(bahnhof.name, tempo)
    if da then
      local ladung, voll = train.getCargo()
      print(string.format(tr("Angekommen, Ladung %d %%"), voll))
      sleep(warten)
    else
      printError(grund)
      sleep(1)
    end
  end
end
