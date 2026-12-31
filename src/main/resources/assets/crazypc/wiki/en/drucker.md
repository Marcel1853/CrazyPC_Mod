# Printer and Fax
Prints text and images on paper. Put the printout into an item frame or stick it to a wall.

@items crazypc:printer crazypc:printout crazypc:building_plan

## Printing
Insert **paper** and **dye**. Every color has its own tank, one dye lasts for 8 pages. Ink sacs count as black, white is the paper. Connect the printer to the computer, right next to it or with a [network cable](leitungen). Hoppers and item pipes can fill it too.

| Command | Effect |
|---|---|
| `drucken <file> [copies]` | prints text or an image (`.img`) |
| `faxen <number> <file>` | sends it to another printer |

You draw images in the [Paint](malen) app, which also has a print button.

A page needs every color that appears on it. If one is missing, the printer mixes it: **black, red, yellow and blue** make every other color. Point at a tank in the window to see how much is left.

## Building plans
@items crazypc:plan_stick crazypc:plan_paper crazypc:building_plan

First you need the **App Stick: Building Plans** from the assembler. Right-click the computer with it to install the app. The stick is not used up and works for any number of computers.

The app **Building plans** in CrazyOS prints builds from your own PC. Put the files into the folder `crazypc_bauplaene` in your Minecraft profile, the button **Open folder** takes you there. The app also shows the folders of Litematica, Create and WorldEdit.

| File | Program |
|---|---|
| `.litematic` | Litematica |
| `.schem` | WorldEdit |
| `.nbt` | Create (Schematic and Quill), structure block |

Pick a build on the left. Size and materials are shown on the right. **Print** sends it to the connected printer. This costs one sheet of **building plan paper** and one page of ink from **every** color tank. All 15 colors must be there, building plans don't mix colors. One round of dyes lasts for 8 building plans. Every building plan is for exactly this build.

Building plan paper goes into the paper slot. Normal pages are only printed on white paper. Two printers are the most convenient, pick the one with the blue paper in the app.

A build can be at most 256 blocks long, wide and high. Chest contents and animals are not included.

## Capturing your own building
Hold **Building Plan Paper** in your hand. This works without a computer, and the paper is not used up.

1. **Right-click** the block at one corner. A frame shows the area and follows your view
2. **Right-click** the opposite corner. Sneak + mouse wheel moves it in the direction you look, for example upwards
3. **Right-click** once more, type a name, **Save**

If the frame glows red, the area is too big. The file is then in your folder `crazypc_bauplaene`. You can print it in the app, and WorldEdit can open it too. For blocks with their own window, such as chests, use sneak + right-click.

## Building plan as a hologram
Hold the printed building plan in your hand. The building then appears see-through wherever you look.

| Control | Effect |
|---|---|
| Sneak + mouse wheel | turns the building |
| Right-click | pins it in place |
| then sneak + mouse wheel | moves it in the direction you look |
| then right-click | opens the material window |

Correctly placed blocks disappear from the hologram, wrong ones glow **red**. The window shows how many blocks are done and, for each material, what you need, what you carry and what is missing. **Rotate** turns the building, **Unpin** lets you move it freely again.

The position is stored on the sheet. You can put the plan away or hand it on, and the building stays where it is.

## Hanging it up
Right-click a wall with the printout to stick it there. Another right-click turns it, hitting it takes it down. It also fits into an item frame.

## Fax
Every printer has its own **fax number**, shown at the top of its window. Put a printout into the scanner, type the number and click **Fax**. **Copy** makes copies.

Two printers reach each other if they share a network with a running computer, or if the computers at both ends are connected by [radio](funk). If you don't want faxes, turn them off in the window.

## With a program
```lua
local p = peripheral.find("printer")
p.printText("Stock: 64 iron", "List")
p.print{image = image.load("image.img"), title = "Map", copies = 2}
p.fax(101, "Please refill coal")
```

| Function | Effect |
|---|---|
| `print{text, image, title, copies, size, color}` | prints a page; `size` 1 to 4, `color` e.g. `colors.red` |
| `printText(text[, title, copies])` | text, long texts on several pages |
| `printImage(image[, title, copies])` | image, at most 128 × 128 dots |
| `printScreen([title, copies])` | what your program has drawn with [gpu](grafik) |
| `fax(number[, text, title])` | send a fax, without text the sheet in the scanner |
| `copy([count])` | copy the sheet in the scanner |
| `getInk([color])` | pages per color, e.g. `getInk(colors.red)` |
| `getPaper()`, `getQueue()`, `getState()`, `getNumber()` | supplies (paper also with its kind: `"paper"` or `"plan"`), queue, state, fax number |

When everything is printed, the event `printed` arrives. When a fax arrives, it reports `fax` with number and title.
