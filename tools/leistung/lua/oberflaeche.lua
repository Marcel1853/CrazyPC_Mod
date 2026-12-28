-- Programm mit Knöpfen, Regler und Balken
sleep(1)
local ui = require("ui")
local app, v = ui.new("top"), 0
local balken = app:progress{x = 2, y = 2, w = app.w - 2, max = 100}
local text = app:label{x = 2, y = 4, w = app.w - 2, text = ""}
app:every(0.1, function()
  v = (v + 3) % 100
  balken:set{value = v}
  text:set{text = "Last " .. v .. " %"}
end)
app:run()
