# Painting and Images
In the CrazyOS app **Paint** you draw images made of dots, for printing or for your programs.

## Drawing
The tools are on the left: pen, line, rectangle, circle, fill and picker (takes a color from the image). Right-click erases, **Ctrl+Z** undoes the last stroke. The print button sends the image to your [printer](drucker).

Images are stored as `.img` on the hard drive. Double-click one in the **Files** app to open it again.

## In your own program
```lua
local picture = image.load("image.img")
local width, height = image.size(picture)
gpu.drawImage(1, 1, picture, 2)
```

| Function | Effect |
|---|---|
| `image.load(file)` | load an image; `nil` and the reason if it is missing |
| `image.save(file, image)` | save an image |
| `image.size(image)` | width and height |

An image is a table of rows like `"00ffe"`. Each digit (0–f) is one of the 16 basic colors, anything else is transparent.

## All characters
Cyrillic, Greek, Chinese and emojis work in the terminal, on monitors and when printing. Wide characters take **two cells**. In Lua `#text` counts them wrong, use `unicode` instead:

| Function | Effect |
|---|---|
| `unicode.width(text)` | width in cells |
| `unicode.len(text)` | number of characters |
| `unicode.sub(text, from, to)` | part of the text by characters |
| `unicode.fit(text, cells)` | shortens it until it fits |
| `unicode.char(number)`, `unicode.code(text)` | character from a number and back |
