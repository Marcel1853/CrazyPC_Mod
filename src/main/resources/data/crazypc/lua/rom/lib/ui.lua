-- ui: Oberflächen mit Maus und Touch bauen. Laden mit: local ui = require("ui")
-- Maße in Zeichenfeldern (wie term), gezeichnet wird mit der Grafikkarte. Bausteine stehen in ui_teile.lua.
local tr = os.translate
local ui = {}

ui.theme = {
  bg = colors.black, panel = colors.gray, raised = colors.lightGray, accent = colors.blue,
  ok = colors.green, bad = colors.red, line = colors.brown, handle = colors.white,
  text = colors.white, muted = colors.lightGray,
}
-- Ab Grafikkarte Stufe 2: eigene Farbtöne für die Flächen (Text behält die Grundfarben)
ui.palette = {
  [colors.black] = {18, 21, 28}, [colors.gray] = {31, 37, 48}, [colors.lightGray] = {56, 66, 84},
  [colors.blue] = {62, 150, 255}, [colors.green] = {61, 220, 151}, [colors.red] = {229, 83, 75}, [colors.brown] = {80, 92, 112},
}

local teile = require("ui_teile")
local App = {}
App.__index = App
local Window = {}
Window.__index = Window

-- ---------------- Zeichnen (Koordinaten in Zeichenfeldern, ab 1) ----------------

local Painter = {}
Painter.__index = Painter

-- Fläche füllen und Text darin löschen
function Painter:clear(x, y, w, h, color)
  gpu.fillRect((x - 1) * self.cw + 1, (y - 1) * self.ch + 1, w * self.cw, h * self.ch, color)
  self.out.setBackgroundColor(colors.black)
  local first, last = math.max(1, x), math.min(self.w, x + w - 1)
  if last < first then return end
  local blank = (" "):rep(last - first + 1)
  for row = math.max(1, y), math.min(self.h, y + h - 1) do
    self.out.setCursorPos(first, row)
    self.out.write(blank)
  end
end

-- Rechteck in Pixeln mit abgerundeten Ecken (Radius r)
function Painter:box(px, py, pw, ph, color, r)
  r = math.min(r or 2, pw // 2, ph // 2)
  if self.cw < 4 then r = math.min(r, 2) end
  gpu.fillRect(px, py + r, pw, ph - 2 * r, color)
  for i = 0, r - 1 do
    local cut = r - math.floor(math.sqrt(r * r - (r - i - 0.5) ^ 2) + 0.5)
    gpu.fillRect(px + cut, py + i, pw - 2 * cut, 1, color)
    gpu.fillRect(px + cut, py + ph - 1 - i, pw - 2 * cut, 1, color)
  end
end

-- Text; der Hintergrund bleibt durchsichtig, was über max hinausgeht, wird gekürzt
function Painter:text(x, y, s, color, max)
  s = tostring(s)
  if max and unicode.width(s) > max then s = max > 1 and unicode.fit(s, max - 1) .. "…" or unicode.fit(s, math.max(0, max)) end
  if y < 1 or y > self.h then return end
  self.out.setBackgroundColor(colors.black)
  self.out.setTextColor(color or ui.theme.text)
  self.out.setCursorPos(x, y)
  self.out.write(s)
end

-- ---------------- Bausteine anlegen (für App und Fenster gleich) ----------------

local function addMethods(class)
  for kind, def in pairs(teile) do
    class[kind] = function(self, opts)
      local w = setmetatable({}, {__index = def})
      for k, v in pairs(opts or {}) do w[k] = v end
      w.kind, w.parent, w.app = kind, self, self.app
      w.x, w.y = w.x or 1, w.y or 1
      if def.init then w:init() end
      w.w, w.h = w.w or 10, w.h or 1
      self.widgets[#self.widgets + 1] = w
      w.dirty = true
      return w
    end
  end
  -- Baustein wieder entfernen
  class.remove = function(self, widget)
    for i, w in ipairs(self.widgets) do
      if w == widget then table.remove(self.widgets, i) break end
    end
    self.app.full = true
  end
end
addMethods(App)
addMethods(Window)

-- ---------------- App ----------------

-- target: nil = eigener Bildschirm, sonst Seite/Name eines erweiterten Monitors
function ui.new(target)
  if gpu.getTier() == 0 then error(tr("ui braucht eine Grafikkarte"), 2) end
  local app = setmetatable({widgets = {}, windows = {}, handlers = {}, timers = {}, captures = {}}, App)
  app.app, app.target, app.x, app.y, app.bg = app, target, 0, 0, ui.theme.bg
  app.out = target and peripheral.wrap(target) or term
  if not app.out then error(tr("Kein Monitor an ") .. tostring(target), 2) end
  app:resize()
  return app
end

function App:resize()
  if self.target then gpu.bind(self.target) else gpu.bind() end
  self.w, self.h = self.out.getSize()
  local cw, ch = gpu.getCellSize()
  self.painter = setmetatable({out = self.out, cw = cw, ch = ch, w = self.w, h = self.h}, Painter)
  self.full = true
  if gpu.getTier() >= 2 then
    for c, rgb in pairs(ui.palette) do gpu.setPaletteColor(c, rgb[1], rgb[2], rgb[3]) end
  end
end

-- Fenster zum Verschieben: {x, y, w, h, title, onClose, hidden}. Bausteine darin zählen ab der Zeile unter dem Titel.
function App:window(opts)
  local win = setmetatable({widgets = {}, app = self, bg = ui.theme.panel}, Window)
  for k, v in pairs(opts) do win[k] = v end
  win.wx, win.wy = win.x or 3, win.y or 3
  win.w, win.h = win.w or 24, win.h or 8
  win.x, win.y = win.wx - 1, win.wy
  if not win.hidden then win:open() end
  return win
end

-- Geschlossenes Fenster wieder zeigen; ein offenes kommt nach vorn
function Window:open()
  local list = self.app.windows
  for i, w in ipairs(list) do if w == self then table.remove(list, i) break end end
  list[#list + 1] = self
  self.hidden, self.app.full = false, true
end

-- Ändern wie bei Bausteinen: set{title = "Neu"} (text geht auch), set{hidden = true} schließt
function Window:set(values)
  for k, v in pairs(values) do
    if k == "text" then self.title = v elseif k ~= "hidden" then self[k] = v end
  end
  self.app.full = true
  if values.hidden == true then self:close() elseif values.hidden == false then self:open() end
end

function Window:close()
  for i, w in ipairs(self.app.windows) do
    if w == self then
      table.remove(self.app.windows, i)
      self.hidden, self.app.full = true, true
      local focus = self.app.focus
      if focus and focus.parent == self then focus.focused, self.app.focus = false, nil end
      if self.onClose then self:onClose() end
      return
    end
  end
end

function Window:move(x, y)
  local app = self.app
  self.wx, self.wy = math.max(1, math.min(app.w - self.w + 1, x)), math.max(1, math.min(app.h, y))
  self.x, self.y = self.wx - 1, self.wy
  app.full = true
end

-- fn alle sec Sekunden aufrufen
function App:every(sec, fn)
  self.timers[os.startTimer(sec)] = {sec = sec, fn = fn, due = os.clock() + sec}
end

local function runTimer(app, id)
  local t = app.timers[id]
  app.timers[id] = nil
  app:every(t.sec, t.fn)
  t.fn()
end

-- Hat ein onClick gewartet (sleep, read), sind Zeitgeber inzwischen unbemerkt abgelaufen: der am längsten überfällige
local function late(app)
  local id
  for i, t in pairs(app.timers) do
    if t.due < os.clock() and (not id or t.due < app.timers[id].due) then id = i end
  end
  return id
end

-- Beliebiges Ereignis behandeln: app:on("music_end", function(datei) ... end)
function App:on(event, fn)
  self.handlers[event] = self.handlers[event] or {}
  table.insert(self.handlers[event], fn)
end

function App:stop()
  self.running = false
end

local function drawWidget(app, w)
  w.dirty = false
  if w.hidden then return end
  w:draw(app.painter, w.parent.x + w.x, w.parent.y + w.y, ui.theme, w.parent.bg)
end

local function drawWindow(app, win, top)
  local p, t = app.painter, ui.theme
  p:clear(win.wx, win.wy, win.w, win.h, win.bg)
  p:clear(win.wx, win.wy, win.w, 1, top and t.accent or t.raised)
  p:text(win.wx + 1, win.wy, win.title or "", t.text, win.w - 5)
  p:text(win.wx + win.w - 2, win.wy, "x", t.text)
  for _, w in ipairs(win.widgets) do drawWidget(app, w) end
end

-- Zeichnet nur, was sich geändert hat
function App:draw()
  if self.target then gpu.bind(self.target) else gpu.bind() end
  if self.full then
    self.full = false
    self.painter:clear(1, 1, self.w, self.h, self.bg)
    for _, w in ipairs(self.widgets) do drawWidget(self, w) end
    for i, win in ipairs(self.windows) do drawWindow(self, win, i == #self.windows) end
    return
  end
  local below = false
  for _, w in ipairs(self.widgets) do
    if w.dirty then drawWidget(self, w) below = true end
  end
  for i, win in ipairs(self.windows) do
    if below then drawWindow(self, win, i == #self.windows)   -- darunter wurde gemalt
    else
      for _, w in ipairs(win.widgets) do
        if w.dirty then drawWidget(self, w) below = true end
      end
    end
  end
end

-- ---------------- Eingabe ----------------

local function inside(x, y, left, top, w, h)
  return x >= left and x < left + w and y >= top and y < top + h
end

local function widgetAt(container, x, y)
  for i = #container.widgets, 1, -1 do
    local w = container.widgets[i]
    if not w.hidden and inside(x, y, container.x + w.x, container.y + w.y, w.w, w.h) then return w end
  end
end

-- Position im Baustein: x/y in Zeichenfeldern ab 1, px/py in Pixeln ab 0
local function toLocal(app, w, m)
  local ax, ay = w.parent.x + w.x, w.parent.y + w.y
  return {x = m.x - ax + 1, y = m.y - ay + 1, px = m.px - 1 - (ax - 1) * app.painter.cw, py = m.py - 1 - (ay - 1) * app.painter.ch,
    player = m.player, inside = inside(m.x, m.y, ax, ay, w.w, w.h)}
end

local function press(app, m)
  local container = app
  for i = #app.windows, 1, -1 do
    local win = app.windows[i]
    if inside(m.x, m.y, win.wx, win.wy, win.w, win.h) then
      if i ~= #app.windows then
        table.remove(app.windows, i)
        table.insert(app.windows, win)
        app.full = true
      end
      if m.y == win.wy then
        if m.x >= win.wx + win.w - 3 then win:close()
        else app.captures[m.player] = {window = win, dx = m.x - win.wx, dy = m.y - win.wy} end
        return
      end
      container = win
      break
    end
  end
  local w = widgetAt(container, m.x, m.y)
  if app.focus and app.focus ~= w then app.focus.focused = false app.focus.dirty = true app.focus = nil end
  if not w or w.disabled then return end
  app.captures[m.player] = {widget = w}
  if w.press then w:press(toLocal(app, w, m)) end
end

local function pointer(app, kind, m)
  -- Ohne Pixelangabe die Mitte des Zeichenfelds nehmen
  m.px = m.px or (m.x - 1) * app.painter.cw + app.painter.cw // 2 + 1
  m.py = m.py or (m.y - 1) * app.painter.ch + app.painter.ch // 2 + 1
  m.player = m.player or ""
  local held = app.captures[m.player]
  if kind == "press" then press(app, m)
  elseif kind == "drag" and held then
    if held.window then held.window:move(m.x - held.dx, m.y - held.dy)
    elseif held.widget.drag then held.widget:drag(toLocal(app, held.widget, m)) end
  elseif kind == "release" and held then
    app.captures[m.player] = nil
    if held.widget and held.widget.release then held.widget:release(toLocal(app, held.widget, m)) end
  elseif kind == "scroll" then
    local container = app
    for _, win in ipairs(app.windows) do
      if inside(m.x, m.y, win.wx, win.wy, win.w, win.h) then container = win end
    end
    local w = widgetAt(container, m.x, m.y)
    if w and w.scroll and not w.disabled then w:scroll(m.dir) end
  end
end

local MOUSE = {mouse_click = "press", mouse_drag = "drag", mouse_up = "release"}
local TOUCH = {monitor_touch = "press", monitor_drag = "drag", monitor_up = "release"}

-- Ein Ereignis verarbeiten (nur nötig, wenn du eine eigene Schleife statt app:run() benutzt)
function App:event(ev, a, b, c, d, e, f, g)
  if MOUSE[ev] and not self.target then
    pointer(self, MOUSE[ev], {x = b, y = c, px = d, py = e, player = f})
  elseif TOUCH[ev] and a == self.target then
    pointer(self, TOUCH[ev], {x = b, y = c, px = d, py = e, player = f})
  elseif ev == "mouse_scroll" and not self.target then
    pointer(self, "scroll", {dir = a, x = b, y = c, px = d, py = e, player = f})
  elseif ev == "monitor_scroll" and a == self.target then
    pointer(self, "scroll", {dir = b, x = c, y = d, px = e, py = f, player = g})
  elseif ev == "monitor_resize" and a == self.target then self:resize()
  elseif ev == "timer" and self.timers[a] then runTimer(self, a)
  elseif (ev == "char" or ev == "key" or ev == "paste") and self.focus and self.focus[ev] then
    self.focus[ev](self.focus, a)
  end
  for _, fn in ipairs(self.handlers[ev] or {}) do fn(a, b, c, d, e, f, g) end
end

-- Läuft, bis app:stop() gerufen oder das Programm mit Strg+T beendet wird
function App:run()
  self.running = true
  local ok, err = pcall(function()
    while self.running do
      self:draw()
      local id = late(self)
      if id then os.queueEvent("late") end   -- damit pullEventRaw nicht wartet
      local ev = table.pack(os.pullEventRaw())
      if ev[1] == "terminate" then break end
      self:event(table.unpack(ev, 1, ev.n))
      if id and self.timers[id] and self.running then runTimer(self, id) end
    end
  end)
  pcall(function()
    if self.target then gpu.bind(self.target) end
    gpu.resetPalette()
    gpu.clear()
    self.out.setBackgroundColor(colors.black)
    self.out.setTextColor(colors.white)
    self.out.clear()
    self.out.setCursorPos(1, 1)
    gpu.bind()
  end)
  if not ok then error(err, 0) end
end

return ui
