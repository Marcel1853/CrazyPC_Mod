# web – Internet
Lets your programs ask any site on the internet: weather, news, your own bot or a chat. To download programs, [import](programme) is enough and needs no permission.

```lua
local answer, reason = web.get("https://example.com/weather.json")
if answer then
  print(answer.code, answer.json().temperature)
else
  printError(reason)
end
```

## Who may do that?
In singleplayer you can use it right away. On a server, only the operators can at first, and they then allow more players.

- **What counts is who placed the computer.** It does not matter who is typing. This also applies to robots and automatic locomotives.
- If the owner has no permission, it does not help when an operator uses the computer.

### When others use your computer
Players who may use the internet themselves can do everything. For all others, once a program on your computer has used the internet:

- They may use it and start your programs, which keep running.
- **Programs and autostart on your computer are locked for them**: no changing, deleting or renaming. Other files stay open.
- Their own programs do not start there, not even from a stick.

The computer remembers who last wrote a file. If you trust someone's program, open it and save it yourself.

If no program has used the internet yet, others may start their programs. After that, the internet is blocked on this computer until it reboots.

`web` in the terminal shows whether this computer may do it.

## The functions
| Function | Effect |
|---|---|
| `get(address[, options])` | call a site and wait; returns the answer or `nil` and the reason |
| `send(address, data[, options])` | send data and wait; tables become JSON |
| `save(address, file)` | save the answer as a file |
| `start(address[, options])` | ask without waiting, returns a number |
| `answer(id)` | collect the answer; `false` while it is on its way |
| `connect(address[, headers])` | permanent connection, see below |
| `link(address, values)` | add values: `web.link("https://a.com/search", {q = "stone"})` |
| `encode(text)` | encode text for an address |
| `allowed([address])` | `true`, or `false` and the reason |
| `guest()` | name of the player without permission who is typing, otherwise `nil` |
| `left()` | requests left in this minute |

**The answer** is a table: `ok`, `code` (200 = good), `text`, `headers` (lower-case names), `address` and `json()`. An error from the site such as 404 is an answer too, with `ok` being false.

**Options** are a table: `method` (GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS), `headers`, `data`, `timeout` in seconds (30 at most) and `binary = true` for data that is not text.

## Several sites at once
```lua
local number = web.start("https://example.com")
while true do
  local event, id = os.pullEvent("web_answer")
  if id == number then print(web.answer(id).text) break end
end
```

## Permanent connection
For sites that send messages on their own (WebSocket). The address starts with `wss://`.

```lua
local line = assert(web.connect("wss://example.com/chat"))
line.send("Hello")
print(line.receive(10))   -- wait 10 seconds at most
line.close()
```

`receive()` without a number waits as long as it takes. If nothing arrives or the connection is closed, it returns `nil` and the reason. There are also the [events](ereignisse) `web_message`, `web_open` and `web_closed`.

## Try it: CrazyPC live
A ready-made example connects a computer with a page in your browser. Both sides control each other: switch lamps, send text, draw together, play the piano, fetch the weather and watch measurements.

1. Download the folder `web-live` [from GitHub](https://github.com/Marcel1853/CrazyPC_Mod/tree/master/examples/web-live) and run `python3 server.py --tunnel` in it.
2. Get the program in Minecraft: `import Marcel1853/CrazyPC_Mod/examples/web-live/live.lua`
3. Type the command the server prints, and open `http://localhost:8137` in your browser.

Everything is meant to be read and rebuilt. What you need and what the tunnel does is explained in the guide in that folder.

## Limits and protection
- Encrypted sites only (`https` and `wss`). The local network and the server itself are **always** blocked, even by detours.
- Four requests at a time per computer, 60 per minute per player. Messages have 64 KB at most.
- If a site redirects to another one, your headers and data do not go along.
- When the computer turns off, all connections end.

> Note: Do not write passwords or keys into programs on computers that others can reach. Protect them with the [Security Block](sicherheit).

## For operators
In the [settings](einstellungen) under “Own requests” or with commands:

| Command | Effect |
|---|---|
| `/crazypc web` | shows what currently applies |
| `/crazypc web off`, `on` | turn off, turn on |
| `/crazypc web listed` | only operators and players on the list (initial value) |
| `/crazypc web everyone` | all players |
| `/crazypc web add <player>`, `remove` | put on the list, take off |

You can also set blocked sites, only certain sites, requests per minute, sizes and the number of permanent connections. The server log shows which player calls which site.
