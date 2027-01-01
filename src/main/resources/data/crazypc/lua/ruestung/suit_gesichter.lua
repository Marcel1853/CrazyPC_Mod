-- Gesichter für den Bildschirmhelm: Rüstungstaste 1 wechselt durch, zwei davon sind selbst gezeichnet und bewegen sich.
local tr = os.translate

-- Ein Bild besteht aus Zeilen mit Ziffern 0 bis f (Farben wie colors), Leerzeichen bleiben dunkel. Höchstens 36 × 28 Punkte.
local katze = {
  {"  1          1  ", " 111        111 ", "", "  33        33  ", "  33        33  ", "", "       66       ", "    0  00  0    ", "     00  00     "},
  {"  1          1  ", " 111        111 ", "", "                ", "  33        33  ", "", "       66       ", "    0  00  0    ", "     00  00     "},
}

-- Ein Punkt läuft über den Bildschirm; die Bilder rechnet das Programm einmal vorher aus.
local lauflicht = {}
for i = 1, 12 do
  local zeilen = {}
  for y = 1, 9 do zeilen[y] = "" end
  zeilen[5] = (" "):rep(i - 1) .. "eee" .. (" "):rep(12 - i)
  zeilen[6] = zeilen[5]
  lauflicht[i] = zeilen
end
for i = 11, 8, -1 do lauflicht[#lauflicht + 1] = lauflicht[i] end

local liste = {"auto", "happy", "heart", "angry", "Katze", "Lauflicht"}
local nummer = 1
while true do
  local name = liste[nummer]
  if name == "Katze" then suit.playFace(katze, 0.6)
  elseif name == "Lauflicht" then suit.playFace(lauflicht, 0.05)
  else suit.setFace(name) end
  suit.setLine(1, tr("Taste 1: Gesicht wechseln"), colors.lightGray)
  suit.setLine(2, tr("Gesicht: ") .. name, colors.lightBlue)
  local _, taste
  repeat _, taste = os.pullEvent("suit_key") until taste == 1
  nummer = nummer % #liste + 1
end
