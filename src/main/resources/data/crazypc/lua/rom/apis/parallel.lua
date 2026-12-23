parallel = {}

local function runAll(fns, waitAll)
  local cos, filters = {}, {}
  for i, f in ipairs(fns) do cos[i] = coroutine.create(f) end
  local alive = #cos
  local ev = {n = 0}
  while true do
    for i, co in ipairs(cos) do
      if co and (filters[i] == nil or filters[i] == ev[1] or ev[1] == "terminate") then
        local ok, filter = coroutine.resume(co, table.unpack(ev, 1, ev.n))
        if not ok then error(filter, 0) end
        filters[i] = filter
        if coroutine.status(co) == "dead" then
          if not waitAll then return i end
          cos[i] = false
          alive = alive - 1
          if alive == 0 then return end
        end
      end
    end
    ev = table.pack(os.pullEventRaw())
  end
end

function parallel.waitForAny(...) return runAll({...}, false) end
function parallel.waitForAll(...) return runAll({...}, true) end
