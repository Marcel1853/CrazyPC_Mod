# Redstone
Lampen schalten, Türen öffnen, Fallen auslösen: Der Computer liest und setzt Redstone-Signale an allen sechs Seiten.

```lua
rs.setOutput("back", true)           -- Signal an
print(rs.getInput("left"))           -- true oder false
rs.setAnalogOutput("top", 7)         -- Stärke 0 bis 15
print(rs.getAnalogInput("front"))
```
`rs` ist nur die Abkürzung für `redstone` – beides funktioniert.

## Auf Signale warten
```lua
while true do
  os.pullEvent("redstone")
  if rs.getInput("left") then
    print("Jemand hat den Knopf gedrückt!")
  end
end
```

> Tipp: Im Terminal zeigt der Befehl `redstone` alle Seiten auf einen Blick.
