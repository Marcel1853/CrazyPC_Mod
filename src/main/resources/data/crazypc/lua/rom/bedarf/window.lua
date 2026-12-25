-- Fenster: ein eigener kleiner Bildschirm in einem anderen. Merkt sich seinen Inhalt und zeichnet ihn jederzeit neu.
local tr = os.translate
window = {}

function window.create(parent, x, y, w, h, visible)
  if type(parent) ~= "table" then error(tr("window.create: Bildschirm erwartet"), 2) end
  if parent == term then error(tr("window.create: term.current() statt term verwenden"), 2) end
  for _, n in ipairs({x or false, y or false, w or false, h or false}) do
    if type(n) ~= "number" then error(tr("window.create: Zahlen für Platz und Größe erwartet"), 2) end
  end
  local win = {}
  local cx, cy, blink = 1, 1, false
  local fg, bg = "0", "f"
  local rows = {}      -- je Zeile drei Listen: Zeichen, Schriftfarbe, Hintergrund; "" = zweite Hälfte eines breiten Zeichens
  visible = visible ~= false

  local function blank()
    local row = {{}, {}, {}}
    for i = 1, w do row[1][i], row[2][i], row[3][i] = " ", fg, bg end
    return row
  end

  local function drawRow(i)
    local row = rows[i]
    if not visible or not row then return end
    local f, b = {}, {}
    for n = 1, w do
      local len = #row[1][n]
      f[n], b[n] = row[2][n]:rep(len), row[3][n]:rep(len)
    end
    parent.setCursorPos(x, y + i - 1)
    parent.blit(table.concat(row[1]), table.concat(f), table.concat(b))
  end

  local function drawCursor()
    if not visible then return end
    parent.setTextColor(1 << tonumber(fg, 16))
    parent.setCursorPos(x + cx - 1, y + cy - 1)
    parent.setCursorBlink(blink and cx >= 1 and cx <= w and cy >= 1 and cy <= h)
  end

  local function cell(row, n, c, f, b)
    if n < 1 or n > w then return end
    -- die andere Hälfte eines überschriebenen breiten Zeichens verschwindet mit
    if row[1][n] == "" and n > 1 and c ~= "" then row[1][n - 1] = " " end
    if row[1][n + 1] == "" then row[1][n + 1] = " " end
    row[1][n], row[2][n], row[3][n] = c, f, b
  end

  local function put(text, fs, bs)
    local row = rows[cy]
    local i, n = 1, #text
    while i <= n do
      local after = unicode.next(text, i - 1) + 1
      if after <= i then after = i + 1 end
      local c = text:sub(i, after - 1)
      local f, b = fs and fs:sub(i, i):lower() or fg, bs and bs:sub(i, i):lower() or bg
      if not f:find("^%x$") then f = fg end
      if not b:find("^%x$") then b = bg end
      if c:find("^%c$") then c = c == "\t" and " " or "?" end
      local wide = unicode.width(c) == 2
      if row then
        if wide and (cx == w or cx == 0) then cell(row, cx, " ", f, b); cell(row, cx + 1, " ", f, b)
        else
          cell(row, cx, c, f, b)
          if wide then cell(row, cx + 1, "", f, b) end
        end
      end
      cx = cx + (wide and 2 or 1)
      i = after
    end
    drawRow(cy)
    drawCursor()
  end

  function win.write(text) put(tostring(text)) end
  function win.blit(text, f, b)
    if type(text) ~= "string" or type(f) ~= "string" or type(b) ~= "string" then error(tr("blit: drei Texte erwartet"), 2) end
    if #f ~= #text or #b ~= #text then error("Arguments must be the same length", 2) end
    put(text, f, b)
  end
  function win.redraw()
    for i = 1, h do drawRow(i) end
    drawCursor()
  end
  function win.clear()
    for i = 1, h do rows[i] = blank() end
    win.redraw()
  end
  function win.clearLine()
    if rows[cy] then rows[cy] = blank(); drawRow(cy); drawCursor() end
  end
  function win.scroll(n)
    local old = rows
    rows = {}
    for i = 1, h do rows[i] = old[i + n] or blank() end
    win.redraw()
  end
  function win.getCursorPos() return cx, cy end
  function win.setCursorPos(nx, ny) cx, cy = math.floor(nx), math.floor(ny); drawCursor() end
  function win.getCursorBlink() return blink end
  function win.setCursorBlink(on) blink = on == true; drawCursor() end
  function win.restoreCursor() drawCursor() end
  function win.getSize() return w, h end
  function win.isColor() return parent.isColor() end
  function win.getTextColor() return 1 << tonumber(fg, 16) end
  function win.getBackgroundColor() return 1 << tonumber(bg, 16) end
  function win.setTextColor(c) fg = colors.toBlit(c); drawCursor() end
  function win.setBackgroundColor(c) bg = colors.toBlit(c) end
  function win.getLine(i)
    local row = rows[i]
    if not row then return nil end
    return table.concat(row[1])
  end
  function win.isVisible() return visible end
  function win.setVisible(on)
    on = on == true
    if visible == on then return end
    visible = on
    if on then win.redraw() end
  end
  function win.getPosition() return x, y end
  function win.reposition(nx, ny, nw, nh, newParent)
    x, y, parent = nx or x, ny or y, newParent or parent
    if nw and nh and (nw ~= w or nh ~= h) then
      local old, ow, oh = rows, w, h
      w, h, rows = nw, nh, {}
      for i = 1, h do
        rows[i] = blank()
        if i <= oh then
          for n = 1, math.min(w, ow) do for k = 1, 3 do rows[i][k][n] = old[i][k][n] end end
          if w < ow and old[i][1][w + 1] == "" then rows[i][1][w] = " " end
        end
      end
    end
    win.redraw()
  end
  win.isColour, win.getTextColour, win.setTextColour = win.isColor, win.getTextColor, win.setTextColor
  win.getBackgroundColour, win.setBackgroundColour = win.getBackgroundColor, win.setBackgroundColor
  win.clear()
  return win
end
