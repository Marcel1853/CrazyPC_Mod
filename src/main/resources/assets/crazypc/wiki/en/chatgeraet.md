# Chat Device
Your computer reads what players nearby write and answers in the chat.

@items crazypc:chat_station

## Setup
Place it next to the computer or connect it with a [network cable](leitungen). Right-click opens the window: set the name and the secret prefix there and send a test message. It hears **64 blocks** far. A server owner can change that.

## Commands
| Function | Effect |
|---|---|
| `say(text[, range])` | writes to everyone nearby |
| `sayAll(text)` | writes to everyone on the server, at most every 5 seconds |
| `tell(player, text)` | writes to one player only |
| `toast(player, title, text)` | shows a notice at the top right |
| `setName(name)`, `getName()` | name in front of the messages |
| `setSecretPrefix("!")` | only the computer sees your messages starting with `!` |
| `getRange()` | how far it hears |

`say`, `sayAll`, `tell` and `toast` return `true`, or `false` and the reason. With `tell` and `toast` you reach players nearby, and yourself everywhere.

## Listening to messages
```lua
local chat = peripheral.find("chat_station")
chat.setSecretPrefix("!")
while true do
  local _, player, text, secret = os.pullEvent("chat")
  if secret and text == "open gate" then
    redstone.setOutput("back", true)
    chat.tell(player, "The gate is open")
  end
end
```

> Note: Every message starts with the name of the device. Hover over it to see who owns it and where it stands. It doesn't hear private messages between players. After 5 messages in a row only one per second gets through.
