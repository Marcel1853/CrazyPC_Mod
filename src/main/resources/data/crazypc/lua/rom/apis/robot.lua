-- Nur auf Robotern: Alles wartet, bis er fertig ist. Ergebnis: true (bei Items die Anzahl) oder false und der Grund.
if robot then
  local start = robot.start
  robot.start = nil
  -- Was inzwischen ankommt (Funk, Timer), bekommt das Programm danach. In parallel holt sich jeder Teil seine Ereignisse selbst.
  local function wait(id)
    local later, main = {}, not coroutine.isyieldable()
    while true do
      local e = table.pack(os.pullEvent())
      if e[1] == "robot_done" then
        if e[2] == id then
          for _, l in ipairs(later) do os.queueEvent(table.unpack(l, 1, l.n)) end
          if e[3] and e[4] then return e[4] end
          return e[3], e[4]
        end
      elseif main and #later < 100 then
        later[#later + 1] = e
      end
    end
  end

  for _, name in ipairs({"forward", "back", "up", "down", "turnLeft", "turnRight", "dig", "place", "put", "take", "drop", "collect", "attack"}) do
    robot[name] = function(direction, count) return wait(start(name, direction, count)) end
  end
  function robot.scan(radius, block) return wait(start("scan", block, radius)) end

  -- Weiterer Tab in den Logs: wie term, dazu print
  local open = robot.openTab
  robot.openTab = nil
  function robot.tab(name)
    local tab = open(name)
    function tab.print(...)
      local before = term.redirect(tab)
      local lines = print(...)
      term.redirect(before)
      return lines
    end
    return tab
  end
end
