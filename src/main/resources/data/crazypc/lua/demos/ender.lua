-- Endersender: schickt Grüße in andere Dimensionen und antwortet von selbst.
-- Läuft auf dem großen Bildschirm der Ausstellung und auf den Computern zum Mitnehmen. Aufruf: ender [ort]
local tr = os.translate
local ort = ... or tr("Oberwelt")
local ui = require("ui")
local PROTOKOLL = "ausstellung_ender"
local ziel
if peripheral.getType("top") == "monitor" then
  ziel = "top"
  local mon = peripheral.wrap("top")
  for scale = 3, 0.5, -0.5 do
    mon.setTextScale(scale)
    local w, h = mon.getSize()
    if w >= 34 and h >= 14 then break end
  end
end
local app = ui.new(ziel)
local W, H = app.w, app.h
app:label{x = 2, y = 2, w = W - 2, text = tr("Endersender: ") .. ort, align = "center"}
local text = app:label{x = 2, y = 4, w = W - 2, text = tr("Noch keine Nachricht"), align = "center"}
local stand = app:label{x = 2, y = H - 2, w = W - 2, text = "", align = "center"}
local vorrat = app:label{x = 2, y = H - 1, w = W - 2, text = "", align = "center"}

-- Der Endersender darf auch später dazukommen; enet.open() klappt erst, wenn er Strom hat
local function zeige()
  local sender = peripheral.find("ender_transmitter")
  if not sender then
    stand:set{text = tr("Stell einen Endersender daneben")}
    vorrat:set{text = ""}
    return
  end
  if not enet.isOpen() then enet.open() end
  stand:set{text = sender.isActive() and tr("Sender läuft") or tr("Der Sender braucht Strom")}
  -- Jeder Endersender sendet in eine Welt; hängen mehrere am Computer, zählen alle
  local ziele = {}
  for _, s in ipairs({peripheral.find("ender_transmitter")}) do
    local welt = s.getTarget()
    if welt then ziele[#ziele + 1] = welt:match("[^:]+$") .. " " .. math.floor(math.min(s.getMessagesLeft(), 99999)) end
  end
  vorrat:set{text = #ziele == 0 and tr("Kein Ziel: Item der Welt einlegen") or tr("Ziel: ") .. table.concat(ziele, "  |  ")}
end
app:button{x = 3, y = 6, w = W - 4, h = 4, text = tr("Gruß senden"), onClick = function()
  local ok, n = pcall(enet.broadcast, {art = "gruss", ort = ort}, PROTOKOLL)
  if not ok then text:set{text = tr("Der Sender ist nicht bereit")}
  elseif n == 0 then text:set{text = tr("Niemand da, oder Treibstoff fehlt")}
  else text:set{text = tr("Gesendet, Empfänger: ") .. math.floor(n)} end
  zeige()
end}
app:on("enet_message", function(von, m, protokoll)
  if protokoll ~= PROTOKOLL or type(m) ~= "table" then return end
  if m.art == "gruss" then
    text:set{text = tr("Gruß aus: ") .. tostring(m.ort)}
    pcall(enet.send, von, {art = "antwort", ort = ort}, PROTOKOLL)
  else text:set{text = tr("Antwort aus: ") .. tostring(m.ort)} end
  zeige()
end)
-- Kommt ein Monitor dazu oder weg, neu starten, damit das Bild auf dem richtigen Bildschirm ist
app:on("peripheral", function(seite)
  if seite == "top" and peripheral.getType("top") == "monitor" then os.reboot() end
end)
app:on("peripheral_detach", function(seite) if seite == ziel then os.reboot() end end)
app:every(1, zeige)
zeige()
app:run()
