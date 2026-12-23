-- Ergänzungen zur broadcast-API (Daten und Bilder auf einer Frequenz, der Rest kommt aus Java).

-- Wartet auf eine Sendung. frequency (optional): nur diese Frequenz (wird dafür geöffnet).
-- timeout (optional, Sekunden): danach kommt nil zurück.
-- Liefert: daten, qualität (0-1), absenderId, frequenz
function broadcast.receive(frequency, timeout)
  if frequency then broadcast.open(frequency) end
  local timer = timeout and os.startTimer(timeout)
  while true do
    local ev, f, data, quality, from = os.pullEvent()
    if ev == "broadcast_message" and (frequency == nil or f == frequency) then
      if timer then os.cancelTimer(timer) end
      return data, quality, from, f
    elseif ev == "timer" and f == timer then
      return nil
    end
  end
end
