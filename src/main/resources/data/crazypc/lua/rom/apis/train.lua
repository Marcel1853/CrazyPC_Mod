-- Nur auf der Automatik-Lok: goTo wartet bis zur Ankunft. Ergebnis: true oder false und der Grund
if train then
  local tr = os.translate
  local start = train.start
  train.start = nil

  function train.goTo(station, percent)
    local later, main = {}, not coroutine.isyieldable()
    local function finish(...)
      for _, l in ipairs(later) do os.queueEvent(table.unpack(l, 1, l.n)) end
      return ...
    end
    start(station, percent)
    local timer = os.startTimer(1)
    while true do
      local e = table.pack(os.pullEvent())
      if e[1] == "train_arrived" and e[3] == station then return finish(true) end
      if e[1] == "train_stuck" and e[3] == station then return finish(false, tr("Bahnhof nicht erreicht")) end
      if e[1] == "timer" and e[2] == timer then   -- von Hand angehalten oder umgeleitet?
        if train.getTarget() ~= station then
          if train.getStation() == station then return finish(true) end
          return finish(false, tr("Fahrt abgebrochen"))
        end
        timer = os.startTimer(1)
      elseif main and #later < 100 then   -- was inzwischen ankommt, bekommt das Programm danach
        later[#later + 1] = e
      end
    end
  end

  -- Weiterer Tab in den Logs: wie term, dazu print
  local open = train.openTab
  train.openTab = nil
  function train.tab(name)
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
