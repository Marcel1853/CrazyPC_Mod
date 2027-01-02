"""Vergleicht die Umrisse in block/BlockShapes.java mit den Blockmodellen.

Aufruf: python3 tools/assets/check_shapes.py [vorschau.png]
Prüft von vorn, von der Seite und von oben, ob Umriss und Modell dieselbe Silhouette haben (Raster 0,25 Pixel).
Rot = Umriss ohne Modell (Box zu groß), blau = Modell ohne Umriss (Box zu klein). Fehler ab 7 % Abweichung.
"""
import json, math, os, re, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../..")
MODELS = os.path.join(ROOT, "src/main/resources/assets/crazypc/models/block/")
JAVA = os.path.join(ROOT, "src/main/java/de/marcel1853/crazypc/block/BlockShapes.java")
R, N, OFF = 4, 120, 4   # Zellen je Pixel, Zellen, Rand (Pixel -1 … 29)
EXT = ["back", "bar_top", "bar_bottom", "bar_left", "bar_right", "rim_top", "rim_bottom", "rim_left", "rim_right"]
MODEL = {
    "computer": ["computer_v2/off"], "tower": ["computer_v2/tower_off"], "monitor": ["monitor_v2/single"],
    "monitor_stand": ["monitor_v2/stand"], "monitor_wall": ["monitor_v2/ext/" + p for p in EXT], "monitor_wall+monitor_wall_stand": ["monitor_v2/ext/" + p for p in EXT + ["stand"]],
    "keyboard": ["keyboard_v2/off"], "disk_drive": ["disk_drive_v2/base"], "floppy_array": ["floppy_array_v2/base"], "usb_hub": ["usb_hub_v2/base"],
    "speaker": ["boxen/lautsprecher"], "subwoofer": ["boxen/subwoofer"], "shelf_speaker": ["boxen/regalbox"], "studio_monitor": ["boxen/studiomonitor"], "panel_speaker": ["boxen/einbau"], "soundbar": ["boxen/soundbar_ganz"], "guitar_amp": ["boxen/verstaerker"], "horn_speaker": ["boxen/horn"], "tower_speaker": ["boxen/standbox_einzeln"], "line_array": ["boxen/array_ganz"],
    "radio": ["music_radio/off"], "creative_energy": ["creative_energy_v2"],
    "generator": ["generator_v2/off"], "heat_generator": ["ambient_v1/heat_off"], "void_generator": ["ambient_v1/void_off"], "crusher": ["machines_v1/crusher_off"], "press": ["machines_v1/press_off"], "assembler": ["machines_v1/assembler_off"], "extractor": ["machines_v1/extractor_off"], "pump": ["pump_v2/off"], "radiator": ["radiator_v2/off"], "chunk_anchor": ["chunkloader_v2/anchor"],
    "network_switch": ["netdev/network_switch"], "network_router": ["netdev/network_router"], "network_storage": ["netdev/network_storage"],
    "network_bridge": ["netdev/network_bridge"], "adapter": ["adapter"], "card_reader": ["doors_v1/card_reader"], "keypad": ["doors_v1/keypad"], **{n: ["stations_v1/" + n] for n in ("chat_station", "sensor_station", "power_meter", "player_locker")}, "microphone": ["microphone_v1/microphone"], "holo_table": ["hologram_v1/holo_table"], "holo_projector": ["hologram_v1/holo_projector"], "microphone_stand": ["microphone_v1/microphone_stand"], "expansion_unit": ["expansion_v1/expansion_unit"], **{n: ["office_v1/" + n] for n in ("printer", "phone", "accelerator")}, "rail_signal": ["rail_v1/signal"], "rail_crossing": ["crossing_v1/open"], "ticket_machine": ["ticket_v1/machine_low_on"], "ticket_machine_top": ["ticket_v1/machine_high_on"], "ticket_gate": ["ticket_v1/gate_closed"], "solar_panel": ["solar_v1/item"], "security_block": ["security_v1/off"], "server_rack": ["server_rack_v2/frame", "server_rack_v2/side_east", "server_rack_v2/side_west"],
    "server_console": ["console_v2/kvm"], "holo_console+holo_screens": ["console_v2/holo"], "radio_modem": ["radio_v2/modem"], "radio_antenna": ["radio_v2/antenna"],
    "radio_mast": ["radio_v2/mast_base"], "radio_mast_segment": ["radio_v2/mast_segment"], "radio_mast_top": ["radio_v2/mast_top"], "ender_transmitter": ["radio_v2/ender"],
    **{"gps_" + n: ["gps_v1/" + n] for n in ("amplifier", "rail", "console", "head", "segment")},
}


# Umriss absichtlich gröber: Gitter (zum Klettern), Hologramme (zum Anklicken), schräge Antennen (Stufen), Flaches (Rundung der Messung)
LOOSE = {"microphone_stand", "panel_speaker", "soundbar", "radio_modem", "radio_mast_segment", "radio_mast_top", "holo_console+holo_screens"}


def shapes():
    text, out = open(JAVA, encoding="utf-8").read(), {}
    for name, nums in re.findall(r'add\("(\w+)",([^;]*)\);', text):
        v = [float(x) for x in nums.replace("\n", " ").split(",")]
        assert len(v) % 6 == 0, name + ": Anzahl der Zahlen nicht durch 6 teilbar"
        out[name] = [v[i:i + 6] for i in range(0, len(v), 6)]
        for b in out[name]:
            assert all(b[i] < b[i + 3] for i in range(3)), "%s: verdrehter Kasten %s" % (name, b)
    for a, b in re.findall(r'BOXES\.put\("(\w+)", BOXES\.get\("(\w+)"\)\)', text):
        out[a] = out[b]
    return out


def corners(e):
    f, t, r = e["from"], e["to"], e.get("rotation")
    pts = [[(f, t)[i >> k & 1][k] for k in range(3)] for i in range(8)]
    if r:
        k = "xyz".index(r["axis"]); a, b = (k + 1) % 3, (k + 2) % 3
        s, c, o = math.sin(math.radians(r["angle"])), math.cos(math.radians(r["angle"])), r["origin"]
        for p in pts:
            u, v = p[a] - o[a], p[b] - o[b]
            p[a], p[b] = o[a] + u * c - v * s, o[b] + u * s + v * c
    return pts


def hull(p):
    p = sorted(set((round(x, 4), round(y, 4)) for x, y in p))
    def half(q):
        h = []
        for c in q:
            while len(h) > 1 and (h[-1][0] - h[-2][0]) * (c[1] - h[-2][1]) - (h[-1][1] - h[-2][1]) * (c[0] - h[-2][0]) <= 0:
                h.pop()
            h.append(c)
        return h[:-1]
    return half(p) + half(p[::-1])


def silhouette(solids, axis):
    """Bitmaske je Zeile."""
    a, b = [i for i in range(3) if i != axis]
    if axis == 0: a, b = 2, 1
    rows = [0] * N
    for pts in solids:
        h = hull([(p[a], p[b]) for p in pts])
        for j in range(N):
            y = (j + 0.5 - OFF) / R; xs = []
            for (x0, y0), (x1, y1) in zip(h, h[1:] + h[:1]):
                if (y0 <= y) != (y1 <= y): xs.append(x0 + (y - y0) * (x1 - x0) / (y1 - y0))
            if len(xs) == 2:
                lo, hi = math.ceil(min(xs) * R + OFF - 0.5), math.ceil(max(xs) * R + OFF - 0.5)
                lo, hi = max(0, lo), min(N, hi)
                if hi > lo: rows[j] |= (1 << hi) - (1 << lo)
    return rows


def main():
    table, bad, views = shapes(), 0, []
    for key, models in MODEL.items():
        solids = [corners(e) for m in models for e in json.load(open(MODELS + m + ".json"))["elements"]]
        boxes = [corners({"from": b[:3], "to": b[3:]}) for n in key.split("+") for b in table[n]]
        line = []
        for axis, name in ((2, "vorn"), (0, "Seite"), (1, "oben")):
            m, s = silhouette(solids, axis), silhouette(boxes, axis)
            area = sum(bin(x).count("1") for x in m)
            more = sum(bin(y & ~x).count("1") for x, y in zip(m, s)) / area
            less = sum(bin(x & ~y).count("1") for x, y in zip(m, s)) / area
            line.append((name, more, less)); views.append((key, name, m, s))
        ok = all((a <= 0.07 or key in LOOSE) and b <= 0.07 for _, a, b in line)
        bad += not ok
        print(("ok     " if ok else "FEHLER ") + key.ljust(28) + "  ".join("%s +%.1f%% -%.1f%%" % (n, a * 100, b * 100) for n, a, b in line))
    if len(sys.argv) > 1:
        from PIL import Image, ImageDraw
        per, img = 12, None
        img = Image.new("RGB", (per * (N + 12), (len(views) // per + 1) * (N + 22)), "white"); d = ImageDraw.Draw(img)
        for i, (key, name, m, s) in enumerate(views):
            ox, oy = i % per * (N + 12) + 4, i // per * (N + 22) + 14
            d.text((ox, oy - 12), key[:14] if name == "vorn" else name, fill="black")
            for j in range(N):
                for k in range(N):
                    a, b = m[j] >> k & 1, s[j] >> k & 1
                    if a or b: img.putpixel((ox + k, oy + N - 1 - j), (150, 150, 150) if a and b else (230, 40, 40) if b else (40, 60, 230))
        img.save(sys.argv[1])
    sys.exit(1 if bad else 0)


main()
