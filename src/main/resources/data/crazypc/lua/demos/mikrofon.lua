-- Durchsage: zeigt, wer gerade in ein Mikrofon spricht und wer zuletzt dran war.
local tr = os.translate
local ui = require("ui")
local mon = peripheral.wrap("top")
for groesse = 3, 0.5, -0.5 do
  mon.setTextScale(groesse)
  local w, h = mon.getSize()
  if w >= 30 and h >= 10 then break end
end
local app = ui.new("top")
local W = app.w
local zuletzt = {}
app:label{x = 2, y = 2, w = W - 2, text = tr("Durchsage"), align = "center"}
local jetzt = app:label{x = 2, y = 4, w = W - 2, text = tr("Niemand spricht"), align = "center"}
local zeilen = {}
for i = 1, 4 do zeilen[i] = app:label{x = 3, y = 5 + i, w = W - 4, text = ""} end
app:on("microphone", function(spieler, spricht)
  spieler = tostring(spieler)
  jetzt:set{text = spricht and spieler .. tr(" spricht") or tr("Niemand spricht")}
  if spricht and zuletzt[1] ~= spieler then
    table.insert(zuletzt, 1, spieler)
    for i = 1, 4 do zeilen[i]:set{text = zuletzt[i] or ""} end
  end
end)
app:run()
