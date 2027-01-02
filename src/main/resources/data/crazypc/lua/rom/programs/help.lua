local tr = os.translate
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
  apis = "APIs: term, fs, os, redstone (rs), peripheral, hw, gpu, music, network, enet, broadcast, http, web, image, unicode, colors, keys, textutils, parallel, shell.",
  internet = "Programme von anderen: 'import <adresse> [datei]' oder 'import run <adresse>'. Adresse: Pastebin-Code, GitHub-Seite "
    .. "oder nutzer/projekt/datei.lua. Auch 'pastebin get/run <code>' und 'wget <adresse>'. Lua: h = http.get(adresse); h.readAll(). Beliebige Seiten: 'web' und web.get(adresse), wenn der Server es erlaubt.",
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
    .. "Neue Festplatte: ins Laufwerk stecken, 'clone' kopiert alles hinüber, dann einbauen. "
    .. "Lua: d = peripheral.find('drive'); d.getMediaType() -> 'floppy'/'usb', d.getCapacity(), d.ejectDisk().",
  tuer = "Türen: 'tuer' steuert Kartenleser und Nummernpad, 'tuer autostart' startet es mit dem Computer. Ausführlich: Wiki 'Keycard und Nummernpad'.",
  drucker = "Drucker: 'drucken <datei> [kopien]' druckt Text oder Bilder (.img aus der App Malen), 'faxen <nummer> <datei>' schickt sie an einen anderen Drucker. "
    .. "Lua: p = peripheral.find('printer'); p.printText(text[, titel]), p.fax(nummer, text). Ausführlich: Wiki 'Drucker und Fax'.",
  netzwerk = "Netzwerk: Netzwerkleitungen verlegen (bis 4 Leitungen pro Block), gleiche Farbe = gleiches Netz. Geräte an der Leitung "
    .. "heißen z. B. monitor_0 (peripheral.getNames). Nachrichten: network.send(id, nachricht[, protokoll]), "
    .. "network.broadcast(nachricht), network.receive([protokoll][, sek]) -> von, nachricht; network.getComputers(), "
    .. "network.lookup(name). Verbrauch aller Geräte: 'strom' oder network.getEnergyUsage(). Rechtsklick mit Schraubenschlüssel auf einen Anschluss öffnet sein Fenster, "
    .. "Schleichen + Rechtsklick baut die Leitung aus.",
  server = "Server-Rack: 4 Einschübe, jeder ein Computer ohne Bildschirm mit 4 RAM-Plätzen. Rechtsklick mit Einschub "
    .. "setzt ihn ein, Rechtsklick öffnet CrazyOS, Schleichen + Rechtsklick die Teile (dort 'Entnehmen'). "
    .. "Einschübe im selben Rack sind immer verbunden.",
  wasser = "Wasserkühlung: Pumpe (Strom + Wasser daneben), Radiator(en) und Wasserkühler im Computer, alles mit "
    .. "Wasserleitungen verbunden. Je Pumpe bis 4 Radiatoren. Kalte Biome und Eis kühlen besser, Wüste und Nether "
    .. "schlechter. Lua: network.getCooling().",
}
if os.getLanguage() == "en" then
  topics = {
    programs = "Programs: " .. table.concat(shell.programs(), ", "),
    lua = "Lua console: start 'lua', type commands, 'exit()' quits.",
    edit = "Editor: 'edit <file>'. Ctrl+S save, Ctrl+Q quit, Ctrl+R run.",
    blueprint = "Blueprint: click 'Blueprint' in the computer window. Add nodes with right-click, "
      .. "connect pins with the mouse, 'Save' creates <name>.lua. Start it by its name in the terminal.",
    hardware = "Parts: sneak + right-click the computer. CPU = speed, RAM = memory limits, "
      .. "HDD/SSD/NVMe = storage, GPU = colors + pixel graphics (optional). Fan/heatsink/water block against heat. "
      .. "'hw watch' shows the load.",
    apis = "APIs: term, fs, os, redstone (rs), peripheral, hw, gpu, music, network, enet, broadcast, http, web, image, unicode, colors, keys, textutils, parallel, shell.",
    internet = "Programs from others: 'import <address> [file]' or 'import run <address>'. Address: Pastebin code, GitHub page "
      .. "or user/project/file.lua. Also 'pastebin get/run <code>' and 'wget <address>'. Lua: h = http.get(address); h.readAll(). Any site: 'web' and web.get(address), if the server allows it.",
    monitor = "Monitor: 'monitor <side> <program>' or peripheral.wrap(<side>). Advanced monitor: color + touch "
      .. "(monitor_touch) – color only with a graphics card. Monitors at once: 1 without GPU, GPU 1/2/3: 2/4/8.",
    gpu = "Graphics card (Lua 'gpu', coordinates start at 1): getTier, getResolution, clear([color]), setPixel(x,y,color), "
      .. "getPixel, fillRect(x,y,w,h,color), drawRect, drawLine(x1,y1,x2,y2,color), drawCircle(x,y,r,color[,filled]), "
      .. "drawImage(x,y,{\"e0e\",...}), bind(side) = draw on a monitor, bind() = own screen. "
      .. "Colors: colors.*; GPU 2: setPaletteColor(color,r,g,b); GPU 3: gpu.color(0-254). Demo: 'grafik'.",
    keyboard = "Keyboard: place it near the computer or monitor (up to 2 blocks away). Right-click = typing mode: "
      .. "keys go to the computer, the picture is on the monitor. Esc quits, 'Preview' shows a small screen. "
      .. "Sneak + right-click opens the normal window.",
    music = "Music: install a sound card, connect speakers, then run 'musik'. Lua: music.play(file), music.pause(), "
      .. "music.resume(), music.stop(), music.getState(); music.setVolume/setBass/setTreble(0-100); event 'music_end' when a song ends. /musik = music folder of the world. Radio: music.broadcast(frequency) sends, music.tune(frequency) receives. "
      .. "Your own player: 'cp /rom/programs/musik.lua /myplayer.lua' and change it.",
    ui = "Interfaces: local ui = require('ui'); local app = ui.new([monitor]); app:button{x=2, y=2, text='Go', onClick=function() ... end}; app:run(). "
      .. "Widgets: label, button, switch, knob, slider, list, progress, input, window. More: wiki 'ui'.",
    tv = "Pictures and data by radio: 'tv send <frequency> [file]' and 'tv <frequency> [monitor]'. Lua: broadcast.send(frequency, data), "
      .. "broadcast.receive(frequency[, sec]) -> data, quality; broadcast.open/close(frequency); event 'broadcast_message'.",
    drive = "Drive: insert a floppy disk (128 KB) or USB stick (512 KB / 2 MB / 8 MB), it appears as /disk. "
      .. "New hard drive: put it into the drive, 'clone' copies everything, then install it. "
      .. "Lua: d = peripheral.find('drive'); d.getMediaType() -> 'floppy'/'usb', d.getCapacity(), d.ejectDisk().",
    tuer = "Doors: 'tuer' controls card readers and keypads, 'tuer autostart' starts it with the computer. More: wiki 'Keycard and Keypad'.",
    printer = "Printer: 'drucken <file> [copies]' prints text or images (.img from the Paint app), 'faxen <number> <file>' sends them to another printer. "
      .. "Lua: p = peripheral.find('printer'); p.printText(text[, title]), p.fax(number, text). More: wiki 'Printer and Fax'.",
    network = "Network: lay network conduits (up to 4 conduits per block), same color = same network. Devices on the conduit "
      .. "are called e.g. monitor_0 (peripheral.getNames). Messages: network.send(id, message[, protocol]), "
      .. "network.broadcast(message), network.receive([protocol][, sec]) -> from, message; network.getComputers(), "
      .. "network.lookup(name). Usage of all devices: 'strom' or network.getEnergyUsage(). Right-click a connector with the wrench to open its window, "
      .. "sneak + right-click removes the conduit.",
    server = "Server rack: 4 bays, each a computer without a screen and with 4 RAM slots. Right-click with a blade "
      .. "inserts it, right-click opens CrazyOS, sneak + right-click opens the parts (take the blade out there). "
      .. "Blades in the same rack are always connected.",
    water = "Water cooling: pump (power + water next to it), radiator(s) and a water block in the computer, all connected with "
      .. "water conduits. Up to 4 radiators per pump. Cold biomes and ice cool better, desert and Nether "
      .. "worse. Lua: network.getCooling().",
  }
end
if topic and topics[topic] then print(topics[topic]) return end
print(tr("Hilfe-Themen: ") .. table.concat((function() local t = {} for k in pairs(topics) do t[#t + 1] = k end table.sort(t) return t end)(), ", "))
print(tr("Beispiel: help edit  ·  Ausführlich: App 'Wiki' oder das CrazyPC-Handbuch"))
