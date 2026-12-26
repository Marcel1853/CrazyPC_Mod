# The Lua Language
The big reference for the language. For a quick start see [Lua in 5 Minutes](lua), for a list of all functions see [Lua Functions](funktionen).

CrazyPC understands **Lua 5.2** plus several things from newer versions. The official [Lua manual](https://www.lua.org/manual/5.2/) covers every detail. A good book to learn from is [Programming in Lua](https://www.lua.org/pil/contents.html).

## Kinds of values
| Kind | Example | Meaning |
|---|---|---|
| `nil` | `nil` | nothing, no value |
| `boolean` | `true`, `false` | yes or no |
| `number` | `42`, `3.14`, `0xFF`, `1e6` | any number, with or without decimals |
| `string` | `"text"`, `'text'` | text |
| `table` | `{1, 2, 3}` | list or collection |
| `function` | `print` | function |
| `thread` | | coroutine |

`type(value)` tells you the kind. In conditions only `nil` and `false` count as false. **Even `0` and `""` are true.**

## Variables
```lua
local points = 10          -- only valid in this block
local x, y = 3, 4          -- several at once
x, y = y, x                -- swap
record = 99                -- without local: visible everywhere
local MAX <const> = 5      -- const says: should not change
print(x, y, record)
```
Use `local` almost always. It is faster, and programs don't get in each other's way.

## Comments and long texts
```lua
-- until the end of the line
--[[ across
     several lines ]]
local letter = [[
First line
Second line]]
print(letter)
print("New\nline, \"quotation marks\"")
```

## Calculating and comparing
| Sign | Meaning | Example |
|---|---|---|
| `+` `-` `*` `/` | basic arithmetic | `7 / 2` is `3.5` |
| `//` | divide and round down | `7 // 2` is `3` |
| `%` | remainder | `7 % 3` is `1` |
| `^` | power | `2 ^ 10` is `1024` |
| `==` `~=` | equal, not equal | `1 ~= 2` is `true` |
| `<` `<=` `>` `>=` | less, greater | `"a" < "b"` is `true` |
| `..` | join texts | `"a" .. 1` is `"a1"` |
| `#` | length | `#"Hello"` is `5` |
| `and` `or` `not` | and, or, not | `not true` is `false` |
| `&` `~` `<<` `>>` | bits: and, exclusive or, shift | `1 << 4` is `16` |

The sign for "bitwise or" is the vertical bar, just like `bit32.bor`. Use parentheses when the order is unclear.

`and` and `or` are a short way to give a fallback value:
```lua
local name = nil
print(name or "Unknown")
local health = 3
print(health > 5 and "fit" or "hurt")
```

## Deciding
```lua
local degrees = 72
if degrees > 90 then
  print("too hot")
elseif degrees > 60 then
  print("warm")
else
  print("cool")
end
```

## Loops
```lua
for i = 1, 3 do print(i) end            -- 1, 2, 3
for i = 10, 0, -5 do print(i) end       -- 10, 5, 0

local n = 3
while n > 0 do n = n - 1 end            -- as long as it is true

repeat n = n + 1 until n == 5           -- until it is true, at least once

for i = 1, 100 do
  if i == 4 then break end              -- leave the loop
end
```

> Warning: An endless loop needs a pause, for example `sleep(0.05)` or `os.pullEvent()`. Otherwise the computer calculates nonstop, uses a lot of power and gets hot.

## Functions
```lua
local function area(width, height)
  height = height or width              -- fallback if nothing is given
  return width * height, width + height -- several results
end
print(area(3, 4))
print((area(5)))                        -- parentheses: only the first one

local function sum(...)                 -- any number of values
  local s = 0
  for _, number in ipairs({...}) do s = s + number end
  return s, select("#", ...)            -- sum and count
end
print(sum(1, 2, 3))
```
Functions are normal values. You can store them and pass them on, and they remember the variables around them:
```lua
local function counter()
  local count = 0
  return function()
    count = count + 1
    return count
  end
end
local click = counter()
click()
print(click())
```

## Tables
Tables are lists and collections in one. **Lists start at 1.**
```lua
local list = {"iron", "gold"}
table.insert(list, "diamond")
print(list[1], #list)

local player = {name = "Alex", health = 20}
player.health = 18                      -- same as player["health"]
player.level = nil                      -- nil deletes an entry

for index, value in ipairs(list) do print(index, value) end
for key, value in pairs(player) do print(key, value) end

table.sort(list)
print(table.concat(list, ", "))
table.sort(list, function(a, b) return #a > #b end)   -- longest first
print(list[1])
```
`ipairs` goes through lists in order and stops at the first gap. `pairs` takes everything, but in **no fixed order**. A table is never copied on its own: after `b = a` both point to the same one.

## Texts
```lua
local s = "CrazyPC"
print(#s, s:upper(), s:sub(1, 5), s:sub(-2))
print(string.format("%d pieces, %.2f FE, %s", 3, 1.5, "ok"))
print(("ab"):rep(3), tostring(5) .. "!", tonumber("12") + 1)
```

## Search patterns
`find`, `match`, `gmatch` and `gsub` search with patterns:

| Pattern | Matches |
|---|---|
| `.` | any character |
| `%d` `%a` `%w` | digit, letter, both |
| `%s` `%p` | space, punctuation |
| `[abc]` `[^abc]` | one of these, none of these |
| `+` `*` `-` | once or more, any number of times, as short as possible |
| `?` | may be missing |
| `^` `$` | start, end |
| `(…)` | return this part |
| `%.` | the character itself, here a dot |

```lua
print(("Tank: 75 %"):match("%d+"))
local key, value = ("color = red"):match("(%w+)%s*=%s*(%w+)")
print(key, value)
for word in ("one two three"):gmatch("%a+") do print(word) end
print((("a-b-c"):gsub("-", "+")))
```

## Catching errors
```lua
local ok, message = pcall(function()
  error("Out of paper")
end)
print(ok, message)

local number = tonumber("abc")
if not number then print("That was not a number") end
```
`pcall` runs something and tells you whether it worked. `assert(value, "message")` stops the program if something is missing. With `error("message", 0)` there is no line number in front.

## Your own libraries
Save functions you need often in their own file, for example `/toolbox.lua`:
```lua
local M = {}
function M.double(x) return x * 2 end
return M
```
Then get them in any program with `local toolbox = require("toolbox")` and call `toolbox.double(4)`.

## Metatables and objects
A metatable decides how a table behaves. This is how objects are made:
```lua
local Account = {}
Account.__index = Account                -- if something is missing, look in Account

function Account.new(name)
  return setmetatable({name = name, balance = 0}, Account)
end
function Account:deposit(amount)         -- with : you get self automatically
  self.balance = self.balance + amount
end
Account.__tostring = function(a) return a.name .. ": " .. a.balance end
Account.__add = function(a, b) return a.balance + b.balance end

local alex, steve = Account.new("Alex"), Account.new("Steve")
alex:deposit(50)
steve:deposit(20)
print(tostring(alex), alex + steve)
```
You can use `__index`, `__newindex`, `__call`, `__tostring`, `__len`, `__concat`, `__eq`, `__lt`, `__le`, `__pairs`, `__metatable`, `__name` and all arithmetic signs, for example `__add`, `__sub`, `__mul`, `__div`, `__idiv`, `__mod`, `__pow` and `__unm`.

## Coroutines
A coroutine is a function that can take a break:
```lua
local co = coroutine.wrap(function()
  for i = 1, 3 do coroutine.yield(i * 10) end
end)
print(co(), co(), co())
```
To do several things at once, `parallel.waitForAny(a, b)` is usually easier. More about that in [Events](ereignisse).

## Differences from regular Lua
| Topic | In CrazyPC |
|---|---|
| Numbers | only one kind; whole numbers are exact up to about 9 quadrillion |
| Text length | `#` counts characters instead of bytes, `#"ä"` is `1`; emojis count as 2, `unicode.len` counts exactly |
| Added from Lua 5.3 and 5.4 | `//`, bit signs, `<const>` (accepted, but not enforced) |
| Not included | `goto`, `io`, `debug`, `utf8`, `os.execute` |
| Files | [fs](fs) instead of `io` |
| Characters | [unicode](malen) instead of `utf8` |
| Size | how large tables and texts may get depends on the [memory](ram) |

> Tip: You can find many Lua examples on the internet. Most of them run here too, as long as they don't need `io`, `debug` or `goto`.
