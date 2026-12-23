# Memory (RAM)
Memory determines how much a program may keep in mind at once: tables, texts and coroutines.

@items crazypc:ram_1 crazypc:ram_2 crazypc:ram_3

## The three tiers
| Tier | Text | Coroutines |
|---|---|---|
| 1 | 256 KB | 16 |
| 2 | 1 MB | 48 |
| 3 | 4 MB | 128 |

> Tip: The computer has two RAM slots. Two sticks add up – so two small ones are a cheap intermediate step.

If it gets too much, the program stops with an error message. `hw.getRamUsage()` tells you how full memory is.
