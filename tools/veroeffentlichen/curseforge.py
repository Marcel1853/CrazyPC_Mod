"""Lädt eine Mod-Datei zu CurseForge hoch.

  curseforge.py 26.3|1.21.1            zeigt nur, was gesendet würde
  curseforge.py 26.3|1.21.1 senden     lädt wirklich hoch

Token und Projekt-ID stehen in docs/curseforge_token.env (nie auf GitHub). Die Mod-Version kommt aus
gradle.properties, der Text aus docs/veroeffentlichung/changelog_<version>.md. Vorher beide Fassungen bauen und testen.
Als „release“: Projekte ohne eine solche Datei zeigt die CurseForge-App nicht an.
"""
import hashlib
import json
import os
import re
import sys
import urllib.error
import urllib.request
import uuid
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
MAIN = os.path.join(HERE, "..", "..", "..", "CrazyPC_Mod-master")
FOLDERS = {"26.3": MAIN, "1.21.1": os.path.join(MAIN, "..", "CrazyPC_Mod-1.21.1")}
# Nummern bei CurseForge: Minecraft, Java, dann NeoForge, Client, Server
VERSIONS = {"26.3": [17045, 14454], "1.21.1": [11779, 11135]}
COMMON = [10150, 9638, 9639]
OPTIONAL = ["jei", "simple-voice-chat", "kubejs"]


def read(*path):
    with open(os.path.join(*path), encoding="utf-8") as f:
        return f.read()


def main():
    if len(sys.argv) < 2 or sys.argv[1] not in FOLDERS:
        sys.exit(__doc__)
    mc = sys.argv[1]
    version = re.search(r"^mod_version=(.+)$", read(FOLDERS[mc], "gradle.properties"), re.M).group(1).strip()
    jar = os.path.join(FOLDERS[mc], "build", "libs", f"crazypc-{mc}-{version}.jar")
    with zipfile.ZipFile(jar) as z:
        toml = z.read("META-INF/neoforge.mods.toml").decode()
        assert f'version="{version}"' in toml.replace(" ", ""), "falsche Version in der Mod-Datei"
    with open(jar, "rb") as f:
        data = f.read()
    meta = {
        "changelog": read(MAIN, "docs", "veroeffentlichung", f"changelog_{version}.md"), "changelogType": "markdown",
        "displayName": f"CrazyPC {version} for Minecraft {mc} (NeoForge)",
        "gameVersions": VERSIONS[mc] + COMMON, "releaseType": "release",
        "relations": {"projects": [{"slug": s, "type": "optionalDependency"} for s in OPTIONAL]},
    }
    print(os.path.basename(jar), len(data), hashlib.sha256(data).hexdigest()[:16],
          {k: v for k, v in meta.items() if k != "changelog"})
    if sys.argv[2:] != ["senden"]:
        return
    env = dict(l.split("=", 1) for l in read(MAIN, "docs", "curseforge_token.env").splitlines() if "=" in l and not l.startswith("#"))
    env = {k.strip(): v.strip().strip("\"'") for k, v in env.items()}
    b = uuid.uuid4().hex
    body = (f'--{b}\r\nContent-Disposition: form-data; name="metadata"\r\nContent-Type: application/json\r\n\r\n'.encode()
            + json.dumps(meta).encode()
            + f'\r\n--{b}\r\nContent-Disposition: form-data; name="file"; filename="{os.path.basename(jar)}"\r\n'
              'Content-Type: application/java-archive\r\n\r\n'.encode() + data + f"\r\n--{b}--\r\n".encode())
    req = urllib.request.Request(
        f"https://minecraft.curseforge.com/api/projects/{env['CURSEFORGE_PROJECT_ID']}/upload-file", data=body,
        headers={"X-Api-Token": env["CURSEFORGE_TOKEN"], "User-Agent": "Mozilla/5.0",
                 "Content-Type": f"multipart/form-data; boundary={b}"})
    try:
        print("Antwort:", urllib.request.urlopen(req, timeout=90).read().decode())
    except urllib.error.HTTPError as e:
        sys.exit(f"FEHLER {e.code}: {e.read().decode()[:600]}")


if __name__ == "__main__":
    main()
