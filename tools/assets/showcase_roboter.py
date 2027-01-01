"""Neben dem Eingang der Ausstellung: links Mikrofone, Boxen und Erweiterungsblock, rechts Roboter und GPS-Bodenstation."""
import gen_bauplaene


def roboter(put, x, y, z, richtung, links="", rechts="", hinten="", programm="", an=False, plan=""):
    teil = lambda n, extra="": '{id:"%s",count:1%s}' % (n if ":" in n else "crazypc:" + n, extra) if n else "{}"
    medium = teil("usb_stick_1", ',components:{"crazypc:drive_id":%%DISK:%s%%}' % programm) if programm else "{}"
    put(x, y, z, "robot", f"[facing={richtung}]", "{Energy:{energy:100000},Gear:[%s,%s,%s],Medium:[%s]%s%s}" % (teil(links), teil(rechts), teil(hinten), medium, ",On:1b" if an else "", plan and ",Plan:[%s]" % plan))


def ton(Y, S, put, text, kabel, stand, geraet, vorfuehrung, fass):
    x, z = stand(8, False, "Mikrofon und Boxen", "magenta")
    karten = ",".join('{Slot:%db,id:"crazypc:%s",count:1}' % k for k in ((0, "ram_2"), (1, "ram_2"), (2, "gpu_2"), (3, "sound_card_2"), (4, "sound_card_2"), (6, "fan")))
    # Alles andere zuerst: Der Computer sucht den Erweiterungsblock beim Einschalten
    kabel(x + 3, x + 21, z - 1)
    put(x + 11, Y, z, "conduit", "", '{Types:16384,Facade:{id:"minecraft:smooth_quartz"}}')
    put(x + 11, Y + 1, z, "microphone", S)
    put(x + 16, Y, z, "microphone_stand", "[facing=south,upper=false]")
    put(x + 16, Y + 1, z, "microphone_stand", "[facing=south,upper=true]")
    text(x + 11.5, Y + 2.1, z + .5, "block.crazypc.microphone", .9)
    text(x + 16.5, Y + 2.5, z + .5, "block.crazypc.microphone_stand", .9)
    for y in range(3):
        put(x + 21, Y + y, z, "tower_speaker", S)
    text(x + 21.5, Y + 3.4, z + .5, "block.crazypc.tower_speaker", .9)
    vorfuehrung(x + 3, z, "mikrofon", "Durchsage", "Stell dich vor ein Mikrofon und sprich (Simple Voice Chat)", "expansion_unit", "Items:[%s]" % karten)
    geraet(x + 27, z, "expansion_unit", "Items:[%s]" % karten)
    fass(x + 30, z, "Karten für den Block", ["crazypc:%s 2" % n for n in ("ram_3", "gpu_3", "sound_card_3", "heatsink", "expansion_unit")])


def robots(Y, S, put, text, stand, fass, pc_nbt):
    x, z = stand(8, True, "Roboter und GPS", "cyan")
    for a in range(x + 2, x + 11):
        for b in (z, z + 5):
            put(a, Y, b, "rubber_fence")
    for b in range(z + 1, z + 5):
        for a in (x + 2, x + 10):
            put(a, Y, b, "rubber_fence")
    put(x + 3, Y - 1, z + 4, "creative_energy")          # hier lädt er in jeder Runde nach
    roboter(put, x + 3, Y, z + 4, "north", hinten="robot_battery", programm="robot", an=True)
    text(x + 6.5, Y + 2.6, z + 2.5, "Rundgang", 1.3, "aqua")
    text(x + 6.5, Y + 2.1, z + 2.5, "Er fährt am Zaun entlang und wartet, wenn jemand im Weg steht", .7)
    roboter(put, x + 13, Y, z, "south", "minecraft:iron_pickaxe", "robot_sensor", "robot_battery")
    text(x + 13.5, Y + 1.55, z + .5, "Roboter mit Spitzhacke", .9)
    roboter(put, x + 17, Y, z, "south", "minecraft:iron_sword", "robot_radio", "robot_chunks")
    text(x + 17.5, Y + 2, z + .5, "Roboter mit Schwert", .9)
    fass(x + 20, z, "Roboter und Module", ["crazypc:robot 2", "crazypc:robot_battery 4", "crazypc:robot_radio 2", "crazypc:robot_chunks 2", "crazypc:robot_sensor 2", "crazypc:usb_stick_1 1", "crazypc:usb_stick_1 1", "crazypc:tablet 1",
                                           "minecraft:iron_pickaxe 1", "minecraft:iron_axe 1", "minecraft:iron_sword 1"])
    # Baut auf „Start“ einen Brunnen; der Platz dafür liegt links von ihm
    i = gen_bauplaene.infos(gen_bauplaene.AUSSTELLUNG)[0]
    angaben = ",".join('%s:%s' % (k, '"%s"' % v if isinstance(v, str) else v) for k, v in i.items())
    plan = '{id:"crazypc:building_plan",count:1,components:{"crazypc:plan":{%s},"crazypc:plan_place":{at:[I;%%P %d %d %d%%],level:"%%LEVEL%%",turn:0}}}' % (angaben, x + 13 - 330, Y, z + 3 - 396)
    put(x + 18, Y - 1, z + 4, "creative_energy")
    fass(x + 19, z + 4, "Material", ["minecraft:cobblestone 16", "minecraft:oak_fence 16", "minecraft:oak_slab 16", "minecraft:oak_planks 2", "minecraft:lantern 2"])
    roboter(put, x + 18, Y, z + 4, "east", hinten="robot_battery", programm="bau", plan=plan)
    text(x + 16.5, Y + 2.9, z + 5.5, "Bauen nach Bauplan", 1.3, "aqua")
    text(x + 16.5, Y + 2.4, z + 5.5, "Rechtsklick auf den Roboter, dann „Start“", .7)
    # GPS-Bodenstation nach dem Bauplan aus gps/GpsPlan.java, das Fundament liegt im Boden
    cx, cz = x + 27, z + 3
    for a in range(-3, 4):
        for b in range(-3, 4):
            if (a, b) != (-3, 3):
                put(cx + a, Y - 1, cz + b, "gps_foundation")
    put(cx - 3, Y - 2, cz + 3, "creative_energy")
    put(cx - 3, Y - 1, cz + 3, "gps_port")
    put(cx, Y, cz, "gps_clock")
    for y in range(1, 10):
        put(cx, Y + y, cz, "gps_amplifier" if y < 3 else "gps_rail")
    for a in (-1, 1):
        for b in (-1, 1):
            for y in range(10):
                put(cx + a, Y + y, cz + b, "gps_mast", "[axis=y]")
        for y in (3, 6, 9):
            put(cx, Y + y, cz + a, "gps_mast", "[axis=x]")
            put(cx + a, Y + y, cz, "gps_mast", "[axis=z]")
    put(cx, Y + 10, cz, "gps_head")
    for b in range(-3, 4):
        h = min(3, 4 - abs(b))
        for a in range(-h, h + 1):
            put(cx + a, Y + 11, cz + b, "gps_segment")
    put(cx, Y, cz + 3, "gps_console", S, "{Warm:6000}")
    put(cx - 4, Y - 1, cz + 3, "creative_energy")
    put(cx - 4, Y, cz + 3, "radio_modem", S, '{Net:""}')          # offenes Netz: jedes Tablet darf empfangen
    put(cx - 3, Y, cz + 3, "computer", S, pc_nbt("gpssender", 1))
    text(cx + .5, Y + 2.6, cz + 3.5, "GPS-Bodenstation", 1.3, "aqua")
    text(cx + .5, Y + 2.1, cz + 3.5, "Der Computer sendet das Signal, ein Tablet zeigt die Position", .7)


def bauen(Y, S, put, fill, text, kabel, stand, geraet, vorfuehrung, fass, pc_nbt):
    ton(Y, S, put, text, kabel, stand, geraet, vorfuehrung, fass)
    robots(Y, S, put, text, stand, fass, pc_nbt)
