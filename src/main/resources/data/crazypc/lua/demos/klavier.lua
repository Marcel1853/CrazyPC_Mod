-- Klavier: Tasten antippen, der Lautsprecher spielt.
local tr = os.translate
local ui = require("ui")
if peripheral.getType("top") ~= "monitor" or gpu.getTier() == 0 then print(tr("Braucht einen Monitor oben auf dem Computer und eine Grafikkarte.")) return end
local mon = peripheral.wrap("top")
for scale = 3, 0.5, -0.5 do
  mon.setTextScale(scale)
  local w, h = mon.getSize()
  if w >= 42 and h >= 12 then break end
end
local app = ui.new("top")
local W, H = app.w, app.h

app:label{x = 2, y = 2, w = W - 2, text = tr("Klavier"), align = "center"}
local box = peripheral.find("speaker")
local namen, hoehe = {"C", "D", "E", "F", "G", "A", "H", "C"}, {6, 8, 10, 11, 13, 15, 17, 18}
local b = math.floor((W - 2) / 8)
local text = app:label{x = 2, y = H - 1, w = W - 2, text = tr("Ton nur beim Antippen"), align = "center"}
for i = 1, 8 do
  app:button{x = 2 + (i - 1) * b, y = 5, w = b - 1, h = 5, text = namen[i], onClick = function(_, spieler)
    if box then box.playNote("harp", 1, hoehe[i]) end
    text:set{text = (spieler or "?") .. tr(" spielt ") .. namen[i]}
  end}
end
app:run()
