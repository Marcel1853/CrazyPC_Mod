-- Entschlüsselt den streng geheimen Code des Datenbunkers.
local tr = os.translate
local function color(c) if term.isColor() then term.setTextColor(c) end end
local SIGNS = "0123456789ABCDEF#$%&*+=?"
local CODE = "1234"

local function noise(n)
  local s = {}
  for i = 1, n do
    local k = math.random(#SIGNS)
    s[i] = SIGNS:sub(k, k)
  end
  return table.concat(s)
end

local function main()
  local w, h = term.getSize()
  term.clear()
  term.setCursorPos(1, 1)
  color(colors.red)
  print(tr("STRENG GEHEIM - NUR FÜR BUNKERPERSONAL"))
  color(colors.green)
  for _ = 1, 40 do
    print(noise(w - 1))
    sleep(0.05)
  end
  term.clear()
  local y = h // 2
  for found = 0, #CODE do
    for _ = 1, found < #CODE and 25 or 1 do
      term.setCursorPos(w // 2 - 8, y)
      color(colors.lightGray)
      term.write("Code:  ")
      color(colors.lime)
      term.write(CODE:sub(1, found))
      color(colors.green)
      term.write(noise(#CODE - found))
      sleep(0.05)
    end
  end
  sleep(2)
  term.setCursorPos(2, y + 2)
  color(colors.white)
  term.write(tr("Der Code lautet wirklich 1234."))
  sleep(2)
  term.setCursorPos(2, y + 3)
  color(colors.lightGray)
  term.write(tr("Die Tür hat übrigens einen Knopf."))
  sleep(2)
end

local ok, err = pcall(main)
color(colors.white)
local _, h = term.getSize()
term.setCursorPos(1, h)
print()
if not ok and not tostring(err):find(tr("Abgebrochen")) then printError(err) end
