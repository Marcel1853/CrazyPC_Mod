# Server Rack
A server rack is a cabinet with four bays. Every bay is its own computer – just without a screen and with room for **four RAM sticks**. Ideal for programs that run around the clock.

The bays are open at the front: you see what's inside – CPU with fan, heatsink or water block, the RAM sticks and the graphics card. CPU, RAM and graphics card glow in their tier color: **blue** for tier 1, **violet** for tier 2 and **orange** for tier 3.

@items crazypc:server_rack crazypc:server_blade

## Setting up
1. Place the rack and supply it with power. All bays share one big buffer.
2. Click the rack with a **server blade**. It lands in the bay you are aiming at.
3. Aim at the blade with **sneak + right-click** and install CPU, RAM, storage and cooling.
4. A **right-click** on the blade opens CrazyOS – just like on the normal computer.

| Bay | Position |
|---|---|
| 1 | top |
| 2 and 3 | middle |
| 4 | bottom |

> Tip: In the parts window you take the blade out with **Eject**. Parts, computer ID and name stay stored in the blade.

## What servers do differently
- No screen and no redstone – servers talk over the [network](netzwerk).
- Blades in the same rack are always connected to each other, even without conduits.
- A network conduit on the rack connects all four blades to the network.
- Water conduits on the rack cool all blades with a [water block](wasserkuehlung).

## Server wall
If you place racks next to, on top of or behind each other and let them face **the same direction**, they merge into a server wall – up to **10 × 10 × 10** racks. The wall counts as **one server**:

- **Power** is spread evenly across the whole wall – one connection is enough.
- All blades in the wall are connected to each other, even without conduits.
- A **network conduit** on any rack connects the whole wall to the network.
- A **water conduit** on any rack cools all blades of the wall; the loop counts the wall only once.

> Warning: Four full blades need a lot of power and get warm. Plan cooling right away.
