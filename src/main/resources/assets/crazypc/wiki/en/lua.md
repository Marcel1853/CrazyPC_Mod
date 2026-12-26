# Lua in 5 Minutes
Lua is a small, friendly programming language. The most important building blocks fit on one page.

## Remembering values
```lua
local name = "Alex"
local health = 20
print(name .. " has " .. health .. " hearts")
```
`local` creates a variable, `..` joins texts.

## Deciding and repeating
```lua
for i = 1, 5 do
  if i % 2 == 0 then
    print(i .. " is even")
  else
    print(i .. " is odd")
  end
end
```

## Functions and tables
```lua
local function double(x)
  return x * 2
end

local chests = {"Iron", "Gold", "Diamond"}
for _, content in ipairs(chests) do
  print(content .. ": " .. double(#content))
end
```

## Waiting and input
- `sleep(1)` waits one second.
- `read()` reads a line from the keyboard. With `read(nil, history, suggestions)` you get history and Tab suggestions.
- `os.date("%Y-%m-%d %H:%M")` returns the real date, `os.time()` the time in Minecraft.
- `os.pullEvent()` waits for an [event](ereignisse) – for example a key press.

> Tip: In the terminal, `lua` starts a console where you can try single lines right away.

More about the language: [The Lua Language](sprache) and [Lua Functions](funktionen).

Continue with [term](term), [fs](fs), [Peripherals](peripherie) and [Redstone](redstone).
