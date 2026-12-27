# Phone
Call other players, no matter how far away they are. With the mod Simple Voice Chat you talk, without it you write.

@items crazypc:phone

## Setup
Connect the phone to a computer, right next to it or with a [network cable](leitungen). The computer must be running. If both phones share a network, one computer is enough. Otherwise each side needs a computer with [radio](funk), and the radios must reach each other.

## Making calls
- **Call:** right-click, type the number, Enter. Your own number is at the top right.
- **Answer:** when it rings, right-click and **Answer**.
- **Talk:** if it says "Voice connected", you hear each other through Simple Voice Chat. Writing always works. The server owner can [limit](radio) talking, it must be allowed for both.
- **Hang up:** with the button, or by walking more than 8 blocks away.

Two bars show who is talking: you on the left, the other player on the right. If yours stays flat, your microphone does not reach the server.

You can close the window while talking. The list shows the recent calls, a red dot means missed. As the owner you can turn on **Do not disturb** at the bottom.

> Note: Players standing near you also hear what you say through Simple Voice Chat – just like in real life.

## Answering machine
```lua
local tel = peripheral.find("phone")
while true do
  local _, number, name = os.pullEvent("phone_ring")
  sleep(5)
  if tel.answer() then
    tel.say("I'm not here. Leave me a message!")
    local event, text = os.pullEvent()
    if event == "phone_message" then print(name .. ": " .. text) end
    tel.hangUp()
  end
end
```

| Function | Effect |
|---|---|
| `dial(number)` | call; `false` and the reason if it fails |
| `answer()`, `hangUp()` | answer, hang up |
| `say(text[, name])` | write into the call |
| `getState()`, `getCaller()`, `getNumber()` | state, who is on the line, own number |

`phone_message` and `phone_end` only arrive if your program holds the receiver. No program can read calls between players.
