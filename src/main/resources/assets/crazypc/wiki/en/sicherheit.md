# Security Block and Security Card
Only the players you choose take part in your network.

@items crazypc:security_block crazypc:security_card

The security block decides who may use the devices in its network: computers, racks, consoles, monitors and network devices. Connect it to a network conduit and to power. It belongs to the player who places it.

In the window you give each player a level, and one for **Everyone else**:

| Level | May |
|---|---|
| **Blocked** | do nothing |
| **Listen** | receive public broadcasts on a frequency, with their own [radio](radio) or computer |
| **View** | also look at screens and files, but not type or change anything |
| **Use** | use and change everything except the list |

## Add a player with a card
1. Give the other player a new **security card**.
2. They hold it and bind it to themselves with **sneak + right-click**. Then they give it back to you.
3. Put it into the card slot in the window, or click the block with it. They may now **use** everything; change the level in their row.

Clicking the small card in the row gives it back to you and takes the player off the list. If you break the block, all cards drop.

## Good to know
- Players who are online are listed even without a card, so you can block someone directly. The × removes them again.
- A new block shuts everyone else out. Levels apply at once: a blocked player is thrown out of an open computer.
- Strangers cannot break protected devices either.
- [Radio messages](enet) from the network are encrypted automatically. Only your protected networks can read them, and those of players where you both set each other to **Use**.
- Wireless bridges in the network only connect to bridges of players who may use everything.

**Public radio:** Set "Everyone else" to **Listen** and your hosts to **Use**. Everybody receives your show, but only the hosts get to the computer.

**Other players' computers:** A computer or rack belongs to the player who places it and gets that player's level. If the owner is not allowed into the network, the cable does not connect to their computer: their programs see nothing of your network and your computers do not see theirs. They can still use it themselves. With **View** their programs can only read devices, and network storage is write-protected. If a computer without an owner stays outside, open it once yourself.

Without power only the owner gets in. Placing a security block into someone else's protected network changes nothing there. If somebody connects two finished protected networks, both blocks apply until the cable is gone. Operators always get in.

> Note: Only devices connected to the security block by conduits are protected, and only while it is loaded. For long lines, a [chunk anchor](chunk_anker) next to it helps. Anyone can break the conduits themselves – it is best to hide them in the wall. Networks behind a wireless bridge need their own security block.

## Lua
On the computer the device is called `security_block`. Programs can only read who may do what:

`getLevel(name)` (`blocked`, `listen`, `view`, `use`), `isAllowed(name)` (may use), `getPlayers()`, `getOwner()`, `isOpen()`, `isPowered()`
