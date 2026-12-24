-- TURBO CPU 3000 – macht deinen Computer schneller. Ganz bestimmt.
local tr = os.translate
local w = term.getSize()

local function color(c) if term.isColor() then term.setTextColor(c) end end

local function bar(y, percent, c)
  local len = w - 10
  local full = math.floor(len * percent / 100)
  term.setCursorPos(2, y)
  color(c)
  term.write(("#"):rep(full))
  color(colors.gray)
  term.write(("-"):rep(len - full))
  color(colors.white)
  term.write((" %3d %%"):format(percent))
end

local function line(y, text, c)
  term.setCursorPos(2, y)
  term.clearLine()
  color(c or colors.white)
  term.write(text)
end

local function main()
  term.clear()
  line(2, "TURBO CPU 3000", colors.orange)
  local steps = {[0] = tr("Schrauben werden gelockert ..."), [20] = tr("Elektronen werden angeschubst ..."), [45] = tr("Bremsen werden ausgebaut ..."),
    [70] = tr("Rallyestreifen werden aufgeklebt ..."), [90] = tr("Gleich! Festhalten! ...")}
  for p = 0, 99 do
    if steps[p] then line(4, steps[p]) end
    bar(6, p, p > 80 and colors.red or colors.lime)
    sleep(p > 90 and 0.3 or 0.05)
  end
  sleep(2)
  line(4, tr("Hoppla."), colors.red)
  sleep(1.5)
  for p = 99, 0, -3 do
    bar(6, p, colors.red)
    sleep(0.05)
  end
  line(8, tr("Fertig! Deine CPU ist jetzt genauso schnell wie vorher."), colors.lime)
  line(9, tr("Gern geschehen."), colors.lightGray)
end

local ok, err = pcall(main)
color(colors.white)
term.setCursorPos(1, 11)
if not ok and not tostring(err):find(tr("Abgebrochen")) then printError(err) end
