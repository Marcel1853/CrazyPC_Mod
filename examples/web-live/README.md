# CrazyPC live

*[Deutsch](README.de.md)*

An example for the internet feature `web` of CrazyPC: a computer in Minecraft and a page in your browser control each other.

![Minecraft on the left, the browser on the right](bild.png)

| Page | What it shows | Used in the program |
|---|---|---|
| Start | switch lamps, send text and colour, check the home network protection | `redstone`, `web.allowed` |
| Draw | one picture both sides can draw on at the same time | `link.send`, `blit`, `monitor_touch` |
| Piano | notes in Minecraft and in the browser | `speaker.playNote` |
| Weather | the computer itself asks open-meteo.com | `web.get`, `web.link` |
| Stats | CPU, RAM, temperature and power over time | `hw` |

## What you need

- **On your PC:** Python 3.9 or newer. The tunnel also needs `ssh`, which usually comes with Linux, macOS and Windows 10/11.
- **In Minecraft:** a computer that may use the internet. In single player it works right away, on a server an operator allows you with `/crazypc web add <name>`.
- **Next to the computer, if you like:** a monitor on top (with a graphics card for the colours), a redstone lamp on the left and right, and a speaker. Without a monitor everything runs on the computer's own screen.

## How to run it

1. Download this folder and run in it: `python3 server.py --tunnel`
2. Open `http://localhost:8137` in your browser.
3. Get the program in Minecraft: `import Marcel1853/CrazyPC_Mod/examples/web-live/live.lua`
4. Type the command the server prints: `live <address> <key>`

The computer remembers both in `live.cfg`, afterwards `live` is enough. Restarting the tunnel gives you a new address, so type the new command. `Ctrl+C` stops server and tunnel.

## Why a tunnel?

CrazyPC only reaches encrypted addresses on the internet. Your home network is always blocked, so that no program on a Minecraft server can get to your router. That is why the tunnel gives the small server an internet address for a while.

- `--tunnel` uses the third-party service [localhost.run](https://localhost.run). The data passes through it, so do not send anything secret.
- Only the entrance for Minecraft (port 8138) can be reached from outside, and it asks for the key from `key.txt`. The page for the browser stays on your PC.
- Do not share `key.txt`. If you delete the file, the next start creates a new key. In Minecraft the key is stored in `live.cfg`, so protect the computer if others can get to it.

If you have your own server with `https`, leave out the tunnel and forward the address to port 8138.

## Extending it

All messages are small JSON tables with a `type`. Something new needs three places: `receive` in `live.lua`, `clean` in `server.py` (only lets known messages through) and `on` in `index.html`.

Made with AI (Claude Opus 5.6 by Anthropic via Claude Code). Weather data: [Open-Meteo.com](https://open-meteo.com), CC BY 4.0.
