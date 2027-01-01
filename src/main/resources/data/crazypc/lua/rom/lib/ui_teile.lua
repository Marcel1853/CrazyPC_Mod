-- Die Bausteine von ui: label, button, switch, slider, knob, list, progress, input.
-- Jeder Baustein hat x, y, w, h (Zeichenfelder) und zeichnet sich in draw(painter, x, y, theme, hintergrund).
local teile = {}

-- Werte ändern und neu zeichnen: baustein:set{text = "Hallo", value = 5}
local function set(self, values)
  for k, v in pairs(values) do
    if self[k] ~= v then
      self[k] = v
      self.dirty = true
      if k == "hidden" then self.app.full = true end
    end
  end
  return self
end

local function part(def)
  def.set = set
  return def
end

-- Wert auf Schrittweite und Grenzen bringen; ruft onChange nur bei echter Änderung
local function change(self, v)
  local step = self.step
  v = self.min + math.floor((v - self.min) / step + 0.5) * step
  v = math.max(self.min, math.min(self.max, v))
  if v == self.value then return end
  self.value, self.dirty = v, true
  if self.onChange then self:onChange(v) end
end

local function range(self)
  self.min, self.max = self.min or 0, self.max or 100
  self.step = self.step or 1
  self.value = self.value or self.min
end

local function part01(self)
  return self.max == self.min and 0 or (self.value - self.min) / (self.max - self.min)
end

-- Mausrad: in 20 Schritten über den ganzen Bereich
local function scrollValue(self, dir)
  change(self, self.value - dir * math.max(self.step, (self.max - self.min) / 20))
end

-- ---------------- Text ----------------

teile.label = part{
  init = function(self)
    self.text = self.text or ""
    self.w = self.w or unicode.width(self.text)
  end,
  draw = function(self, p, x, y, t, bg)
    p:clear(x, y, self.w, self.h, bg)
    local s = tostring(self.text)
    local dx = self.align == "center" and math.max(0, (self.w - unicode.width(s)) // 2) or self.align == "right" and math.max(0, self.w - unicode.width(s)) or 0
    p:text(x + dx, y, s, self.color or t.text, self.w)
  end,
}

-- ---------------- Knopf: {text, onClick, color} ----------------

teile.button = part{
  init = function(self)
    self.text = self.text or "OK"
    self.w = self.w or unicode.width(self.text) + 4
  end,
  draw = function(self, p, x, y, t, bg)
    p:clear(x, y, self.w, self.h, bg)
    local c = self.disabled and t.panel or self.down and t.line or self.color or t.raised
    p:box((x - 1) * p.cw + 1, (y - 1) * p.ch + 1, self.w * p.cw, self.h * p.ch, c, self.h > 1 and 5 or 3)
    local s = tostring(self.text)
    p:text(x + math.max(0, (self.w - unicode.width(s)) // 2), y + (self.h - 1) // 2, s, self.disabled and t.muted or t.text, self.w)
  end,
  press = function(self) self:set{down = true} end,
  drag = function(self, m) self:set{down = m.inside} end,
  release = function(self, m)
    self:set{down = false}
    if m.inside and self.onClick then self:onClick(m.player) end
  end,
}

-- ---------------- Schalter: {text, value, onChange} ----------------

teile.switch = part{
  init = function(self)
    self.text, self.value = self.text or "", self.value or false
    self.w = self.w or unicode.width(self.text) + 6
  end,
  draw = function(self, p, x, y, t, bg)
    p:clear(x, y, self.w, self.h, bg)
    local px, py, pw = (x - 1) * p.cw + 1, (y - 1) * p.ch + 1, 4 * p.cw
    p:box(px, py, pw, p.ch, self.value and t.ok or t.raised, 9)
    local k = math.max(2, pw // 2 - 2)
    p:box(self.value and px + pw - k - 1 or px + 1, py + 1, k, math.max(1, p.ch - 2), t.handle, 9)
    p:text(x + 5, y, self.text, t.text, self.w - 5)
  end,
  press = function(self)
    self:set{value = not self.value}
    if self.onChange then self:onChange(self.value) end
  end,
}

-- ---------------- Schieber: {value, min, max, step, vertical, onChange} ----------------

local function slide(self, m)
  local p = self.app.painter
  local len = self.vertical and self.h * p.ch or self.w * p.cw
  local pos = self.vertical and len - 1 - m.py or m.px
  change(self, self.min + (self.max - self.min) * math.max(0, math.min(1, (pos - 1) / math.max(1, len - 3))))
end

teile.slider = part{
  init = function(self)
    range(self)
    self.w, self.h = self.w or (self.vertical and 2 or 20), self.h or (self.vertical and 8 or 1)
  end,
  draw = function(self, p, x, y, t, bg)
    p:clear(x, y, self.w, self.h, bg)
    local px, py, pw, ph = (x - 1) * p.cw + 1, (y - 1) * p.ch + 1, self.w * p.cw, self.h * p.ch
    local f, grip, color = part01(self), math.max(2, p.cw // 2 + 1), self.color or t.accent
    if self.vertical then
      local bar = math.max(1, pw // 4)
      local bx, pos = px + (pw - bar) // 2, py + math.floor((1 - f) * (ph - grip))
      p:box(bx, py, bar, ph, t.raised, 1)
      gpu.fillRect(bx, pos, bar, py + ph - pos, color)
      p:box(px, pos, pw, grip, t.handle, 1)
    else
      local bar = math.max(1, ph // 3)
      local by, pos = py + (ph - bar) // 2, px + math.floor(f * (pw - grip))
      p:box(px, by, pw, bar, t.raised, 1)
      gpu.fillRect(px, by, pos - px + 1, bar, color)
      p:box(pos, py, grip, ph, t.handle, 1)
    end
  end,
  press = slide, drag = slide, scroll = scrollValue,
}

-- ---------------- Drehregler: {text, value, min, max, step, onChange} ----------------
-- Der Zeiger folgt der Maus im Kreis: unten links = kleinster, unten rechts = größter Wert.

local function turn(self, m, dragging)
  local p = self.app.painter
  local dx, dy = m.px - self.w * p.cw / 2, m.py - (self.h - 1) * p.ch / 2
  if dx * dx + dy * dy < 2 then return end
  local angle = math.deg(math.atan2(dx, -dy))
  local f = math.max(0, math.min(1, (angle + 135) / 270))
  if dragging and math.abs(f - part01(self)) > 0.6 then return end   -- nicht unten herum überspringen
  change(self, self.min + (self.max - self.min) * f)
end

teile.knob = part{
  init = function(self)
    range(self)
    self.text = self.text or ""
    self.w, self.h = self.w or 9, self.h or 5
  end,
  draw = function(self, p, x, y, t, bg)
    p:clear(x, y, self.w, self.h, bg)
    local pw, ph = self.w * p.cw, (self.h - 1) * p.ch
    local cx, cy = (x - 1) * p.cw + pw // 2 + 1, (y - 1) * p.ch + ph // 2 + 1
    local r, f = math.max(2, math.min(pw, ph) // 2 - 1), part01(self)
    local function at(part, radius)
      local a = math.rad(part * 270 - 135)
      return math.floor(cx + math.sin(a) * radius + 0.5), math.floor(cy - math.cos(a) * radius + 0.5)
    end
    -- Skala außen, Knopf innen, Zeiger
    local dots = r >= 10 and 20 or 10
    for i = 0, dots do
      local sx, sy = at(i / dots, r)
      gpu.setPixel(sx, sy, i / dots <= f + 0.001 and (self.color or t.accent) or t.line)
    end
    local inner = math.max(1, r - 2)
    gpu.drawCircle(cx, cy, inner, t.raised, true)
    local x1, y1 = at(f, inner * 0.3)
    local x2, y2 = at(f, inner - 1)
    gpu.drawLine(x1, y1, x2, y2, t.handle)
    local s = (self.text ~= "" and self.text .. " " or "") .. math.floor(self.value * 100 + 0.5) / 100
    s = s:gsub("%.0$", "")
    p:text(x + math.max(0, (self.w - unicode.width(s)) // 2), y + self.h - 1, s, t.text, self.w)
  end,
  press = function(self, m) turn(self, m, false) end,
  drag = function(self, m) turn(self, m, true) end,
  scroll = scrollValue,
}

-- ---------------- Liste: {items, selected, onSelect} – ziehen oder Mausrad blättert ----------------

teile.list = part{
  init = function(self)
    self.items, self.first = self.items or {}, 1
    self.w, self.h = self.w or 20, self.h or 5
  end,
  draw = function(self, p, x, y, t)
    p:clear(x, y, self.w, self.h, t.panel)
    self.first = math.max(1, math.min(#self.items - self.h + 1, self.first))   -- die Liste kann kürzer geworden sein
    for i = 0, self.h - 1 do
      local n = self.first + i
      if self.items[n] ~= nil then
        if n == self.selected then
          gpu.fillRect((x - 1) * p.cw + 1, (y + i - 1) * p.ch + 1, (self.w - 1) * p.cw, p.ch, self.color or t.accent)
        end
        p:text(x + 1, y + i, self.items[n], t.text, self.w - 3)
      end
    end
    if #self.items > self.h then
      local h = self.h * p.ch
      local size = math.max(2, h * self.h // #self.items)
      local pos = (self.first - 1) * (h - size) // (#self.items - self.h)
      gpu.fillRect((x + self.w - 1) * p.cw - 1, (y - 1) * p.ch + 1 + pos, 2, size, t.line)
    end
  end,
  -- so blättern, dass Eintrag n ganz oben steht
  scrollTo = function(self, n)
    self:set{first = math.max(1, math.min(#self.items - self.h + 1, n))}
  end,
  press = function(self, m) self.grab, self.moved = {y = m.y, first = self.first}, false end,
  drag = function(self, m)
    if m.y ~= self.grab.y then self.moved = true end
    self:scrollTo(self.grab.first + self.grab.y - m.y)
  end,
  release = function(self, m)
    local n = self.first + m.y - 1
    if self.moved or not m.inside or self.items[n] == nil then return end
    self:set{selected = n}
    if self.onSelect then self:onSelect(n, self.items[n], m.player) end
  end,
  scroll = function(self, dir) self:scrollTo(self.first + dir * 2) end,
}

-- ---------------- Fortschritt: {value = 0 bis max, max = 1} ----------------

teile.progress = part{
  init = function(self) self.value, self.max = self.value or 0, self.max or 1 end,
  draw = function(self, p, x, y, t, bg)
    p:clear(x, y, self.w, self.h, bg)
    local px, pw = (x - 1) * p.cw + 1, self.w * p.cw
    local bar = math.max(1, p.ch // 3)
    local py = (y - 1) * p.ch + 1 + (p.ch - bar) // 2
    gpu.fillRect(px, py, pw, bar, t.raised)
    gpu.fillRect(px, py, math.floor(pw * math.max(0, math.min(1, (tonumber(self.value) or 0) / self.max))), bar, self.color or t.accent)
  end,
}

-- ---------------- Eingabefeld: {text, hint, onEnter, onChange} ----------------

teile.input = part{
  init = function(self) self.text = self.text or "" end,
  draw = function(self, p, x, y, t, bg)
    p:clear(x, y, self.w, self.h, bg)
    p:box((x - 1) * p.cw + 1, (y - 1) * p.ch + 1, self.w * p.cw, self.h * p.ch, self.focused and t.line or t.raised, 1)
    local s = self.text .. (self.focused and "_" or "")
    if s == "" then p:text(x + 1, y, self.hint or "", t.muted, self.w - 2)
    else
      while s ~= "" and unicode.width(s) > self.w - 2 do s = s:sub(unicode.next(s, 0) + 1) end
      p:text(x + 1, y, s, t.text)
    end
  end,
  press = function(self)
    self.app.focus = self
    self:set{focused = true}
  end,
  char = function(self, c)
    self:set{text = self.text .. c}
    if self.onChange then self:onChange(self.text) end
  end,
  key = function(self, k)
    if k == keys.backspace and self.text ~= "" then
      self:set{text = self.text:sub(1, unicode.prev(self.text, #self.text))}
      if self.onChange then self:onChange(self.text) end
    elseif k == keys.enter and self.onEnter then self:onEnter(self.text) end
  end,
}
teile.input.paste = teile.input.char

return teile
