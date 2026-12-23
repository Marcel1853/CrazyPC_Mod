# Autostart
Soll ein Programm gleich beim Einschalten loslaufen – etwa eine Uhr auf dem Monitor? Dann nenn es `startup.lua`.

## Wo der Computer sucht
1. `startup.lua` bzw. `startup` auf dem Computer
2. `disk/startup.lua` bzw. `disk/startup` auf einem Medium im [Laufwerk](laufwerk)

Das erste Programm, das er findet, wird gestartet.

## Beispiel
```lua
-- startup.lua
shell.run("monitor", "right", "uhr")
```

> Tipp: Ein USB-Stick mit `startup.lua` ist praktisch, um mehrere Computer gleich einzurichten: einstecken, neu starten, fertig.
