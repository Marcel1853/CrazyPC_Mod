local topic = ...
local topics = {
  programme = "Programme: " .. table.concat(shell.programs(), ", "),
  lua = "Lua-Konsole: 'lua' starten, Befehle eintippen, 'exit()' beendet.",
  edit = "Editor: 'edit <datei>'. Strg+S speichern, Strg+Q beenden, Strg+R ausführen.",
  blueprint = "Blueprint: Im Computer-Fenster auf 'Blueprint' klicken. Bausteine mit Rechtsklick hinzufügen, "
    .. "Pins mit der Maus verbinden, 'Speichern' erzeugt <name>.lua. Starten mit dem Namen im Terminal.",
  hardware = "Teile: Schleichen + Rechtsklick auf den Computer. CPU = Tempo, RAM = Speichergrenzen, "
    .. "HDD/SSD/NVMe = Speicher, GPU = Farben + Pixelgrafik (optional). Lüfter/Kühlkörper/Wasserkühler gegen Hitze. "
    .. "'hw watch' zeigt die Auslastung.",
  apis = "APIs: term, fs, os, redstone (rs), peripheral, hw, gpu, music, network, enet, broadcast, colors, keys, textutils, parallel, shell.",
  monitor = "Monitor: 'monitor <seite> <programm>' oder peripheral.wrap(<seite>). Erweiterter Monitor: Farbe + Touch "
    .. "(monitor_touch) – Farbe nur mit Grafikkarte. Monitore gleichzeitig: ohne GPU 1, GPU 1/2/3: 2/4/8.",
  gpu = "Grafikkarte (Lua 'gpu', Koordinaten ab 1): getTier, getResolution, clear([farbe]), setPixel(x,y,farbe), "
    .. "getPixel, fillRect(x,y,b,h,farbe), drawRect, drawLine(x1,y1,x2,y2,farbe), drawCircle(x,y,r,farbe[,gefüllt]), "
    .. "drawImage(x,y,{\"e0e\",...}), bind(seite) = auf Monitor zeichnen, bind() = eigener Bildschirm. "
    .. "Farben: colors.*; GPU 2: setPaletteColor(farbe,r,g,b); GPU 3: gpu.color(0-254). Demo: 'grafik'.",
  tastatur = "Tastatur: neben den Computer oder Monitor stellen (bis 2 Blöcke weit). Rechtsklick = Tippmodus: "
    .. "Tasten gehen an den Computer, das Bild siehst du auf dem Monitor. Esc beendet, 'Vorschau' zeigt den Bildschirm klein. "
    .. "Schleichen + Rechtsklick öffnet das normale Fenster.",
  musik = "Musik: Soundkarte einbauen, Lautsprecher anschließen, dann 'musik'. Lua: music.play(datei), music.pause(), "
    .. "music.resume(), music.stop(), music.getState(); music.setVolume/setBass/setTreble(0-100); Ereignis 'music_end' am Liedende. /musik = Musikordner der Welt. Funk: music.broadcast(frequenz) sendet, music.tune(frequenz) empfängt. "
    .. "Eigener Player: 'cp /rom/programs/musik.lua /meinplayer.lua' und umbauen.",
  ui = "Oberflächen: local ui = require('ui'); local app = ui.new([monitor]); app:button{x=2, y=2, text='Los', onClick=function() ... end}; app:run(). "
    .. "Bausteine: label, button, switch, knob, slider, list, progress, input, window. Ausführlich: Wiki 'ui'.",
  tv = "Bilder und Daten über Funk: 'tv senden <frequenz> [datei]' und 'tv <frequenz> [monitor]'. Lua: broadcast.send(frequenz, daten), "
    .. "broadcast.receive(frequenz[, sek]) -> daten, qualität; broadcast.open/close(frequenz); Ereignis 'broadcast_message'.",
  laufwerk = "Laufwerk: Diskette (128 KB) oder USB-Stick (512 KB / 2 MB / 8 MB) einstecken, erscheint als /disk. "
    .. "Lua: d = peripheral.find('drive'); d.getMediaType() -> 'floppy'/'usb', d.getCapacity(), d.ejectDisk().",
  netzwerk = "Netzwerk: Kabel verlegen (bis 9 Leitungen pro Block), gleiche Farbe = gleiches Netz. Geräte am Kabel "
    .. "heißen z. B. monitor_0 (peripheral.getNames). Nachrichten: network.send(id, nachricht[, protokoll]), "
    .. "network.broadcast(nachricht), network.receive([protokoll][, sek]) -> von, nachricht; network.getComputers(), "
    .. "network.lookup(name). Schleichen + Rechtsklick mit Kabel nimmt es heraus, leere Hand auf Platte klemmt ab.",
  server = "Server-Rack: 4 Einschübe, jeder ein Computer ohne Bildschirm mit 4 RAM-Plätzen. Rechtsklick mit Einschub "
    .. "setzt ihn ein, Rechtsklick öffnet CrazyOS, Schleichen + Rechtsklick die Teile (dort 'Entnehmen'). "
    .. "Einschübe im selben Rack sind immer verbunden.",
  wasser = "Wasserkühlung: Pumpe (Strom + Wasser daneben), Radiator(en) und Wasserkühler im Computer, alles mit "
    .. "Wasserleitungen verbunden. Je Pumpe bis 4 Radiatoren. Kalte Biome und Eis kühlen besser, Wüste und Nether "
    .. "schlechter. Lua: network.getCooling().",
}
if topic and topics[topic] then print(topics[topic]) return end
print("Hilfe-Themen: " .. table.concat((function() local t = {} for k in pairs(topics) do t[#t + 1] = k end table.sort(t) return t end)(), ", "))
print("Beispiel: help edit  ·  Ausführlich: App 'Wiki' oder das CrazyPC-Handbuch")
