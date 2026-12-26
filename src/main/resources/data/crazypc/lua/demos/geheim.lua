-- Geheimschrift: Der Rechen-Beschleuniger verschlüsselt einen Satz, nur der Schlüssel macht ihn wieder lesbar.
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
local a = peripheral.find("accelerator")
while not a do sleep(1) a = peripheral.find("accelerator") end

local SATZ = {tr("Der Schatz liegt unter dem Baum"), tr("Treffen um Mitternacht am Mast"), tr("Der Kuchen ist im Ofen")}
local n, schluessel, geheim = 0, "", ""
app:label{x = 2, y = 2, w = W - 2, text = tr("Geheimschrift"), align = "center"}
local z = {}
for i = 1, 4 do z[i] = app:label{x = 2, y = 3 + i, w = W - 2, text = ""} end
local b = math.floor((W - 5) / 2)
local function neu()
  n = n % #SATZ + 1
  schluessel = a.token(8)
  geheim = a.encrypt(SATZ[n], schluessel)
  z[1]:set{text = tr("Verschlüsselt:")}
  z[2]:set{text = geheim:sub(1, W - 3)}
  z[3]:set{text = tr("Schlüssel: ") .. schluessel}
  z[4]:set{text = tr("Prüfsumme: ") .. a.hash(SATZ[n], "crc32")}
end
app:button{x = 3, y = 9, w = b, h = 3, text = tr("Neuer Satz"), onClick = neu}
app:button{x = 4 + b, y = 9, w = b, h = 3, text = tr("Entschlüsseln"), onClick = function()
  z[1]:set{text = tr("Entschlüsselt:")}
  z[2]:set{text = a.decrypt(geheim, schluessel) or tr("falscher Schlüssel")}
end}
neu()
app:run()
