# Blueprint Editor
Programming without typing a single line: in the Blueprint editor you place blocks on a canvas and connect them with lines.

## How it works
1. **Right-click** or **space** on the canvas opens the block list – events, logic, math, redstone, monitor and more.
2. Drag with the mouse from pin to pin to connect blocks. White pins set the order, colored pins carry values.
3. **Save** turns your plan into a file `<name>.lua`. You start it in the terminal simply by its name.

## Tidy lines
- **Double-click a line** to add a bend point. Drag it right away, and add as many as you like.
- Close to the height or column of the neighboring point it snaps, so the line becomes straight.
- **Right-click** the point to remove it.

## Navigating
- The mouse wheel zooms.
- Hold the right or middle mouse button to pan the view.
- The minimap at the bottom shows where you are.

## User interface and music
The category **Oberfläche** (user interface) has button, switch, knob, slider, list, input field, label and progress bar – the same as in [ui](ui).
1. Place the node and give it a **name**, plus column and row on the screen.
2. Its output fires when someone uses it.
3. “Text ändern”, “Wert setzen” and “Baustein lesen” (change text, set value, read) access it by name.

**Windows:** The node “Fenster” (window) makes a movable window. Enter its name at a button or knob under “Im Fenster” (in window) to place it inside. “Zeigen / Verstecken” (show / hide) opens and closes it, “Geschlossen” (closed) continues when it closes.

“Oberfläche: Bildschirm” sends everything to an advanced [monitor](monitor). Example: connect a knob to “Musik: Klang” with “Bass”, and your bass control is done.

> Tip: The "Lua" tab shows the code your plan generates. That way you learn [Lua](lua) along the way.
