-- Malen mit farbigen Feldern auf dem Textbildschirm. Bilder: je Zeile ein Text, jede Ziffer 0–f ist eine Farbe.
paintutils = {}

local function dot(x, y)
  term.setCursorPos(x, y)
  term.write(" ")
end

local function color(c) if c then term.setBackgroundColor(c) end end

local function order(x1, y1, x2, y2)
  x1, y1, x2, y2 = math.floor(x1), math.floor(y1), math.floor(x2), math.floor(y2)
  return math.min(x1, x2), math.min(y1, y2), math.max(x1, x2), math.max(y1, y2)
end

function paintutils.drawPixel(x, y, c) color(c); dot(math.floor(x), math.floor(y)) end

function paintutils.drawLine(x1, y1, x2, y2, c)
  color(c)
  x1, y1, x2, y2 = math.floor(x1), math.floor(y1), math.floor(x2), math.floor(y2)
  local steps = math.max(math.abs(x2 - x1), math.abs(y2 - y1))
  if steps == 0 then return dot(x1, y1) end
  for i = 0, steps do
    dot(math.floor(x1 + (x2 - x1) * i / steps + 0.5), math.floor(y1 + (y2 - y1) * i / steps + 0.5))
  end
end

function paintutils.drawFilledBox(x1, y1, x2, y2, c)
  color(c)
  x1, y1, x2, y2 = order(x1, y1, x2, y2)
  for y = y1, y2 do term.setCursorPos(x1, y); term.write((" "):rep(x2 - x1 + 1)) end
end

function paintutils.drawBox(x1, y1, x2, y2, c)
  color(c)
  x1, y1, x2, y2 = order(x1, y1, x2, y2)
  local line = (" "):rep(x2 - x1 + 1)
  term.setCursorPos(x1, y1); term.write(line)
  term.setCursorPos(x1, y2); term.write(line)
  for y = y1 + 1, y2 - 1 do dot(x1, y); dot(x2, y) end
end

-- Bild aus Text: Tabelle [Zeile][Spalte] = Farbe, 0 = durchsichtig
function paintutils.parseImage(text)
  local rows = {}
  for line in (text:gsub("\n$", "") .. "\n"):gmatch("([^\n]*)\n") do
    local row = {}
    for i = 1, #line do row[i] = colors.fromBlit(line:sub(i, i)) or 0 end
    rows[#rows + 1] = row
  end
  return rows
end

function paintutils.loadImage(path)
  if not fs.exists(path) or fs.isDir(path) then return nil end
  local f = fs.open(path, "r")
  local text = f.readAll() or ""
  f.close()
  return paintutils.parseImage(text)
end

function paintutils.drawImage(img, x, y)
  for r, row in ipairs(img) do
    for i, c in ipairs(row) do
      if c > 0 then paintutils.drawPixel(x + i - 1, y + r - 1, c) end
    end
  end
end
