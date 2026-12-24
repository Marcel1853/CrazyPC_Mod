-- Gratis-Strom – unendlich viel Energie auf Knopfdruck. Braucht eine Grafikkarte und eine ruhige Hand.
local tr = os.translate
if gpu.getTier() == 0 then printError(tr("Gratis-Strom braucht eine Grafikkarte. Die ist leider nicht gratis.")) return end
local ui = require("ui")
local app = ui.new()

app:label{x = 2, y = 1, w = app.w - 2, align = "center", text = "GRATIS-STROM", color = colors.yellow}
local info = app:label{x = 2, y = 3, w = app.w - 2, align = "center", text = tr("Ein Klick, und du zahlst nie wieder für Strom!")}
local bar = app:progress{x = 4, y = app.h - 1, w = app.w - 6, max = 12}

local excuses = {tr("Knapp daneben!"), tr("Fast!"), tr("Der Knopf ist heute etwas schüchtern."), tr("Andere schaffen das schneller."), tr("Links! Nein, das andere Links!"),
  tr("Hast du es schon mit Anschleichen versucht?"), tr("Der Strom ist gleich da ..."), tr("Nicht aufgeben!"), tr("Der Knopf wird langsam müde."), tr("Jetzt aber!"), tr("Na gut. Er bleibt stehen.")}
local tries = 0
local button = app:button{x = app.w // 2 - 9, y = app.h // 2, w = 20, h = 3, text = tr("Jetzt einschalten"), color = colors.green}

-- schon beim Drücken weghüpfen, nicht erst beim Loslassen
button.press = function(self)
  tries = tries + 1
  bar:set{value = tries}
  if tries > #excuses then
    info:set{text = tr("Eingeschaltet! Du bekommst ab sofort 0 FE/t gratis."), color = colors.lime}
    self:set{text = tr("Danke!"), disabled = true}
    return
  end
  info:set{text = excuses[tries]}
  if tries < #excuses then
    self.x, self.y = math.random(2, app.w - 21), math.random(5, app.h - 5)
    app.full = true
  end
end
app:button{x = app.w - 9, y = app.h - 3, w = 9, text = tr("Beenden"), onClick = function() app:stop() end}
app:run()
