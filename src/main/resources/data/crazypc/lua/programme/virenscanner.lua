-- CrazyShield Virenscanner – liest nur Dateinamen und ändert nichts.
local tr = os.translate
local function color(c) if term.isColor() then term.setTextColor(c) end end

local function say(text, c)
  color(c or colors.white)
  print(text)
end

local function main()
  term.clear()
  term.setCursorPos(1, 1)
  say(tr("CrazyShield Virenscanner"), colors.cyan)
  say(tr("Alle Dateien werden geprüft ..."), colors.lightGray)
  local names = {}
  for _, dir in ipairs{"", "rom/programs", "rom/apis"} do
    for _, name in ipairs(fs.list(dir)) do names[#names + 1] = fs.combine(dir, name) end
  end
  local w = term.getSize()
  for i, name in ipairs(names) do
    term.setCursorPos(1, 4)
    term.clearLine()
    color(colors.gray)
    term.write((("%3d %%  %s"):format(i * 100 // #names, name)):sub(1, w))
    sleep(0.08)
  end
  print()
  sleep(1)
  say(tr("Dateien sauber: ") .. #names, colors.lime)
  sleep(1)
  say("1 VIRUS GEFUNDEN!", colors.red)
  say(tr("Er sitzt direkt vor dem Bildschirm."))
  say(tr("Klick auf den Bildschirm, um ihn zu sehen."), colors.lightGray)
  -- Mausklick: das letzte Feld ist der Spielername
  local who = "Du"
  while true do
    local ev = table.pack(os.pullEvent())
    if ev[1] == "mouse_click" then who = ev[7] or who break end
    if ev[1] == "key" then break end
  end
  say("")
  say(tr("Name des Virus: ") .. who, colors.orange)
  sleep(1.5)
  say(tr("Entfernen nicht möglich: Virus hat zu viel Charme."), colors.lime)
end

local ok, err = pcall(main)
color(colors.white)
if not ok then
  print()
  if not tostring(err):find(tr("Abgebrochen")) then printError(err) end
end
