-- Wegfindung (A*): Der Roboter kennt das Feld nicht, merkt sich jede Wand und plant dann neu
local G = 10                       -- Feld von -10 bis 10, Start in der Mitte
local wand, x, z, blick, ziele, plaene = {}, 0, 0, 0, 0, 0
local DX, DZ = {[0] = 0, 1, 0, -1}, {[0] = 1, 0, -1, 0}   -- 0 = geradeaus beim Start, dann links herum
local function nr(a, b) return (a + G) * 64 + b + G end
math.randomseed(os.getComputerID() * 7919)

local function weg(zx, zz)
  plaene = plaene + 1
  local start, ziel = nr(x, z), nr(zx, zz)
  local offen, g, von = {{start, 0, x, z}}, {[start] = 0}, {}
  while #offen > 0 do
    local b = 1
    for i = 2, #offen do if offen[i][2] < offen[b][2] then b = i end end
    local k = table.remove(offen, b)
    if k[1] == ziel then
      local w, at = {}, ziel
      while von[at] do table.insert(w, 1, von[at][2]) at = von[at][1] end
      return w
    end
    for d = 0, 3 do
      local a, c = k[3] + DX[d], k[4] + DZ[d]
      local n = nr(a, c)
      if math.abs(a) <= G and math.abs(c) <= G and not wand[n] then
        local neu = g[k[1]] + 1
        if not g[n] or neu < g[n] then
          g[n], von[n] = neu, {k[1], d}
          offen[#offen + 1] = {n, neu + math.abs(a - zx) + math.abs(c - zz), a, c}
        end
      end
    end
  end
end

local function drehe(d)
  local um = (d - blick) % 4
  if um == 3 then robot.turnRight() else for _ = 1, um do robot.turnLeft() end end
  blick = d
end

while true do
  local zx, zz = math.random(-G, G), math.random(-G, G)
  while x ~= zx or z ~= zz do
    local w = weg(zx, zz)
    if not w then break end        -- Ziel liegt in einer Wand
    for _, d in ipairs(w) do
      drehe(d)
      local ok, grund = robot.forward()
      if ok then x, z = x + DX[d], z + DZ[d]
      else
        wand[nr(x + DX[d], z + DZ[d])] = true
        if not robot.inspect() then print(grund) sleep(1) end
        break
      end
    end
  end
  ziele = ziele + 1
  if ziele % 5 == 0 then print(ziele .. " Ziele, " .. plaene .. " Wege geplant") end
end
