-- Touch-Monitor: zählt, wer wie oft auf den Knopf drückt.
local tr = os.translate
local ui = require("ui")
local mon = peripheral.wrap("top")
for scale = 3, 0.5, -0.5 do
  mon.setTextScale(scale)
  local w, h = mon.getSize()
  if w >= 30 and h >= 12 then break end
end
local app = ui.new("top")
local W, H = app.w, app.h

app:label{x = 2, y = 2, w = W - 2, text = tr("Touch-Monitor"), align = "center"}
local anzahl, spielerListe = 0, {}
local text = app:label{x = 2, y = 4, w = W - 2, text = tr("Noch niemand hat gedrückt"), align = "center"}
local balken = app:progress{x = 3, y = H - 1, w = W - 4, value = 0}
app:button{x = 3, y = 6, w = W - 4, h = 4, text = tr("Drück mich!"), onClick = function(_, spieler)
  anzahl = anzahl + 1
  spieler = spieler or "?"
  spielerListe[spieler] = (spielerListe[spieler] or 0) + 1
  text:set{text = spieler .. " (" .. spielerListe[spieler] .. tr("), zusammen ") .. anzahl}
  balken:set{value = (anzahl % 20) / 20}
end}
app:run()
