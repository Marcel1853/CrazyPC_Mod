-- Bilderdrucker: Motiv antippen, der Drucker druckt es in Farbe. Papier und Farbstoff legst du in den Drucker.
local tr = os.translate
local ui = require("ui")
local mon = peripheral.wrap("top")
for groesse = 3, 0.5, -0.5 do
  mon.setTextScale(groesse)
  local w, h = mon.getSize()
  if w >= 34 and h >= 13 then break end
end
local app = ui.new("top")
local W, H = app.w, app.h
local d = peripheral.find("printer")
while not d do sleep(1) d = peripheral.find("printer") end

local BILD = {
  Herz = {"           ", "  ee   ee  ", " e00e eeee ", " e0eeeeeee ", " eeeeeeeee ", "  eeeeeee  ", "   eeeee   ", "    eee    ", "     e     ", "           "},
  Smiley = {"   44444   ", "  4444444  ", " 444444444 ", " 44f444f44 ", " 44f444f44 ", " 444444444 ", " 4f44444f4 ", " 44fffff44 ", "  4444444  ", "   44444   "},
  Blume = {"    eee    ", "   eeeee   ", "  ee444ee  ", "  ee444ee  ", "  ee444ee  ", "   eeeee   ", "    ede    ", "  dd d     ", "   ddd dd  ", "     ddd   ", "     d     "},
}
BILD.Regenbogen = {}
for y = 1, 32 do                   -- dieses Bild rechnet das Programm selbst aus
  local z = {}
  for x = 1, 48 do
    local r = math.sqrt((x - 24.5) ^ 2 + (y - 30) ^ 2)
    z[x] = r > 12 and r <= 24 and y <= 30 and ("a35d41e"):sub(math.min(7, math.floor((r - 12) / 12 * 7) + 1)):sub(1, 1) or " "
  end
  BILD.Regenbogen[y] = table.concat(z)
end

app:label{x = 2, y = 2, w = W - 2, text = tr("Bilderdrucker"), align = "center"}
local stand = app:label{x = 2, y = H, w = W - 2, text = "", align = "center"}
local b, n = math.floor((W - 5) / 2), 0
local TEXT = {idle = tr("bereit"), printing = tr("druckt …"), no_paper = tr("Papier fehlt"), no_ink = tr("Farbe fehlt: "), full = tr("Ausgabe ist voll")}
local function zeige()
  local s, farbe = d.getState()
  stand:set{text = (TEXT[s] or s) .. (farbe or "") .. tr("  |  Papier: ") .. d.getPaper()}
end
local TITEL = {Herz = tr("Herz"), Smiley = "Smiley", Blume = tr("Blume"), Regenbogen = tr("Regenbogen")}
for _, name in ipairs({"Herz", "Smiley", "Blume", "Regenbogen"}) do
  app:button{x = 3 + n % 2 * (b + 1), y = 4 + math.floor(n / 2) * 4, w = b, h = 3, text = TITEL[name], onClick = function(_, spieler)
    pcall(d.printImage, BILD[name], TITEL[name] .. tr(" für ") .. (spieler or tr("dich")))
    zeige()
  end}
  n = n + 1
end
app:every(1, zeige)
zeige()
app:run()
