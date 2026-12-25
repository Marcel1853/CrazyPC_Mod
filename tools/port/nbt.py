"""Kleiner Leser und Schreiber für NBT-Dateien; convert() macht aus einem Bauwerk von 26.3 eines für 1.21.1."""
import gzip, io, struct

FMT = {1: ">b", 2: ">h", 3: ">i", 4: ">q", 5: ">f", 6: ">d"}
DATA_VERSION = 3955   # Minecraft 1.21.1


class T:
    """Wert mit NBT-Art; Listen merken sich zusätzlich die Art ihrer Einträge."""
    def __init__(self, kind, v, sub=0):
        self.kind, self.v, self.sub = kind, v, sub

    def __repr__(self):
        return repr(self.v)


def _str(f):
    return f.read(struct.unpack(">H", f.read(2))[0]).decode("utf-8")


def _read(f, k):
    if k in FMT:
        return T(k, struct.unpack(FMT[k], f.read(struct.calcsize(FMT[k])))[0])
    if k == 8:
        return T(k, _str(f))
    if k in (7, 11, 12):
        n = struct.unpack(">i", f.read(4))[0]
        w = {7: "b", 11: "i", 12: "q"}[k]
        return T(k, list(struct.unpack(f">{n}{w}", f.read(n * struct.calcsize(">" + w)))))
    if k == 9:
        sub, n = f.read(1)[0], struct.unpack(">i", f.read(4))[0]
        return T(k, [_read(f, sub) for _ in range(n)], sub)
    out = {}
    while (sub := f.read(1)[0]):
        name = _str(f)
        out[name] = _read(f, sub)
    return T(10, out)


def _wstr(o, s):
    b = s.encode("utf-8")
    o.write(struct.pack(">H", len(b)) + b)


def _write(o, t):
    k, v = t.kind, t.v
    if k in FMT:
        o.write(struct.pack(FMT[k], v))
    elif k == 8:
        _wstr(o, v)
    elif k in (7, 11, 12):
        o.write(struct.pack(f">i{len(v)}{ {7: 'b', 11: 'i', 12: 'q'}[k]}", len(v), *v))
    elif k == 9:
        o.write(struct.pack(">bi", v[0].kind if v else 0, len(v)))
        for x in v:
            _write(o, x)
    else:
        for name, x in v.items():
            o.write(bytes([x.kind]))
            _wstr(o, name)
            _write(o, x)
        o.write(b"\0")


def read(path):
    raw = open(path, "rb").read()
    f = io.BytesIO(gzip.decompress(raw) if raw[:2] == b"\x1f\x8b" else raw)
    f.read(1)
    _str(f)
    return _read(f, 10)


def write(path, t):
    o = io.BytesIO()
    o.write(b"\x0a\0\0")
    _write(o, t)
    with open(path, "wb") as f:
        f.write(gzip.compress(o.getvalue(), mtime=0))


def convert(src, dst):
    t = read(src)
    t.v["DataVersion"] = T(3, DATA_VERSION)
    for p in t.v.get("palette", T(9, [])).v:
        if "id" in p.v:
            p.v["Name"] = p.v.pop("id")
        if "properties" in p.v:
            p.v["Properties"] = p.v.pop("properties")
    write(dst, t)
