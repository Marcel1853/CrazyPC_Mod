-- Rechnen mit Punkten und Richtungen im Raum
vector = {}
local V = {}
local meta = {__index = V}

function vector.new(x, y, z)
  return setmetatable({x = tonumber(x) or 0, y = tonumber(y) or 0, z = tonumber(z) or 0}, meta)
end

function V:add(o) return vector.new(self.x + o.x, self.y + o.y, self.z + o.z) end
function V:sub(o) return vector.new(self.x - o.x, self.y - o.y, self.z - o.z) end
function V:mul(n) return vector.new(self.x * n, self.y * n, self.z * n) end
function V:div(n) return vector.new(self.x / n, self.y / n, self.z / n) end
function V:unm() return self:mul(-1) end
function V:dot(o) return self.x * o.x + self.y * o.y + self.z * o.z end
function V:cross(o)
  return vector.new(self.y * o.z - self.z * o.y, self.z * o.x - self.x * o.z, self.x * o.y - self.y * o.x)
end
function V:length() return math.sqrt(self:dot(self)) end
function V:normalize() return self:div(self:length()) end
function V:round(step)
  step = step or 1
  local function r(n) return math.floor(n / step + 0.5) * step end
  return vector.new(r(self.x), r(self.y), r(self.z))
end
function V:tostring() return self.x .. "," .. self.y .. "," .. self.z end
function V:equals(o) return self.x == o.x and self.y == o.y and self.z == o.z end

meta.__add, meta.__sub, meta.__div, meta.__unm = V.add, V.sub, V.div, V.unm
meta.__mul = function(a, b) if type(a) == "number" then return b:mul(a) end return a:mul(b) end
meta.__eq, meta.__tostring = V.equals, V.tostring
