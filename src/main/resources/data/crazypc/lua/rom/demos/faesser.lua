-- Fässer und Redstone: Der Mini-PC in der Item-Pipe schickt Items von Fass zu Fass, der Adapter schaltet eine Lampe und liest einen Hebel.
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

-- Beide Fässer hängen an der Item-Pipe, Lampe und Hebel an einem Adapter
sleep(1)
local pipe, lampe = peripheral.find("item_pipe"), peripheral.find("adapter")
while not (pipe and lampe) do
  sleep(1)
  pipe, lampe = peripheral.find("item_pipe"), peripheral.find("adapter")
end
pipe.setAuto(false)                -- nur auf Befehl arbeiten
local links, rechts = "barrel_1", "barrel_2"
local function schiebe(von, nach) pipe.move(von, nach, "*", 8) end
app:label{x = 2, y = 2, w = W - 2, text = tr("Fässer und Redstone"), align = "center"}
local stand = app:label{x = 2, y = 4, w = W - 2, text = "", align = "center"}
local hebel = app:label{x = 2, y = H - 1, w = W - 2, text = "", align = "center"}
local function zeige()
  stand:set{text = tr("links ") .. math.floor(pipe.count("*", links)) .. tr("  |  rechts ") .. math.floor(pipe.count("*", rechts))}
  hebel:set{text = tr("Hebel: ") .. (lampe.getInput() and tr("AN") or tr("aus"))}
end
local b = math.floor((W - 5) / 2)
app:button{x = 2, y = 6, w = b, h = 2, text = "<- 8", onClick = function() schiebe(rechts, links) zeige() end}
app:button{x = W - b, y = 6, w = b, h = 2, text = "8 ->", onClick = function() schiebe(links, rechts) zeige() end}
app:switch{x = 3, y = 9, text = tr("Lampe"), value = lampe.getOutput("front"), onChange = function(_, an) lampe.setOutput("front", an) end}
app:on("redstone", zeige)
app:every(1, zeige)
zeige()
app:run()
