-- Nur auf Robotern: Fahren und Drehen warten, bis die Bewegung fertig ist. Ergebnis: true oder false und der Grund.
if robot then
  local start = robot.start
  robot.start = nil
  for _, name in ipairs({"forward", "back", "up", "down", "turnLeft", "turnRight"}) do
    robot[name] = function()
      local id = start(name)
      while true do
        local _, done, ok, why = os.pullEvent("robot_done")
        if done == id then return ok, why end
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
