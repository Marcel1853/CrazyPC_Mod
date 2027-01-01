-- Einfacher Texteditor mit Lua-Syntaxfarben
-- Strg+S speichern, Strg+Q beenden, Strg+R speichern und ausführen
local tr = os.translate
local name = ...
if not name then print(tr("Benutzung: edit <datei>")) return end
local path = shell.resolve(name)
if fs.exists(path) and fs.isDir(path) then printError(tr("Das ist ein Verzeichnis.")) return end
local readOnly = fs.exists(path) and fs.isReadOnly(path)

local lines = {}
if fs.exists(path) then
  local h = fs.open(path, "r")
  local text = h.readAll() or ""
  h.close()
  for l in (text .. "\n"):gmatch("(.-)\r?\n") do lines[#lines + 1] = l:gsub("\t", "  ") end
  if #lines > 1 and lines[#lines] == "" then table.remove(lines) end
end
if #lines == 0 then lines[1] = "" end

local w, h = term.getSize()
local cx, cy = 1, 1          -- Cursor (Spalte, Zeile) im Text
local sx, sy = 0, 0          -- Scrollversatz
local ctrl = false
local status = readOnly and tr("Nur lesen. Strg+Q beendet.") or tr("Strg+S speichern, Strg+Q beenden, Strg+R ausführen")
local modified = false
local color = term.isColor()

local keywords = {}
for k in ("and break do else elseif end false for function if in local nil not or repeat return then true until while"):gmatch("%a+") do
  keywords[k] = true
end

local function drawLine(y)
  local line = lines[sy + y]
  term.setCursorPos(1, y)
  term.setBackgroundColor(colors.black)
  term.clearLine()
  if not line then return end
  local visible = unicode.fit(line:sub(sx + 1), w)
  if not color then term.write(visible) return end
  local i = 1
  while i <= #visible do
    local rest = visible:sub(i)
    local tok, col
    if rest:match("^%-%-") then tok, col = rest, colors.green
    elseif rest:match('^"') then tok = rest:match('^"[^"]*"?'); col = colors.red
    elseif rest:match("^'") then tok = rest:match("^'[^']*'?"); col = colors.red
    elseif rest:match("^%d") then tok = rest:match("^[%d%.x]+"); col = colors.magenta
    elseif rest:match("^[%a_]") then
      tok = rest:match("^[%a_][%w_]*")
      col = keywords[tok] and colors.yellow or colors.white
    else tok, col = rest:sub(1, 1), colors.lightGray end
    term.setTextColor(col)
    term.write(tok)
    i = i + #tok
  end
  term.setTextColor(colors.white)
end

local function drawStatus()
  term.setCursorPos(1, h)
  term.setBackgroundColor(colors.gray)
  term.setTextColor(colors.yellow)
  term.clearLine()
  local info = string.format(" %s%s  %d:%d", fs.getName(path), modified and "*" or "", cy, cx)
  term.write(info .. "  " .. status)
  term.setBackgroundColor(colors.black)
  term.setTextColor(colors.white)
end

local function redraw()
  for y = 1, h - 1 do drawLine(y) end
  drawStatus()
  term.setCursorPos(unicode.width(lines[cy]:sub(sx + 1, cx - 1)) + 1, cy - sy)
end

local function clampScroll()
  local line = lines[cy]
  if cx - sx < 1 then sx = cx - 1 elseif cx - sx > w then sx = unicode.next(line, cx - w - 1) end
  while sx < cx - 1 and unicode.width(line:sub(sx + 1, cx - 1)) >= w do sx = unicode.next(line, sx) end
  if cy - sy < 1 then sy = cy - 1 elseif cy - sy > h - 1 then sy = cy - (h - 1) end
end

local function save()
  if readOnly then status = tr("Datei ist schreibgeschützt."); return false end
  -- Bei voller Festplatte darf der Editor nicht abstürzen, sonst ist der Text weg
  local ok, err = pcall(function()
    local f = assert(fs.open(path, "w"))
    f.write(table.concat(lines, "\n"))
    f.close()
  end)
  if not ok then status = tr("Speichern fehlgeschlagen.") .. " " .. tostring(err); return false end
  modified = false
  status = tr("Gespeichert.")
  return true
end

local function insert(text)
  if readOnly then return end
  local l = lines[cy]
  lines[cy] = l:sub(1, cx - 1) .. text .. l:sub(cx)
  cx = cx + #text
  modified = true
end

local function paste(text)
  if readOnly then return end
  local first = true
  for part in (text:gsub("\r", ""):gsub("\t", "  ") .. "\n"):gmatch("(.-)\n") do
    if not first then
      local l = lines[cy]
      lines[cy] = l:sub(1, cx - 1)
      table.insert(lines, cy + 1, l:sub(cx))
      cy, cx = cy + 1, 1
    end
    first = false
    insert(part)
  end
end

term.clear()
term.setCursorBlink(true)
redraw()

while true do
  local ev, p1 = os.pullEventRaw()
  if ev == "terminate" then break
  elseif ev == "key" then
    if p1 == keys.leftCtrl or p1 == keys.rightCtrl then ctrl = true
    elseif p1 == keys.rightAlt then ctrl = false   -- AltGr kommt unter Windows als Strg+Alt
    elseif ctrl and p1 == keys.s then save()
    elseif ctrl and p1 == keys.q then break
    elseif ctrl and p1 == keys.r then
      if save() then
        term.setCursorBlink(false)
        term.clear(); term.setCursorPos(1, 1)
        shell.run('"/' .. path .. '"')
        print(tr("\nZurück zum Editor mit beliebiger Taste."))
        os.pullEvent("key")
        ctrl = false
        term.setCursorBlink(true)
      end
    elseif p1 == keys.up then if cy > 1 then cy = cy - 1; cx = math.min(cx, #lines[cy] + 1) end
    elseif p1 == keys.down then if cy < #lines then cy = cy + 1; cx = math.min(cx, #lines[cy] + 1) end
    elseif p1 == keys.left then
      if cx > 1 then cx = unicode.prev(lines[cy], cx - 1) + 1 elseif cy > 1 then cy = cy - 1; cx = #lines[cy] + 1 end
    elseif p1 == keys.right then
      if cx <= #lines[cy] then cx = unicode.next(lines[cy], cx - 1) + 1 elseif cy < #lines then cy = cy + 1; cx = 1 end
    elseif p1 == keys.home then cx = 1
    elseif p1 == keys["end"] then cx = #lines[cy] + 1
    elseif p1 == keys.pageUp then cy = math.max(1, cy - (h - 2)); cx = math.min(cx, #lines[cy] + 1)
    elseif p1 == keys.pageDown then cy = math.min(#lines, cy + (h - 2)); cx = math.min(cx, #lines[cy] + 1)
    elseif p1 == keys.tab then insert("  ")
    elseif (p1 == keys.enter or p1 == keys.numPadEnter) and not readOnly then
      local l = lines[cy]
      local indent = l:match("^%s*")
      lines[cy] = l:sub(1, cx - 1)
      table.insert(lines, cy + 1, indent .. l:sub(cx))
      cy = cy + 1
      cx = #indent + 1
      modified = true
    elseif p1 == keys.backspace and not readOnly then
      if cx > 1 then
        local l = lines[cy]
        local before = unicode.prev(l, cx - 1)
        lines[cy] = l:sub(1, before) .. l:sub(cx)
        cx = before + 1
      elseif cy > 1 then
        cx = #lines[cy - 1] + 1
        lines[cy - 1] = lines[cy - 1] .. lines[cy]
        table.remove(lines, cy)
        cy = cy - 1
      end
      modified = true
    elseif p1 == keys.delete and not readOnly then
      local l = lines[cy]
      if cx <= #l then lines[cy] = l:sub(1, cx - 1) .. l:sub(unicode.next(l, cx - 1) + 1)
      elseif cy < #lines then lines[cy] = l .. lines[cy + 1]; table.remove(lines, cy + 1) end
      modified = true
    end
    clampScroll()
    redraw()
  elseif ev == "key_up" then
    if p1 == keys.leftCtrl or p1 == keys.rightCtrl then ctrl = false end
  elseif ev == "char" and not ctrl then
    insert(p1)
    clampScroll()
    redraw()
  elseif ev == "paste" then
    paste(p1)
    clampScroll()
    redraw()
  elseif ev == "term_resize" then
    w, h = term.getSize()
    redraw()
  end
end

term.setCursorBlink(false)
term.setBackgroundColor(colors.black)
term.clear()
term.setCursorPos(1, 1)
