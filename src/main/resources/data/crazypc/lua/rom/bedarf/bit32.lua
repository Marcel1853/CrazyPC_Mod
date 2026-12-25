-- Rechnen mit einzelnen Bits (32 Bit). Lua kann das auch direkt: a & b, a | b, a ~ b, a << n, a >> n
bit32 = {}
local MASK = 0xFFFFFFFF

local function int(n) return math.floor(n) & MASK end

local function fold(start, fn)
  return function(...)
    local r = start
    for i = 1, select("#", ...) do r = fn(r, int((select(i, ...)))) end
    return r
  end
end
bit32.band = fold(MASK, function(a, b) return a & b end)
bit32.bor = fold(0, function(a, b) return a | b end)
bit32.bxor = fold(0, function(a, b) return a ~ b end)
function bit32.bnot(a) return ~int(a) & MASK end
function bit32.btest(...) return bit32.band(...) ~= 0 end

function bit32.lshift(a, n)
  if n < 0 then return bit32.rshift(a, -n) end
  return n > 31 and 0 or (int(a) << n) & MASK
end
function bit32.rshift(a, n)
  if n < 0 then return bit32.lshift(a, -n) end
  return n > 31 and 0 or int(a) >> n
end
function bit32.arshift(a, n)
  a = int(a)
  if n <= 0 or a < 0x80000000 then return bit32.rshift(a, n) end
  if n > 31 then return MASK end
  return a >> n | (MASK << (32 - n)) & MASK
end
function bit32.lrotate(a, n)
  a, n = int(a), n % 32
  if n == 0 then return a end
  return (a << n | a >> (32 - n)) & MASK
end
function bit32.rrotate(a, n) return bit32.lrotate(a, -n) end

local function field(pos, width)
  width = width or 1
  if pos < 0 or width < 1 or pos + width > 32 then error("trying to access non-existent bits", 3) end
  return width == 32 and MASK or (1 << width) - 1
end
function bit32.extract(a, pos, width)
  local m = field(pos, width)
  return int(a) >> pos & m
end
function bit32.replace(a, v, pos, width)
  local m = field(pos, width)
  return int(a) & ~(m << pos) & MASK | (int(v) & m) << pos
end
