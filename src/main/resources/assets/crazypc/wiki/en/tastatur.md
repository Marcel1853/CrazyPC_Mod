# Keyboard
Type without a window blocking your view: with the keyboard you write directly in the world and see the result live on the [monitor](monitor). Great for games with WASD and mouse, too.

@items crazypc:keyboard crazypc:wireless_keyboard

## Placing it
The keyboard finds its computer in three ways:
- It stands right next to it or at most two blocks away.
- It stands next to a connected monitor.
- It is on the same [network cable](leitungen) as the computer. Then it may be as far away as you like. With several computers on the cable it takes the nearest one.

## Wireless keyboard
You hold the wireless keyboard in your hand, for example on the couch.
1. **Bind:** sneak + right-click the computer or its monitor.
2. **Type:** right-click into the air.

It reaches **32 blocks** and needs neither a battery nor a radio module. Walk too far away and typing mode ends. If a [security block](sicherheit) keeps you from using the computer, you can't bind it either.

## Typing mode
1. **Right-click** the keyboard to start typing mode. If the computer is off, it is switched on.
2. Everything you type now goes to the computer. A slim bar at the bottom shows who you are connected to.
3. **Esc** ends typing mode again.

Want to stand somewhere else for a moment? **Alt** (left) frees your character: you can walk and look around. Press **Alt** again to keep typing. The program keeps running meanwhile. Stay within 16 blocks of a placed keyboard.

> Tip: No monitor attached? Clicking "Preview" in the bar shows a small picture of the screen in the top right. The mouse works there as well.

## Mouse
In typing mode the mouse pointer controls every **advanced monitor** this computer uses: click, drag and scroll, up to 48 blocks away. Turn so that you can see the screen first.

## Your own games
Your program gets every key separately, including its release. This is how you remember what is held down:
```lua
local mon = peripheral.find("monitor")
gpu.bind(peripheral.getName(mon))
gpu.clear(colors.black)      -- pixel values exist only after the first drawing
local x, y, held = 20, 20, {}
local clock = os.startTimer(0.05)
while true do
  local e, a, b, c, px, py = os.pullEvent()
  if e == "key" then held[a] = true
  elseif e == "key_up" then held[a] = nil
  elseif e == "monitor_move" then x, y = px, py      -- the figure follows the mouse
  elseif e == "timer" and a == clock then
    if held[keys.a] then x = x - 2 end
    if held[keys.d] then x = x + 2 end
    if held[keys.w] then y = y - 2 end
    if held[keys.s] then y = y + 2 end
    gpu.clear(colors.black)
    gpu.fillRect(x, y, 6, 6, colors.lime)
    clock = os.startTimer(0.05)
  end
end
```
Two players on one computer? Use two keyboards, for example W/S for one and the arrow keys for the other. The mouse events are listed under [Events](ereignisse).

## Useful keys
| Key | Effect |
|---|---|
| Ctrl+T | stop the running program |
| Ctrl+V | paste text from the clipboard |
| Alt (left) | move freely for a moment, again: keep typing |
| Esc | end typing mode |

Prefer the full CrazyOS? **Sneak + right-click** on the keyboard opens the normal window.
