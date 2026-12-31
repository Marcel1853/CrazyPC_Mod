parallel = {}

-- Welche Koroutinen eine andere gerade mit parallel laufen lässt: Wird sie beendet, enden sie mit
local children = {}

local function close(cos)
  for _, co in ipairs(cos) do
    if co and coroutine.status(co) == "suspended" then
      if children[co] then close(children[co]) end
      children[co] = nil
      coroutine.close(co)
    end
  end
end

local function runAll(fns, waitAll)
  local cos, filters = {}, {}
  local me = coroutine.running()
  local outer = me and children[me]
  if me then children[me] = cos end
  -- Am Ende alle anhalten, die noch warten; sonst sind nach vielen Aufrufen alle Plätze belegt
  local function finish()
    if me then children[me] = outer end
    close(cos)
  end
  local alive = #fns
  if alive == 0 then finish() return end
  local ev = {n = 0}
  while true do
    for i, f in ipairs(fns) do
      if cos[i] == nil then cos[i] = coroutine.create(f) end
      local co = cos[i]
      if co and (filters[i] == nil or filters[i] == ev[1] or ev[1] == "terminate") then
        local ok, filter = coroutine.resume(co, table.unpack(ev, 1, ev.n))
        if not ok then finish(); error(filter, 0) end
        filters[i] = filter
        if coroutine.status(co) == "dead" then
          if not waitAll then finish(); return i end
          children[co] = nil
          cos[i] = false
          alive = alive - 1
          if alive == 0 then finish(); return end
        end
      end
    end
    ev = table.pack(os.pullEventRaw())
  end
end

function parallel.waitForAny(...) return runAll({...}, false) end
function parallel.waitForAll(...) return runAll({...}, true) end
