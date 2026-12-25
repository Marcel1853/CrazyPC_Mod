-- Farben (Werte wie bei CC: 2^n)
colors = {
  white = 1, orange = 2, magenta = 4, lightBlue = 8, yellow = 16, lime = 32, pink = 64, gray = 128,
  lightGray = 256, cyan = 512, purple = 1024, blue = 2048, brown = 4096, green = 8192, red = 16384, black = 32768,
}
colors.grey, colors.lightGrey = colors.gray, colors.lightGray

function colors.combine(...)
  local r = 0
  for _, c in ipairs({...}) do r = r | c end
  return r
end

function colors.subtract(a, ...)
  for _, c in ipairs({...}) do a = a & ~c end
  return a
end

function colors.test(set, c) return (set & c) == c end

function colors.toBlit(c)
  local i = 0
  while c > 1 do c = c // 2; i = i + 1 end
  return ("0123456789abcdef"):sub(i + 1, i + 1)
end

function colors.fromBlit(hex)
  local n = type(hex) == "string" and #hex == 1 and tonumber(hex, 16)
  return n and 1 << n or nil
end

-- Farbe aus drei Anteilen von 0 bis 1, z. B. für gpu.setPaletteColor
function colors.packRGB(r, g, b)
  local function part(v) return math.floor(math.max(0, math.min(1, v)) * 255 + 0.5) end
  return part(r) << 16 | part(g) << 8 | part(b)
end

function colors.unpackRGB(rgb)
  return (rgb >> 16 & 255) / 255, (rgb >> 8 & 255) / 255, (rgb & 255) / 255
end

colours = colors

-- Tastencodes (GLFW)
keys = {
  space = 32, apostrophe = 39, comma = 44, minus = 45, period = 46, slash = 47,
  semicolon = 59, equals = 61, leftBracket = 91, backslash = 92, rightBracket = 93, grave = 96,
  escape = 256, enter = 257, tab = 258, backspace = 259, insert = 260, delete = 261,
  right = 262, left = 263, down = 264, up = 265, pageUp = 266, pageDown = 267, home = 268, ["end"] = 269,
  capsLock = 280, numPadEnter = 335,
  leftShift = 340, leftCtrl = 341, leftAlt = 342, rightShift = 344, rightCtrl = 345, rightAlt = 346,
}
for i = 0, 9 do keys[tostring(i)] = 48 + i end
local names = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine"}
for i, n in ipairs(names) do keys[n] = 47 + i end
for i = 0, 25 do keys[string.char(97 + i)] = 65 + i end
for i = 1, 12 do keys["f" .. i] = 289 + i end

local byCode = {}
for k, v in pairs(keys) do if type(v) == "number" and not byCode[v] then byCode[v] = k end end
function keys.getName(code) return byCode[code] end
