# Extending CrazyPC: guide for mod developers

[Deutsch](MOD_API.de.md)

With the CrazyPC API your mod can bring its own programming languages, Lua libraries, programs and commands for blocks. Only use the package `de.marcel1853.crazypc.api`, everything else may change at any time. `CrazyPcApi.VERSION` is currently **2**.

A complete example is in [`beispiel-mod`](beispiel-mod): a small BASIC for `.bas` files, commands for the beehive, a library and a program. It runs in the automated tests of CrazyPC, so it stays up to date. Feel free to copy it.

## Setup
Put the CrazyPC mod file into the `libs` folder of your project (matching your Minecraft version):

```gradle
dependencies {
    compileOnly files('libs/crazypc-26.3-0.0.1.jar')
}
```

In `neoforge.mods.toml`:

```toml
[[dependencies.yourmod]]
modId="crazypc"
type="required"
versionRange="[0,)"
ordering="AFTER"
side="BOTH"
```

Register everything **once in the constructor of your mod**, on both server and client. If CrazyPC is only an extra for your mod, use `type="optional"` and call the API in a separate class that you only touch if `ModList.get().isLoaded("crazypc")`.

## Your own programming language
CrazyOS recognizes the language by its file extension. Registered files start in the terminal, in the Files app, as `startup.<extension>` and with `require`. `lua`, `bp`, `img` and `txt` are taken.

```java
CrazyPcApi.registerLanguage("abc", new ProgramLanguage() {
    @Override
    public String name() { return "ABC"; }

    @Override
    public CodeStyle style() {
        return CodeStyle.of("#").keywords("if", "else", "while").constants("true", "false").builtins("print");
    }

    @Override
    public Object run(ProgramContext program) {
        for (String line : program.source().split("\n")) {
            program.step();                                  // uses CPU time, lets the player stop the program
            if (line.startsWith("say ")) program.print(line.substring(4));
            else if (line.startsWith("signal ")) program.call("redstone.setOutput", line.substring(7), true);
            else throw new LuaApiException(program.path() + ": " + line);
        }
        return null;                                         // what require() gets
    }
});
```

What `ProgramContext` offers:

| Method | Effect |
|---|---|
| `path()`, `source()`, `args()` | file, source code, words after the program name |
| `step()`, `step(n)` | computing steps. If the CPU is used up for this tick, the call waits |
| `call("fs.exists", "a.txt")` | calls any Lua function a Lua program would have |
| `print`, `write`, `readLine`, `sleep`, `pullEvent` | shortcuts for the Lua functions of the same name |
| `runLua(text)` | runs Lua code |
| `computer()` | id, level and position of the computer, `queueEvent` |

- **Translators:** If you translate your language to Lua, `Object[] r = program.runLua(translated);` is all you need. Keep the lines, then the line numbers in error messages are right.
- **Values:** `null`, Boolean, number, String, `List`, `Map`, and with `LuaCallable` also functions in both directions. Numbers from Lua are always `Double`. Tables arrive as a copy, metatables are lost.
- **Errors:** Throw `LuaApiException` with file and line, it shows up in red in the terminal. Errors in Lua functions you call also arrive as `LuaApiException`. Never catch `Error` or `Throwable`: CrazyPC uses them to end programs when the computer is turned off.
- **Threads:** `run` runs on the thread of the program. Waiting is fine, touching the world is not. Use `call` or a library with `add` for that.
- **Loops:** Call `step()` in every loop. Without it an endless program cannot be stopped.

### Colors in the editor
`CodeStyle.of("#")` sets the comment mark, which Ctrl+/ uses too. Add `keywords`, `constants`, `builtins`, `blockComment("/*", "*/")`, `quotes("\"'")` and `anyCase()` if upper and lower case don't matter (write the word lists in lower case then).

## Commands for blocks of others
CrazyPC already reads inventories, tanks and energy storage with the usual NeoForge capabilities. For everything else you add commands, even to blocks from Minecraft or another mod:

```java
CrazyPcApi.registerBlockCommands("beehive", new BlockCommands() {
    @Override
    public boolean matches(BlockState state, @Nullable BlockEntity entity) {
        return entity instanceof BeehiveBlockEntity;
    }

    @Override
    public void methods(BlockAccess block, LuaMethods m) {
        m.add("getHoney", (computer, args) -> block.state().getValue(BeehiveBlock.HONEY_LEVEL));
    }
});
```

In Lua: `peripheral.find("beehive").getHoney()`. Your commands are added to the existing ones, and several mods can extend the same block. `matches` is asked often and should be fast.

## Commands for your own blocks
For your own machines register an `ApiPeripheral` as a capability:

```java
static void capabilities(RegisterCapabilitiesEvent event) {
    event.registerBlockEntity(CrazyPcApi.PERIPHERAL, MY_MACHINE.get(), (be, side) -> be.peripheral);
}
```

The object must stay the same for each block (a field in the block entity). `attach` and `detach` tell you which computers are connected, and you can send them events with `queueEvent`.

## Libraries and programs
```java
CrazyPcApi.registerLibrary("mymod", m -> m
        .add("weather", (computer, args) -> computer.level().isRaining())
        .addFast("double", (computer, args) -> args.getDouble(0) * 2));
CrazyPcApi.registerProgram("hello", "print('Hello')");
```

- `add` runs on the server thread and may read and change the world. Every call waits for the next tick.
- `addFast` runs right away, but without access to the world.
- Programs end up in `/rom/programs` and start by their name.

## Without your own mod: KubeJS
Modpacks can do a lot with scripts. If KubeJS is installed, scripts get the object `CrazyPC`:

```js
// kubejs/server_scripts/crazypc.js
CrazyPC.library('pack', lib => {
  lib.add('greet', (computer, args) => 'Hello ' + args.getString(0, 'you'))
})
CrazyPC.block('minecraft:composter', 'composter', list => {
  list.add('getPosition', (block, args) => ({ x: block.pos().x, y: block.pos().y, z: block.pos().z }))
})
CrazyPC.program('welcome', 'print(pack.greet(...))')
CrazyPC.language('say', 'Say', (source, path) => source.split('\n').map(l => 'print(' + JSON.stringify(l) + ')').join('\n'))
```

| Call | Effect |
|---|---|
| `library(name, …)` | Lua library for all computers |
| `block(block or #tag, type, …)` | commands for a block, then `peripheral.find(type)` |
| `program(name, lua)` | program for all computers |
| `language(extension, name, translator)` | language that the script translates to Lua |

Script functions run on the server thread and may read and change the world. After `/reload` the new version applies as soon as the computer restarts; removed entries only disappear when the game restarts. If you register a language in `startup_scripts`, the editor on a multiplayer client knows it too.

A complete script is in [`beispiel-kubejs`](beispiel-kubejs/server_scripts/crazypc.js). It is tested with KubeJS 2101.7.2 for Minecraft 1.21.1. In December 2026 there was no KubeJS for Minecraft 26.3 yet; the access is already built in there, but not tested with KubeJS.

## Worlds for the ender transmitter
A data pack gives a world its own item: `data/<name>/crazypc/enet_fuel/<file>.json`

```json
{"dimension": "yourmod:moon", "item": "yourmod:moon_stone", "count": 1, "messages": 16}
```

Without such a file every world works with the dimension shard.
