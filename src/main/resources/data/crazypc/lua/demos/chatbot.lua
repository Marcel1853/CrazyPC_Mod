-- Chat-Roboter: Schreib in der Nähe !hilfe in den Chat. Deine Nachricht mit ! sieht nur der Computer.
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
local c = peripheral.find("chat_station")
while not c do sleep(1) c = peripheral.find("chat_station") end
c.setName("Butler")
c.setSecretPrefix("!")

app:label{x = 2, y = 2, w = W - 2, text = tr("Chat-Roboter"), align = "center"}
app:label{x = 2, y = 4, w = W - 2, text = tr("Schreib in den Chat: !hilfe"), align = "center"}
local log, zeilen = {}, {}
for i = 1, 6 do zeilen[i] = app:label{x = 3, y = 5 + i, w = W - 4, text = ""} end
local function merke(s)
  table.insert(log, 1, s)
  for i = 1, 6 do zeilen[i]:set{text = log[i] or ""} end
end

local WITZE = {
  tr("Warum können Skelette schlecht lügen? Man sieht ihnen durch die Rippen."),
  tr("Was macht ein Creeper auf der Party? Er lässt es krachen."),
  tr("Treffen sich zwei Loren. Sagt die eine: Ich bin heute völlig neben der Spur."),
}
local ANTWORT = {
  [tr("hilfe")] = function() return tr("Ich kann: !zeit, !witz, !würfel, !münze, !hallo") end,
  [tr("hallo")] = function(wer) return tr("Hallo ") .. wer .. tr("! Schön, dass du da bist.") end,
  [tr("zeit")] = function() local t = os.time() return string.format(tr("Es ist %02d:%02d Uhr."), math.floor(t), math.floor(t % 1 * 60)) end,
  [tr("witz")] = function() return WITZE[math.random(#WITZE)] end,
  [tr("würfel")] = function() return tr("Du hast eine ") .. math.random(6) .. tr(" gewürfelt.") end,
  [tr("münze")] = function() return math.random(2) == 1 and tr("Kopf!") or tr("Zahl!") end,
}
app:on("chat", function(wer, text, geheim)
  merke(wer .. ": " .. text)
  if not geheim then return end
  local fn = ANTWORT[text:lower():gsub("^!", ""):match("^%s*(.-)%s*$")]
  local a = fn and fn(wer) or tr("Das kenne ich nicht. Versuch es mit !hilfe")
  c.tell(wer, a)
  merke("> " .. a)
end)
app:run()
