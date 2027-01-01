-- Disko: völlig unnötig, bunt und stolz darauf. Rüstungstaste 1 schaltet sie ein und aus.
local tr = os.translate
local bilder = {}
for i = 1, 16 do
  local bild = {}
  for y = 1, 14 do
    local zeile = {}
    for x = 1, 18 do zeile[x] = math.random(3) == 1 and ("%x"):format(math.random(0, 14)) or " " end
    bild[y] = table.concat(zeile)
  end
  bilder[i] = bild
end
local farben = {colors.red, colors.orange, colors.yellow, colors.lime, colors.cyan, colors.magenta}
local an, schritt = true, 0
suit.playFace(bilder, 0.15)
while true do
  schritt = schritt + 1
  suit.setLine(1, tr("Taste 1: Disko an oder aus"), colors.lightGray)
  for i = 2, 7 do
    if an then suit.setBar(i, ("*"):rep(math.random(1, 12)), math.random(), farben[(i + schritt) % #farben + 1]) else suit.setLine(i, "") end
  end
  local uhr = os.startTimer(an and 0.4 or 60)
  local e, wert
  repeat e, wert = os.pullEvent() until e == "timer" and wert == uhr or e == "suit_key" and wert == 1
  if e == "suit_key" then
    an = not an
    if an then suit.playFace(bilder, 0.15) else suit.setFace("auto") end
  end
end
