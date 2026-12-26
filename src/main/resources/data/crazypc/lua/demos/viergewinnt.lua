-- Vier gewinnt gegen den Computer: Spalte antippen. Du hast Gelb, der Computer Rot.
local tr = os.translate
if peripheral.getType("top") ~= "monitor" or gpu.getTier() == 0 then print(tr("Braucht einen Monitor oben auf dem Computer und eine Grafikkarte.")) return end
local mon = peripheral.wrap("top")
mon.setTextScale(1)
gpu.bind("top")
local W, H = gpu.getResolution()
local TW = mon.getSize()
local S, Z = 7, 6                                -- Spalten, Zeilen
local G = math.floor(math.min(W / S, (H - 12) / Z))   -- Feldgröße
local X0, Y0 = math.floor((W - S * G) / 2), H - Z * G
local TIEFE = 4                                  -- so viele Züge denkt der Computer voraus
local feld, dran, sieger = {}, 1, nil

local function text(s, farbe)
  mon.setBackgroundColor(colors.black) mon.setTextColor(farbe or colors.white)
  mon.setCursorPos(1, 1) mon.clearLine()
  mon.setCursorPos(math.floor((TW - unicode.len(s)) / 2) + 1, 1) mon.write(s)
end
local function stein(s, z)
  local f = feld[s][z]
  local farbe = f == 1 and colors.yellow or f == 2 and colors.red or colors.black
  gpu.drawCircle(X0 + math.floor((s - 0.5) * G), Y0 + H - Y0 - math.floor((z - 0.5) * G), math.floor(G / 2) - 2, farbe, true)
end
local function neu()
  gpu.clear(colors.black)
  gpu.fillRect(X0 + 1, Y0 + 1, S * G, Z * G, colors.blue)
  for s = 1, S do feld[s] = {} for z = 1, Z do stein(s, z) end end
  dran, sieger = 1, nil
  text(tr("Du bist dran: Spalte antippen"), colors.yellow)
end

local RICHTUNG = {{1, 0}, {0, 1}, {1, 1}, {1, -1}}
local function vier(s, z, wer)
  for _, r in ipairs(RICHTUNG) do
    local n = 1
    for _, d in ipairs({1, -1}) do
      local a, b = s + r[1] * d, z + r[2] * d
      while feld[a] and feld[a][b] == wer do n, a, b = n + 1, a + r[1] * d, b + r[2] * d end
    end
    if n >= 4 then return true end
  end
end
local MITTE = {4, 3, 5, 2, 6, 1, 7}
-- Wie gut ist die Lage für "wer"? Probiert alle Züge und die Antworten darauf
local function denke(wer, tiefe, a, b)
  local bester
  for _, s in ipairs(MITTE) do
    local z = #feld[s] + 1
    if z <= Z then
      feld[s][z] = wer
      local wert
      if vier(s, z, wer) then wert = 100 + tiefe
      elseif tiefe == 0 then wert = 4 - math.abs(4 - s)
      else wert = -denke(3 - wer, tiefe - 1, -b, -a) end
      feld[s][z] = nil
      if wert > a then a, bester = wert, s end
      if a >= b then break end
      bester = bester or s
    end
  end
  return bester and a or 0, bester
end
local function setze(s, wer, name)
  local z = #feld[s] + 1
  if z > Z then return false end
  feld[s][z] = wer
  stein(s, z)
  if vier(s, z, wer) then
    sieger = wer
    text(name .. tr(" gewinnt! Antippen: neues Spiel"), wer == 1 and colors.yellow or colors.red)
  else
    local voll = true
    for i = 1, S do if #feld[i] < Z then voll = false end end
    if voll then sieger = 0 text(tr("Unentschieden! Antippen: neues Spiel")) end
  end
  return true
end

neu()
while true do
  local _, _, _, _, px, _, wer = os.pullEvent("monitor_touch")
  local s = math.floor((px - X0 - 1) / G) + 1
  if sieger then neu()
  elseif feld[s] and setze(s, 1, wer or tr("Gelb")) and not sieger then
    text(tr("Der Computer überlegt …"), colors.red)
    sleep(0.3)
    local _, zug = denke(2, TIEFE, -1000, 1000)
    setze(zug, 2, tr("Der Computer"))
    if not sieger then text(tr("Du bist dran: Spalte antippen"), colors.yellow) end
  end
end
