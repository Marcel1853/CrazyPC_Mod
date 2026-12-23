-- Ergänzungen zur network-API (der Rest kommt aus Java).

-- Wartet auf eine Nachricht. protocol (optional): nur Nachrichten mit diesem Protokoll.
-- timeout (optional, Sekunden): danach kommt nil zurück.
-- Liefert: absenderId, nachricht, protokoll
function network.receive(protocol, timeout)
  local timer = timeout and os.startTimer(timeout)
  while true do
    local ev, a, b, c = os.pullEvent()
    if ev == "network_message" and (protocol == nil or c == protocol) then
      if timer then os.cancelTimer(timer) end
      return a, b, c
    elseif ev == "timer" and a == timer then
      return nil
    end
  end
end

-- Sucht einen Computer im Netz nach seinem Namen (Label). Liefert seine ID oder nil.
function network.lookup(label)
  for _, c in ipairs(network.getComputers()) do
    if c.label == label then return c.id end
  end
  return nil
end
