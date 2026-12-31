-- Übersicht im Visier: Rüstungstaste 1 schaltet sie ein und aus. Als suit.lua auf der NVMe startet sie von selbst.
local tr = os.translate
local an, uhr = true, nil

local function zeigen()
  if not an then
    suit.clear()
    suit.setLine(1, tr("Taste 1: Übersicht"), colors.lightGray)
    return
  end
  local leben, voll = suit.getHealth()
  suit.setBar(1, tr("Leben") .. " " .. math.ceil(leben), leben / voll, colors.red)
  suit.setBar(2, tr("Hunger") .. " " .. suit.getFood(), suit.getFood() / 20, colors.orange)
  local x, y, z = suit.getPosition()
  suit.setLine(3, x and ("%d / %d / %d"):format(x, y, z) or tr("Kein GPS"), colors.lightBlue)
  suit.setLine(4, textutils.formatTime(os.time(), true), colors.white)
  local monster = #suit.getEntities(16, "monster")
  suit.setLine(5, tr("Monster in der Nähe: ") .. monster, monster > 0 and colors.red or colors.lime)
end

while true do
  zeigen()
  uhr = os.startTimer(an and 1 or 60)      -- einmal je Sekunde reicht und spart Strom
  local e, taste
  repeat
    e, taste = os.pullEvent()
  until e == "timer" and taste == uhr or e == "suit_key" and taste == 1 or e == "suit_hurt"
  os.cancelTimer(uhr)
  if e == "suit_key" then an = not an end
end
