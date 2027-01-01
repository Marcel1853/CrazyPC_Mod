# Lua Functions
Everything that is available in every program right away. The editor suggests the same list while you type. How the language itself works is explained in [The Lua Language](sprache).

## Basic functions
| Function | What it does |
|---|---|
| `print(…)` | print text, then a new line |
| `write(text)` | print text without a new line |
| `printError(…)` | print text in red |
| `read()` | read a line from the player |
| `sleep(seconds)` | wait a moment |
| `pairs(table)` | loop over all entries of a table |
| `ipairs(list)` | loop over a list in order |
| `type(value)` | kind of a value: "number", "string", "table" … |
| `tostring(value)` | turn into text |
| `tonumber(text)` | turn into a number, otherwise nil |
| `pcall(func, …)` | call a function and catch errors |
| `xpcall(func, onError)` | like pcall, with your own error handler |
| `error(text)` | stop with an error message |
| `assert(condition, text)` | error if the condition is false |
| `select(index, …)` | values from this index on, "#" counts them |
| `next(table, key)` | next entry of a table |
| `require(name)` | load a library, e.g. "ui" |
| `load(code)` | turn Lua text into a function |
| `loadstring(code)` | same as load |
| `loadfile(path)` | load a file as a function |
| `dofile(path)` | run a file |
| `setmetatable(table, meta)` | set the metatable |
| `getmetatable(table)` | get the metatable |
| `rawget(table, key)` | read without the metatable |
| `rawset(table, key, value)` | write without the metatable |
| `rawequal(a, b)` | compare without the metatable |
| `rawlen(table)` | length without the metatable |
| `unpack(list)` | split a list into single values |
| `collectgarbage()` | clean up memory |

## string – texts
Also works directly on the text: `name:upper()` is the same as `string.upper(name)`. Search patterns are explained in [The Lua Language](sprache).

| Function | What it does |
|---|---|
| `string.format(pattern, …)` | build text, e.g. "%d pieces" |
| `string.len(text)` | length |
| `string.sub(text, from, to)` | part of a text |
| `string.upper(text)` | to upper case |
| `string.lower(text)` | to lower case |
| `string.rep(text, count)` | repeat |
| `string.reverse(text)` | reverse |
| `string.find(text, pattern)` | search, returns start and end |
| `string.match(text, pattern)` | get the matching part |
| `string.gmatch(text, pattern)` | loop over all matching parts |
| `string.gsub(text, pattern, replacement)` | replace |
| `string.byte(text, position)` | character code |
| `string.char(code, …)` | character from code |

## table – lists
| Function | What it does |
|---|---|
| `table.insert(list, value)` | add to the end |
| `table.remove(list, position)` | remove, without position the last one |
| `table.concat(list, separator)` | join a list into text |
| `table.sort(list, compare)` | sort |
| `table.pack(…)` | pack values into a list |
| `table.unpack(list)` | split a list into single values |

## math – calculating
| Function | What it does |
|---|---|
| `math.random(from, to)` | random number |
| `math.randomseed(number)` | seed for random numbers |
| `math.floor(x)` | round down |
| `math.ceil(x)` | round up |
| `math.abs(x)` | absolute value |
| `math.max(…)` | largest number |
| `math.min(…)` | smallest number |
| `math.sqrt(x)` | square root |
| `math.pow(x, y)` | x to the power of y |
| `math.exp(x)` | e to the power of x |
| `math.log(x)` | logarithm |
| `math.log10(x)` | logarithm to base 10 |
| `math.fmod(x, y)` | remainder of a division |
| `math.modf(x)` | whole part and fraction |
| `math.sin(x)` | sine (radians) |
| `math.cos(x)` | cosine (radians) |
| `math.tan(x)` | tangent (radians) |
| `math.asin(x)` | arc sine |
| `math.acos(x)` | arc cosine |
| `math.atan(x)` | arc tangent |
| `math.atan2(y, x)` | angle of a point |
| `math.deg(x)` | radians to degrees |
| `math.rad(x)` | degrees to radians |
| `math.pi` | 3.14159… |
| `math.huge` | infinity |
| `math.maxinteger` | largest integer |
| `math.mininteger` | smallest integer |

## coroutine – coroutines
| Function | What it does |
|---|---|
| `coroutine.create(func)` | create a coroutine |
| `coroutine.resume(co, …)` | continue |
| `coroutine.yield(…)` | pause |
| `coroutine.status(co)` | state: "suspended", "running", "dead" |
| `coroutine.running()` | the running coroutine |
| `coroutine.wrap(func)` | coroutine as a function |
| `coroutine.close(co)` | end a waiting coroutine and free its slot |
| `coroutine.isyieldable()` | can it pause here? |

## unicode – characters
Not part of regular Lua but of CrazyOS. Useful for emojis and wide characters, see [Painting, Images and Characters](malen).

| Function | What it does |
|---|---|
| `unicode.width(text)` | width in cells, emojis count twice |
| `unicode.len(text)` | number of characters |
| `unicode.sub(text, from, to)` | part of the text by characters |
| `unicode.char(number, …)` | characters from Unicode numbers |
| `unicode.code(text, position)` | Unicode number of a character |
| `unicode.fit(text, cells)` | shorten until it fits into that many cells |
| `unicode.next(text, position)` | position after the next character |
| `unicode.prev(text, position)` | position before the last character |

## bit32 – bits
| Function | What it does |
|---|---|
| `bit32.band(…)` | and |
| `bit32.bor(…)` | or |
| `bit32.bxor(…)` | exclusive or |
| `bit32.bnot(number)` | flip all bits |
| `bit32.btest(…)` | is a common bit set? |
| `bit32.lshift(number, places)` | shift left |
| `bit32.rshift(number, places)` | shift right |
| `bit32.arshift(number, places)` | shift right, keep the sign |
| `bit32.lrotate(number, places)` | rotate left |
| `bit32.rrotate(number, places)` | rotate right |
| `bit32.extract(number, position, width)` | read some bits |
| `bit32.replace(number, value, position, width)` | replace some bits |

## What CrazyOS adds
The computer itself has its own libraries: [term](term) for the screen, [fs](fs) for files, `os` for [events](ereignisse) and time, [redstone](redstone), [peripheral](peripherie) for devices, [gpu](grafik) for pixel graphics and [ui](ui) for buttons.

The official [Lua manual](https://www.lua.org/manual/5.2/) explains all regular Lua functions in detail.
