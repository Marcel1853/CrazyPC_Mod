"""Kleines NBT-Werkzeug (lesen und schreiben, gzip), für Strukturdateien.

Werte: dict = Compound, list = Liste (Typ aus dem ersten Element), str = String, Int/Byte/Short/Long/Float/Double
als Wrapper (int ohne Wrapper = Int), IntArray für Int-Arrays.
"""
import gzip
import struct


class Byte(int): pass
class Short(int): pass
class Long(int): pass
class Float(float): pass
class Double(float): pass
class IntArray(list): pass


def _tag(v):
    if isinstance(v, Byte): return 1
    if isinstance(v, Short): return 2
    if isinstance(v, Long): return 4
    if isinstance(v, Float): return 5
    if isinstance(v, (Double, float)): return 6
    if isinstance(v, bool): return 1
    if isinstance(v, int): return 3
    if isinstance(v, str): return 8
    if isinstance(v, IntArray): return 11
    if isinstance(v, list): return 9
    if isinstance(v, dict): return 10
    raise TypeError(type(v))


def _write(out, v, t):
    if t == 1: out += struct.pack(">b", int(v))
    elif t == 2: out += struct.pack(">h", v)
    elif t == 3: out += struct.pack(">i", v)
    elif t == 4: out += struct.pack(">q", v)
    elif t == 5: out += struct.pack(">f", v)
    elif t == 6: out += struct.pack(">d", v)
    elif t == 8:
        b = v.encode("utf-8")
        out += struct.pack(">H", len(b)) + b
    elif t == 9:
        et = _tag(v[0]) if v else 0
        out += struct.pack(">bi", et, len(v))
        for e in v:
            _write(out, e, et)
    elif t == 10:
        for k, e in v.items():
            et = _tag(e)
            out += struct.pack(">b", et)
            _write(out, k, 8)
            _write(out, e, et)
        out += b"\0"
    elif t == 11:
        out += struct.pack(">i", len(v))
        for e in v:
            out += struct.pack(">i", e)


def save(path, root):
    out = bytearray(b"\x0a")
    _write(out, "", 8)
    _write(out, root, 10)
    with gzip.open(path, "wb") as f:
        f.write(bytes(out))


def load(path):
    data = gzip.open(path).read()
    pos = [3 + struct.unpack(">H", data[1:3])[0]]

    def rd(fmt):
        v = struct.unpack_from(fmt, data, pos[0])
        pos[0] += struct.calcsize(fmt)
        return v[0]

    def val(t):
        if t == 1: return rd(">b")
        if t == 2: return rd(">h")
        if t == 3: return rd(">i")
        if t == 4: return rd(">q")
        if t == 5: return rd(">f")
        if t == 6: return rd(">d")
        if t == 7: return [rd(">b") for _ in range(rd(">i"))]
        if t == 8:
            n = rd(">H")
            s = data[pos[0]:pos[0] + n].decode("utf-8")
            pos[0] += n
            return s
        if t == 9:
            et, n = rd(">b"), rd(">i")
            return [val(et) for _ in range(n)]
        if t == 10:
            d = {}
            while True:
                et = rd(">b")
                if et == 0:
                    return d
                k = val(8)
                d[k] = val(et)
        if t == 11: return [rd(">i") for _ in range(rd(">i"))]
        if t == 12: return [rd(">q") for _ in range(rd(">i"))]
        raise ValueError(t)

    return val(10)
