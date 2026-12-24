-- CrazyOS Update-Assistent – ändert nichts am Computer.
local tr = os.translate
local function color(c) if term.isColor() then term.setTextColor(c) end end
local w = term.getSize()

local function show(percent, text)
  term.setCursorPos(2, 4)
  color(colors.lightBlue)
  local len = w - 10
  local full = math.floor(len * percent / 100)
  term.write(("#"):rep(full) .. ("-"):rep(len - full) .. (" %3d %%"):format(percent))
  term.setCursorPos(2, 6)
  term.clearLine()
  color(colors.white)
  term.write(text)
end

local STEPS = {
  {5, tr("Noch 3 Minuten")}, {12, tr("Noch 2 Minuten")}, {30, tr("Noch 1 Minute")}, {31, tr("Noch 47 Minuten")}, {31, tr("Noch 7 Jahre")},
  {64, tr("Noch 4 Sekunden")}, {64, tr("Noch 4 Sekunden (diesmal wirklich)")}, {88, tr("Update für das Update wird geladen")},
  {42, tr("Moment, da fehlte noch was")}, {97, tr("Bitte nicht ausschalten. Und nicht pusten.")}, {99, tr("Letzter Schritt 1 von 58")}, {100, tr("Fertig!")},
}

local function main()
  term.clear()
  term.setCursorPos(2, 2)
  color(colors.lightBlue)
  term.write(tr("CrazyOS wird aktualisiert"))
  local now = 0
  for _, step in ipairs(STEPS) do
    local dir = step[1] >= now and 1 or -1
    for p = now, step[1], dir do
      show(p, step[2])
      sleep(0.04)
    end
    now = step[1]
    sleep(1.6)
  end
  show(100, tr("CrazyOS war schon aktuell. Schön, dass du gewartet hast."))
end

local ok, err = pcall(main)
color(colors.white)
term.setCursorPos(1, 8)
if not ok and not tostring(err):find(tr("Abgebrochen")) then printError(err) end
