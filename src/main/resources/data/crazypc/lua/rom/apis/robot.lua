-- Nur auf Robotern: Alles wartet, bis er fertig ist. Ergebnis: true (bei Items die Anzahl) oder false und der Grund.
if robot then
  local start = robot.start
  robot.start = nil
  for _, name in ipairs({"forward", "back", "up", "down", "turnLeft", "turnRight", "dig", "place", "put", "take", "drop", "collect", "attack"}) do
    robot[name] = function(direction, count)
      local id = start(name, direction, count)
      while true do
        local _, done, ok, result = os.pullEvent("robot_done")
        if done == id then
          if ok and result then return result end
          return ok, result
        end
      end
    end
  end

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
