# Events
Programs often wait for something to happen: a key press, a redstone signal, a click on the monitor. That's what `os.pullEvent()` is for.

```lua
while true do
  local event, a, b, c = os.pullEvent()
  print(event, a, b, c)
end
```
With a name it waits for a specific one: `os.pullEvent("key")`.

## All events
| Event | When |
|---|---|
| `key`, `key_up`, `char`, `paste` | keyboard |
| `mouse_click`, `mouse_up`, `mouse_drag` | mouse in the terminal – with button, x, y, pixel x, pixel y and player |
| `mouse_scroll` | mouse wheel – with direction (-1 up, 1 down), otherwise as above |
| `monitor_touch`, `monitor_drag`, `monitor_up` | touch, drag, release on an advanced [monitor](monitor) – with side, x, y, pixel x, pixel y, player and mouse button (1 left, 2 right, 3 middle; always 1 without a [keyboard](tastatur)) |
| `monitor_move` | the mouse pointer moves across the monitor in a [keyboard's](tastatur) typing mode – with side, x, y, pixel x, pixel y and player |
| `monitor_scroll` | sneak + mouse wheel on the monitor – with side, direction, otherwise as above |
| `monitor_resize` | a monitor changed its size |
| `timer` | a timer from `os.startTimer(seconds)` has run out |
| `alarm` | the Minecraft time from `os.setAlarm(time)` has been reached, e.g. `18.5` for 18:30 |
| `redstone` | a [redstone](redstone) input changed |
| `peripheral`, `peripheral_detach` | a device was attached or removed |
| `disk`, `disk_eject` | medium inserted into or ejected from the [drive](laufwerk) |
| `overheat` | the computer is too hot – see [Heat](hitze) |
| `network_message` | a [message](network) arrived – with sender, message, protocol and whether it was encrypted |
| `enet_message` | a [radio message](enet) arrived – with sender, message and protocol |
| `broadcast_message` | a [broadcast](broadcast) arrived – with frequency, data, signal and sender |
| `web_answer`, `web_message`, `web_open`, `web_closed` | answer or message from the [internet](web) |
| `music_end` | a song has ended – with the file name, see [music](music) |
| `music_signal` | the song changed while receiving – with frequency and title (`nil` = no station), see [music](music) |
| `chat` | a player nearby has written something – with player, text and whether it was secret, see [Chat Device](chatgeraet) |
| `microphone` | someone starts or stops talking into the microphone – with player and `true` or `false`, see [Microphone](mikrofon) |
| `keycard`, `keypad` | someone held up a card or entered a code – see [Keycard and Keypad](tueren) |
| `printed`, `fax` | the printer is done or has received a fax – see [Printer and Fax](drucker) |
| `phone_ring`, `phone_message`, `phone_end` | the phone rings, someone writes, the call ended – see [Phone](telefon) |
| `rail_cart`, `rail_cart_left` | a minecart drives over the track sensor or leaves it – see [Railroad](eisenbahn) |
| `rail_crossing` | the arm of the level crossing is down (`true`) or goes up again (`false`) |
| `ticket_sold`, `ticket_gate` | a ticket was sold, someone was at the ticket gate – see [Tickets](fahrscheine) |
| `rail_stopped` | a minecart waits on the stop rail – see [Railroad](eisenbahn) |
| `train_arrived`, `train_departed`, `train_stuck` | a train arrives, departs or cannot find its destination – see [Electric Trains](zuege) |
| `rail_switch`, `rail_signal` | a switch or signal has changed – see [Railroad](eisenbahn) |
| `player_enter`, `player_leave` | a player comes or leaves – see [Sensor Station](sensorstation) |
| `terminate` | someone pressed Ctrl+T |
