-- Eigene Anzeige: Herzen, Essen und Rüstung von Minecraft sind weg, dafür stehen drei Felder über der Schnellleiste.
-- Rüstungstaste 1 schaltet um. Endet das Programm oder geht das Visier auf, ist von selbst alles wie vorher.
local tr = os.translate
local an = true
local leben, essen, ruestung, ort

local function aufbauen()
  if not an then
    for _, feld in ipairs({leben, essen, ruestung, ort}) do feld.remove() end
    suit.show()
    return
  end
  suit.hide("health", "food", "armor")
  -- Platz, Abstand nach rechts und nach unten (minus = nach oben), Breite
  leben = suit.panel("leben", "bottom", -72, -42, {width = 60})
  ruestung = suit.panel("ruestung", "bottom", 0, -42, {width = 60})
  essen = suit.panel("essen", "bottom", 72, -42, {width = 60})
  ort = suit.panel("ort", "topright", -6, 6, {scale = 1.5, background = false})
end

aufbauen()
while true do
  if an then
    local jetzt, voll = suit.getHealth()
    leben.setBar(1, tr("Leben") .. " " .. math.ceil(jetzt), jetzt / voll, jetzt > voll * 0.3 and colors.lime or colors.red)
    ruestung.setBar(1, tr("Rüstung") .. " " .. suit.getArmor(), suit.getArmor() / 20, colors.lightBlue)
    essen.setBar(1, tr("Hunger") .. " " .. suit.getFood(), suit.getFood() / 20, colors.orange)
    ort.setLine(1, textutils.formatTime(os.time(), true), colors.white)
  end
  suit.setLine(1, tr("Taste 1: eigene Anzeige"), colors.lightGray)
  local uhr = os.startTimer(an and 0.5 or 60)
  local e, wert
  repeat e, wert = os.pullEvent() until e == "timer" and wert == uhr or e == "suit_key" and wert == 1 or e == "suit_hurt"
  os.cancelTimer(uhr)
  if e == "suit_key" then
    an = not an
    aufbauen()
  end
end
