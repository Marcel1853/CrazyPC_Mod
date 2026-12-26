-- Ausgabe aus dem Spieler-Lager: antippen, und die Items liegen in deinem Inventar.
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
local l = peripheral.find("player_locker")
while not l do sleep(1) l = peripheral.find("player_locker") end

app:label{x = 2, y = 2, w = W - 2, text = tr("Spieler-Lager"), align = "center"}
local stand = app:label{x = 2, y = H, w = W - 2, text = "", align = "center"}
local function melde(s) stand:set{text = s} end
local function frei()
  if l.isAvailable() then return true end
  melde(tr("Erst im Lager 'Mein Inventar freigeben'"))
end
local WARE = {{tr("16 Fackeln"), "minecraft:torch", 16}, {tr("8 Brote"), "minecraft:bread", 8}, {tr("32 Schienen"), "minecraft:rail", 32}, {tr("1 Lore"), "minecraft:minecart", 1}}
local b = math.floor((W - 5) / 2)
for i, w in ipairs(WARE) do
  app:button{x = 3 + (i - 1) % 2 * (b + 1), y = 4 + math.floor((i - 1) / 2) * 4, w = b, h = 3, text = w[1], onClick = function()
    if frei() then local n = l.give(w[2], w[3]) melde(n > 0 and n .. tr(" Stück ausgegeben") or tr("Davon ist nichts mehr da")) end
  end}
end
app:button{x = 3, y = 12, w = W - 5, h = 3, text = tr("Alles davon zurücklegen"), onClick = function()
  if not frei() then return end
  local n = 0
  for _, w in ipairs(WARE) do n = n + l.take(w[2]) end
  melde(n .. tr(" Stück zurückgelegt"))
end}
app:every(2, function() if not l.isAvailable() then frei() end end)
melde(tr("Antippen zum Ausgeben"))
app:run()
