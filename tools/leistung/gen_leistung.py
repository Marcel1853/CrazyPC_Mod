"""Leistungstest: baut auf 512 × 512 Blöcken fast alles auf, was die Mod kann, und lässt es laufen.

  gen_leistung.py WELTORDNER      schreibt das Datenpaket „leistung“ und die Laufwerke 50001 und höher

Die Welt muss flach sein (Boden bei y = -61). Im Spiel der Reihe nach, dazwischen mit messen.py messen:
  /function leistung:start   Gelände laden, Chunk-Anker aufstellen
  /function leistung:ausstellung1 … ausstellung6   je eine ganze Ausstellung (abwarten, bis sie steht)
  /function leistung:rechner, leistung:roboter, leistung:zuege, leistung:neues
"""
import glob, json, os, random, subprocess, sys, tempfile
from collections import deque

HIER = os.path.dirname(os.path.abspath(__file__)); MOD = os.path.dirname(os.path.dirname(HIER))
WELT = sys.argv[1]; F, B = -60, -61
ALT = "minecraft_version=1.21.1" in open(MOD + "/gradle.properties", encoding="utf-8").read()   # dieselbe Datei für beide Fassungen
REGELN = ("doMobSpawning", "doDaylightCycle", "doWeatherCycle") if ALT else ("spawn_mobs", "advance_time", "advance_weather")
WER = '{id:[I;1,2,3,4],name:"Leistung"}'
stufen, platten = {}, {}
o = []
random.seed(1)


def c(x): o.append(x)
def sb(x, y, z, b): c(f"setblock {x} {y} {z} {b}")
def fill(x0, y0, z0, x1, y1, z1, b): c(f"fill {x0} {y0} {z0} {x1} {y1} {z1} {b}")
def stufe(name):
    global o
    o = stufen[name] = []
def lua(name): return open(f"{HIER}/lua/{name}.lua", encoding="utf-8").read()
def platte(dateien):
    n = 50001 + len(platten); platten[n] = dateien
    return n
def medium(d): return f'{{id:"crazypc:usb_stick_1",count:1,components:{{"crazypc:drive_id":{d}}}}}'
def pc(x, z, dateien):
    kuehler = '{id:"crazypc:creative_cooler",count:1}'
    sb(x, B, z, "crazypc:creative_energy")
    sb(x, F, z, f'crazypc:computer[facing=south]{{On:1b,NetOwner:{WER},NetOwnerSettled:1b,Energy:{{energy:50000}},Parts:[{{id:"crazypc:cpu_3",count:1}},{{id:"crazypc:ram_3",count:1}},{{id:"crazypc:ram_3",count:1}},'
       f'{{id:"crazypc:nvme",count:1,components:{{"crazypc:drive_id":{platte(dateien)}}}}},{kuehler},{kuehler},{{id:"crazypc:gpu_3",count:1}},{{}}]}}')
def monitor(x, z):
    for y in range(F + 1, F + 3):
        for i in range(3): sb(x + i, y, z, "crazypc:advanced_expandable_monitor[facing=south]")

# Der Blueprint wird mit der echten Übersetzung der Mod zu Lua
with tempfile.TemporaryDirectory() as t:
    gson = glob.glob(os.path.expanduser("~/.gradle/caches/**/gson-2*[0-9].jar"), recursive=True)
    gson.sort(key=lambda p: [int(t) for t in p.rsplit("gson-", 1)[1][:-4].split(".")])
    cp = os.pathsep.join([MOD + "/build/classes/java/main", MOD + "/src/main/resources"] + gson[-1:])
    subprocess.run([os.environ.get("JAVA", "java"), "-cp", cp, HIER + "/Blaupause.java", t], check=True, stdout=subprocess.DEVNULL)
    BP = {n: open(f"{t}/{n}", encoding="utf-8").read() for n in ("plan.bp", "plan.lua")}

VIERTEL = [(x, z) for x in (-256, 0) for z in (-256, 0)]
stufe("start")
for r in REGELN: c(f"gamerule {r} false")
c("weather clear"); c("time set noon")
for x, z in VIERTEL: c(f"forceload add {x} {z} {x + 255} {z + 255}")
c("schedule function leistung:anker 100t")
stufe("anker")                                    # 25 Chunk-Anker halten alles geladen, je 7 × 7 Chunks
for i in range(25):
    x, z = -200 + i % 5 * 100, -198 + i // 5 * 100
    fill(x - 1, F, z - 1, x + 2, F + 2, z + 1, "air")
    sb(x + 1, B, z, "crazypc:creative_energy")
    sb(x + 1, F, z, f"crazypc:chunk_anchor{{Selected:{(1 << 49) - 1}L,Enabled:1b,Energy:{{energy:200000}}}}")
    pc(x, z, {"startup.lua": "while true do sleep(5) end\n"})
c('tellraw @a {"text":"Leistungstest: Gelände geladen, Chunk-Anker stehen","color":"green"}')
stufe("nur_anker")                                # ab hier zählen nur noch die Chunk-Anker
for x, z in VIERTEL: c(f"forceload remove {x} {z} {x + 255} {z + 255}")
for i in range(6):
    stufe(f"ausstellung{i + 1}"); c(f"execute positioned {-210 + i * 84} {F} -112 run crazypc showcase force")

stufe("rechner")                                  # 25 × 8 = 200 Computer
ARTEN = [("rechner", False), ("grafik", True), ("blueprint", True), ("oberflaeche", True), ("lampen", False), ("netz", False), ("blueprint", True), ("grafik", True)]
for r, (art, bild) in enumerate(ARTEN):
    z = -94 + r * 12
    if art == "netz": fill(-250, F, z - 1, 230, F, z - 1, "crazypc:conduit{Types:32768}")
    for s in range(25):
        x = -250 + s * 20
        if art == "blueprint": pc(x, z, dict(BP, **{"startup.lua": 'shell.run("plan")\n'}))
        else: pc(x, z, {"startup.lua": lua(art)})
        if bild: monitor(x, z)
        if art == "lampen":
            for a, b in ((-1, 0), (1, 0), (0, -1)): sb(x + a, F, z + b, "redstone_lamp")

stufe("roboter")                                  # 36 Roboter mit Wegfindung, 12 beim Bauen
def feld():
    """Zufällige Wände, bei denen die Mitte mit dem größten Teil des Feldes verbunden bleibt."""
    while True:
        w = {(a, b) for a in range(-10, 11) for b in range(-10, 11) if random.random() < .27 and abs(a) + abs(b) > 1}
        da, q = {(0, 0)}, deque([(0, 0)])
        while q:
            a, b = q.popleft()
            for p in ((a + 1, b), (a - 1, b), (a, b + 1), (a, b - 1)):
                if max(map(abs, p)) <= 10 and p not in w and p not in da: da.add(p); q.append(p)
        if len(da) > 260: return w
for i in range(48):
    x, z = -235 + i % 12 * 42, 18 + i // 12 * 27
    sucht = i % 4 != 3
    ding = '{}' if sucht else '{id:"minecraft:diamond_pickaxe",count:1,components:{"minecraft:unbreakable":{}}}'
    if sucht:
        fill(x - 11, F, z - 11, x + 11, F, z + 11, "stone_bricks"); fill(x - 10, F, z - 10, x + 10, F, z + 10, "air")
        for a, b in sorted(feld()): sb(x + a, F, z + b, "bookshelf")
    d = platte({"robot.lua": lua("wegsucher" if sucht else "baumeister")})
    sb(x, F, z, f'crazypc:robot[facing=south]{{NetOwner:{WER},NetOwnerSettled:1b,Energy:{{energy:160000}},Gear:[{ding},{{id:"crazypc:robot_battery",count:1}},{{id:"crazypc:robot_sensor",count:1}}],'
       f'Items:[{{Slot:0b,id:"minecraft:cobblestone",count:64}}],Medium:[{medium(d)}],On:1b}}')

stufe("zuege")                                    # 24 Ovale mit je vier Bahnhöfen, eine Automatik-Lok mit sechs Loren
SCH = "crazypc:electric_rail"
def ecke(x, z, form): sb(x, F, z, f"rail[shape={form}]")
for i in range(24):
    x0, z0 = -250 + i % 12 * 42, 130 + i // 12 * 60
    x1, z1, name = x0 + 34, z0 + 50, f"O{i + 1:02d}"
    ecke(x0, z0, "south_east"); ecke(x1, z0, "south_west"); ecke(x1, z1, "north_west"); ecke(x0, z1, "north_east")
    for z in (z0, z1): fill(x0 + 1, F, z, x1 - 1, F, z, SCH + "[shape=east_west]")
    for x in (x0, x1): fill(x, F, z0 + 1, x, F, z1 - 1, SCH + "[shape=north_south]")
    m, n = (x0 + x1) // 2, (z0 + z1) // 2
    for nr, (x, z, form) in enumerate(((x1, n, "north_south"), (m, z1, "east_west"), (x0, n, "north_south"), (m, z0, "east_west"))):
        sb(x, B, z, "crazypc:creative_energy")
        sb(x, F, z, f'crazypc:station_rail[shape={form}]{{Station:"{name}-{nr + 1}",Energy:{{energy:100000}}}}')
    for k in range(6): c(f"summon chest_minecart {x0 + 12.5 - 1.5 * (k + 1)} {F + .0625} {z0}.5")
    d = platte({"train.lua": lua("zug").replace("@OVAL@", name)})
    schild = f"'\"{name}\"'" if ALT else f'"{name}"'
    c(f'summon crazypc:auto_locomotive {x0 + 12.5} {F + .0625} {z0}.5 {{Rotation:[-90f,0f],Energy:200000,Couple:1b,On:1b,Medium:{medium(d)},CustomName:{schild}}}')

stufe("neues")                                    # in jedem Oval ein Computer mit Bahnübergang, Ticketautomat und Ticketschranke
for i in range(24):
    x, z = -250 + i % 12 * 42 + 12, 130 + i // 12 * 60 + 25
    pc(x, z, {"startup.lua": lua("tickets")})
    sb(x + 1, F, z, "crazypc:rail_crossing[facing=north]")
    sb(x - 1, F, z, "crazypc:ticket_machine[facing=south,half=lower]"); sb(x - 1, F + 1, z, "crazypc:ticket_machine[facing=south,half=upper]")
    sb(x, F, z - 1, "crazypc:ticket_gate[facing=south]")

P = f"{WELT}/datapacks/leistung"; os.makedirs(P + "/data/leistung/function", exist_ok=True)
json.dump({"pack": {"description": "CrazyPC Leistungstest", **({"pack_format": 48} if ALT else {"min_format": 88, "max_format": 9999})}}, open(P + "/pack.mcmeta", "w"))
for n, zeilen in stufen.items(): open(f"{P}/data/leistung/function/{n}.mcfunction", "w", encoding="utf-8").write("\n".join(zeilen) + "\n")
for n, dateien in platten.items():
    os.makedirs(f"{WELT}/crazypc/drives/{n}", exist_ok=True)
    for name, inhalt in dateien.items(): open(f"{WELT}/crazypc/drives/{n}/{name}", "w", encoding="utf-8").write(inhalt)
print({n: len(z) for n, z in stufen.items()}, len(platten), "Laufwerke")
