-- Ergänzungen zur enet-API (Ender-Netz, der Rest kommt aus Java).

-- Wartet auf eine Funknachricht. protocol (optional): nur Nachrichten mit diesem Protokoll.
-- timeout (optional, Sekunden): danach kommt nil zurück.
-- Liefert: absenderId, nachricht, protokoll
function enet.receive(protocol, timeout)
  local timer = timeout and os.startTimer(timeout)
  while true do
    local ev, a, b, c = os.pullEvent()
    if ev == "enet_message" and (protocol == nil or c == protocol) then
      if timer then os.cancelTimer(timer) end
      return a, b, c
    elseif ev == "timer" and a == timer then
      return nil
    end
  end
end
