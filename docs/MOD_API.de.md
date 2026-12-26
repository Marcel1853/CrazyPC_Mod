# CrazyPC erweitern: Anleitung für Mod-Entwickler

[English](MOD_API.md)

Mit der Schnittstelle von CrazyPC bringt deine Mod eigene Programmiersprachen, Lua-Bibliotheken, Programme und Befehle für Blöcke mit. Benutze nur das Paket `de.marcel1853.crazypc.api`, alles andere kann sich jederzeit ändern. `CrazyPcApi.VERSION` ist zurzeit **2**.

Ein vollständiges Beispiel liegt in [`beispiel-mod`](beispiel-mod): eine kleine BASIC-Sprache für `.bas`-Dateien, Befehle für den Bienenstock, eine Bibliothek und ein Programm. Sie läuft in den automatischen Tests von CrazyPC mit und bleibt so aktuell. Du darfst sie frei kopieren.

## Einrichten
Leg die Mod-Datei von CrazyPC in den Ordner `libs` deines Projekts (passend zu deiner Minecraft-Version):

```gradle
dependencies {
    compileOnly files('libs/crazypc-26.3-0.0.1.jar')
}
```

In `neoforge.mods.toml`:

```toml
[[dependencies.deinemod]]
modId="crazypc"
type="required"
versionRange="[0,)"
ordering="AFTER"
side="BOTH"
```

Alles wird **einmal im Konstruktor deiner Mod** angemeldet, auf Server und Client. Ist CrazyPC für deine Mod nur eine Zugabe, setz `type="optional"` und ruf die Schnittstelle in einer eigenen Klasse auf, die du nur bei `ModList.get().isLoaded("crazypc")` anfasst.

## Eigene Programmiersprache
CrazyOS erkennt die Sprache an der Dateiendung. Angemeldete Dateien starten im Terminal, in der Dateien-App, als `startup.<endung>` und mit `require`. `lua`, `bp`, `img` und `txt` sind vergeben.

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
            program.step();                                  // verbraucht Rechenzeit, macht das Programm abbrechbar
            if (line.startsWith("say ")) program.print(line.substring(4));
            else if (line.startsWith("signal ")) program.call("redstone.setOutput", line.substring(7), true);
            else throw new LuaApiException(program.path() + ": " + line);
        }
        return null;                                         // was require() bekommt
    }
});
```

Das steht in `ProgramContext`:

| Methode | Wirkung |
|---|---|
| `path()`, `source()`, `args()` | Datei, Quelltext, Wörter hinter dem Programmnamen |
| `step()`, `step(n)` | Rechenschritte. Ist die CPU für diesen Tick ausgelastet, wartet der Aufruf |
| `call("fs.exists", "a.txt")` | ruft jede Lua-Funktion auf, die ein Lua-Programm auch hätte |
| `print`, `write`, `readLine`, `sleep`, `pullEvent` | Abkürzungen für die gleichnamigen Lua-Funktionen |
| `runLua(text)` | führt Lua-Code aus |
| `computer()` | Nummer, Welt und Ort des Computers, `queueEvent` |

- **Übersetzer:** Wenn du deine Sprache nach Lua übersetzt, reicht `Object[] r = program.runLua(uebersetzt);`. Behalte die Zeilen bei, dann stimmen die Zeilennummern in Fehlermeldungen.
- **Werte:** `null`, Boolean, Zahl, String, `List`, `Map`, und mit `LuaCallable` auch Funktionen in beide Richtungen. Zahlen aus Lua sind immer `Double`. Tabellen kommen als Kopie, Metatabellen gehen dabei verloren.
- **Fehler:** Wirf `LuaApiException` mit Datei und Zeile, sie erscheint rot im Terminal. Fehler aus aufgerufenen Lua-Funktionen kommen auch als `LuaApiException`. Fang niemals `Error` oder `Throwable`: Damit beendet CrazyPC Programme beim Ausschalten.
- **Threads:** `run` läuft auf dem Thread des Programms. Warten ist erlaubt, die Welt anfassen nicht. Dafür nimmst du `call` oder eine Bibliothek mit `add`.
- **Schleifen:** Ruf in jeder Schleife `step()` auf. Ohne lässt sich ein endloses Programm nicht beenden.

### Farben im Editor
`CodeStyle.of("#")` legt das Kommentarzeichen fest, das auch Strg+/ benutzt. Dazu kommen `keywords`, `constants`, `builtins`, `blockComment("/*", "*/")`, `quotes("\"'")` und `anyCase()`, wenn Groß- und Kleinschreibung egal ist (Wortlisten dann klein schreiben).

## Befehle für fremde Blöcke
Inventare, Tanks und Stromspeicher mit den üblichen NeoForge-Schnittstellen liest CrazyPC schon von selbst. Für alles andere ergänzt du Befehle, auch bei Blöcken aus Minecraft oder einer anderen Mod:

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

In Lua: `peripheral.find("beehive").getHoney()`. Deine Befehle kommen zu den vorhandenen dazu, und mehrere Mods können denselben Block erweitern. `matches` wird oft gefragt und sollte schnell sein.

## Befehle für eigene Blöcke
Für deine eigenen Maschinen meldest du ein `ApiPeripheral` als Capability an:

```java
static void capabilities(RegisterCapabilitiesEvent event) {
    event.registerBlockEntity(CrazyPcApi.PERIPHERAL, MY_MACHINE.get(), (be, side) -> be.peripheral);
}
```

Das Objekt muss je Block dasselbe bleiben (Feld im BlockEntity). Mit `attach` und `detach` erfährst du, welche Computer angeschlossen sind, und kannst ihnen mit `queueEvent` Ereignisse schicken.

## Bibliotheken und Programme
```java
CrazyPcApi.registerLibrary("mymod", m -> m
        .add("weather", (computer, args) -> computer.level().isRaining())
        .addFast("double", (computer, args) -> args.getDouble(0) * 2));
CrazyPcApi.registerProgram("hello", "print('Hello')");
```

- `add` läuft auf dem Server-Thread und darf die Welt lesen und ändern. Jeder Aufruf wartet auf den nächsten Tick.
- `addFast` läuft sofort, aber ohne Zugriff auf die Welt.
- Programme liegen danach in `/rom/programs` und starten mit ihrem Namen.

## Ohne eigene Mod: KubeJS
Für Modpacks geht vieles auch per Skript. Ist KubeJS installiert, gibt es dort das Objekt `CrazyPC`:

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

| Aufruf | Wirkung |
|---|---|
| `library(name, …)` | Lua-Bibliothek für alle Computer |
| `block(block oder #tag, typ, …)` | Befehle für einen Block, dann `peripheral.find(typ)` |
| `program(name, lua)` | Programm für alle Computer |
| `language(endung, name, übersetzer)` | Sprache, die das Skript nach Lua übersetzt |

Die Skriptfunktionen laufen auf dem Server-Thread und dürfen die Welt lesen und ändern. Nach `/reload` gilt die neue Fassung, sobald der Computer neu startet; Entferntes verschwindet erst mit einem Neustart des Spiels. Meldest du eine Sprache in `startup_scripts` an, kennt sie auch der Editor auf einem Server.

Ein vollständiges Skript liegt in [`beispiel-kubejs`](beispiel-kubejs/server_scripts/crazypc.js). Getestet ist es mit KubeJS 2101.7.2 für Minecraft 1.21.1. Für Minecraft 26.3 gab es im Dezember 2026 noch kein KubeJS; der Zugang ist dort schon eingebaut, aber nicht mit KubeJS getestet.

## Welten für den Ender-Sender
Ein Datenpaket gibt einer Welt ihr eigenes Item: `data/<name>/crazypc/enet_fuel/<datei>.json`

```json
{"dimension": "deinemod:mond", "item": "deinemod:mondstein", "count": 1, "messages": 16}
```

Ohne so eine Datei geht jede Welt mit dem Dimensionssplitter.
