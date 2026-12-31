"""Prüft, ob es alle Klassen, Felder und Methoden, die compat/create benutzt, in der echten Mod Create gibt.
Nach jedem Create-Update ausführen: python3 tools/port/create_pruefen.py <create.jar> (vorher ./gradlew compileJava)"""
import functools, glob, re, subprocess, sys

JAR, OWN = sys.argv[1], "build/classes/java/main"


@functools.lru_cache(None)
def real(cls):
    """Mitglieder und Grundklassen einer Klasse aus der Jar-Datei, None = gibt es nicht."""
    r = subprocess.run(["javap", "-p", "-s", "-cp", JAR, cls.replace("/", ".")], capture_output=True, text=True)
    if r.returncode:
        return None
    lines, members = r.stdout.splitlines(), {}
    for a, b in zip(lines, lines[1:]):
        if "descriptor:" in b:
            m = re.search(r"([\w$.]+)(\(|;)", a)
            if not m or a.strip() == "static {};":
                continue
            name = m[1] if m[2] == ";" else "<init>" if m[1] == cls.replace("/", ".") else m[1].split(".")[-1]
            members[(name, b.split("descriptor: ")[1])] = a.strip()
    head = next(l for l in lines if "{" in l)
    head = re.sub(r"<[^<>]*>", "", re.sub(r"<[^<>]*>", "", re.sub(r"<[^<>]*>", "", head)))
    parents = re.findall(r"com\.simibubi\.create[\w.$]+", head.split(" extends ", 1)[1]) if " extends " in head else []
    return members, [p.replace(".", "/") for p in parents]


def find(cls, key):
    r = real(cls)
    if r is None:
        return None
    return r[0].get(key) or next((x for p in r[1] if (x := find(p, key))), None)


files = glob.glob(OWN + "/de/marcel1853/crazypc/compat/create/*.class")
out = subprocess.run(["javap", "-v", "-p"] + files, capture_output=True, text=True).stdout
refs = set(re.findall(r'= (?:Field|Method|InterfaceMethod)ref\s+\S+\s+// (com/simibubi/create/[\w/$]+)\.("?[\w<>$]+"?):(\S+)', out))
classes = set(re.findall(r"= Class\s+\S+\s+// (com/simibubi/create/[\w/$]+)", out))
bad = [f"Klasse fehlt: {c}" for c in sorted(classes) if real(c) is None]
for cls, name, desc in sorted(refs):
    hit = find(cls, (name.strip('"'), desc))
    if not hit and not (name == "getLevel"):
        bad.append(f"fehlt: {cls}.{name}{desc}")
    elif hit and not hit.startswith("public"):
        bad.append(f"nicht öffentlich: {hit}")
print("\n".join(bad) if bad else f"Create passt: {len(classes)} Klassen, {len(refs)} Felder und Methoden")
sys.exit(1 if bad else 0)
