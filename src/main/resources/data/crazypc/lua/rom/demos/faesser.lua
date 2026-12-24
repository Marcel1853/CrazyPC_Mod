-- Fässer und Redstone: schiebt Items zwischen zwei Fässern, schaltet eine Lampe und liest einen Hebel. Alles über Adapter.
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

-- Zwei Fässer, Lampe und Hebel hängen über Adapter am Netzwerkkabel
sleep(1)
local faesser = {}
for _, name in ipairs(peripheral.getNames()) do
  if name:find("^barrel_") then faesser[#faesser + 1] = name end
end
table.sort(faesser)
local links, rechts = faesser[1], faesser[2]
local lampe = peripheral.find("adapter", function(_, a) return (a.getBlockName() or ""):find("redstone_lamp") end)
if not (links and rechts and lampe) then error(tr("Adapter nicht gefunden"), 0) end

local function zaehle(name)
  local n = 0
  for _, e in pairs(peripheral.call(name, "list")) do n = n + e.count end
  return n
end
local function schiebe(von, nach)
  local slot = next(peripheral.call(von, "list"))
  if slot then peripheral.call(von, "pushItems", nach, slot, 8) end
end
app:label{x = 2, y = 2, w = W - 2, text = tr("Fässer und Redstone"), align = "center"}
local stand = app:label{x = 2, y = 4, w = W - 2, text = "", align = "center"}
local hebel = app:label{x = 2, y = H - 1, w = W - 2, text = "", align = "center"}
local function zeige()
  stand:set{text = tr("links ") .. zaehle(links) .. tr("  |  rechts ") .. zaehle(rechts)}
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
