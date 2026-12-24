-- Bilder aus der App „Malen“ (.img): je Zeile ein Text, jede Ziffer 0–f ist eine der 16 Grundfarben,
-- alles andere ist durchsichtig. Passt zu gpu.drawImage und zum Drucker.
image = {}

-- Liefert das Bild als Tabelle oder nil und den Grund.
function image.load(path)
  local h, err = fs.open(path, "r")
  if not h then return nil, err or os.translate("Datei nicht gefunden: ") .. tostring(path) end
  local text = h.readAll() or ""
  h.close()
  local rows = {}
  for line in (text .. "\n"):gmatch("([^\n]*)\n") do rows[#rows + 1] = (line:gsub("[^0-9a-fA-F]", " ")) end
  while #rows > 0 and rows[#rows] == "" do rows[#rows] = nil end
  return rows
end

function image.save(path, rows)
  local h, err = fs.open(path, "w")
  if not h then return false, err end
  for _, row in ipairs(rows) do h.write((row:gsub(" $", ".")) .. "\n") end
  h.close()
  return true
end

-- Breite und Höhe in Punkten
function image.size(rows)
  local w = 0
  for _, row in ipairs(rows) do w = math.max(w, #row) end
  return w, #rows
end
