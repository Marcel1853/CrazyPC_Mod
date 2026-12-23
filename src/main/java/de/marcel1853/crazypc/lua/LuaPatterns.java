package de.marcel1853.crazypc.lua;

/** Lua-Mustererkennung (Portierung der Logik aus lstrlib.c). */
final class LuaPatterns {
    private static final int CAP_UNFINISHED = -1, CAP_POSITION = -2;
    private static final int MAXCAPTURES = 32;
    private static final int MAXCCALLS = 200;
    static final String SPECIALS = "^$*+?.([%-";

    final String src, pat;
    final LuaState L;
    int level;
    int matchdepth;
    final int[] capStart = new int[MAXCAPTURES];
    final int[] capLen = new int[MAXCAPTURES];

    LuaPatterns(LuaState L, String src, String pat) {
        this.L = L;
        this.src = src;
        this.pat = pat;
    }

    void reset() {
        level = 0;
        matchdepth = MAXCCALLS;
    }

    /** Liefert das Ende des Treffers oder -1. */
    int match(int s, int p) {
        if (--matchdepth == 0) throw new LuaError("pattern too complex");
        try {
            while (true) {
                L.step();
                if (p == pat.length()) return s;
                char pc = pat.charAt(p);
                switch (pc) {
                    case '(':
                        if (p + 1 < pat.length() && pat.charAt(p + 1) == ')') return startCapture(s, p + 2, CAP_POSITION);
                        return startCapture(s, p + 1, CAP_UNFINISHED);
                    case ')':
                        return endCapture(s, p + 1);
                    case '$':
                        if (p + 1 == pat.length()) return s == src.length() ? s : -1;
                        break;
                    case '%':
                        if (p + 1 < pat.length()) {
                            char n = pat.charAt(p + 1);
                            if (n == 'b') return matchBalance(s, p + 2);
                            if (n == 'f') {
                                p += 2;
                                if (p >= pat.length() || pat.charAt(p) != '[') throw new LuaError("missing '[' after '%f' in pattern");
                                int ep = classEnd(p);
                                char prev = s == 0 ? '\0' : src.charAt(s - 1);
                                char cur = s < src.length() ? src.charAt(s) : '\0';
                                if (!matchClassSet(prev, p, ep - 1) && matchClassSet(cur, p, ep - 1)) {
                                    p = ep;
                                    continue;
                                }
                                return -1;
                            }
                            if (Character.isDigit(n)) {
                                s = matchCapture(s, n);
                                if (s == -1) return -1;
                                p += 2;
                                continue;
                            }
                        }
                        break;
                    default:
                }
                int ep = classEnd(p);
                boolean m = s < src.length() && singleMatch(src.charAt(s), p, ep);
                char epc = ep < pat.length() ? pat.charAt(ep) : '\0';
                switch (epc) {
                    case '?': {
                        if (m) {
                            int res = match(s + 1, ep + 1);
                            if (res != -1) return res;
                        }
                        p = ep + 1;
                        continue;
                    }
                    case '+':
                        return m ? maxExpand(s + 1, p, ep) : -1;
                    case '*':
                        return maxExpand(s, p, ep);
                    case '-':
                        return minExpand(s, p, ep);
                    default:
                        if (!m) return -1;
                        s++;
                        p = ep;
                }
            }
        } finally {
            matchdepth++;
        }
    }

    private int classEnd(int p) {
        char c = pat.charAt(p++);
        if (c == '%') {
            if (p >= pat.length()) throw new LuaError("malformed pattern (ends with '%')");
            return p + 1;
        }
        if (c == '[') {
            if (p < pat.length() && pat.charAt(p) == '^') p++;
            do {
                if (p >= pat.length()) throw new LuaError("malformed pattern (missing ']')");
                c = pat.charAt(p++);
                if (c == '%') p++;
            } while (p >= pat.length() || pat.charAt(p) != ']');
            return p + 1;
        }
        return p;
    }

    static boolean matchClass(char c, char cl) {
        boolean res;
        switch (Character.toLowerCase(cl)) {
            case 'a' -> res = Character.isLetter(c);
            case 'c' -> res = c < 32 || c == 127;
            case 'd' -> res = c >= '0' && c <= '9';
            case 'g' -> res = c > 32 && c < 127;
            case 'l' -> res = c >= 'a' && c <= 'z';
            case 'p' -> res = (c >= 33 && c <= 47) || (c >= 58 && c <= 64) || (c >= 91 && c <= 96) || (c >= 123 && c <= 126);
            case 's' -> res = c == ' ' || (c >= 9 && c <= 13);
            case 'u' -> res = c >= 'A' && c <= 'Z';
            case 'w' -> res = Character.isLetterOrDigit(c);
            case 'x' -> res = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            default -> {
                return cl == c;
            }
        }
        if (Character.isUpperCase(cl)) res = !res;
        return res;
    }

    private boolean matchClassSet(char c, int p, int ec) {
        boolean sig = true;
        p++; // '[' überspringen
        if (pat.charAt(p) == '^') {
            sig = false;
            p++;
        }
        while (p < ec) {
            char pc = pat.charAt(p);
            if (pc == '%') {
                p++;
                if (matchClass(c, pat.charAt(p))) return sig;
                p++;
            } else if (p + 2 < ec && pat.charAt(p + 1) == '-') {
                if (pat.charAt(p) <= c && c <= pat.charAt(p + 2)) return sig;
                p += 3;
            } else {
                if (pc == c) return sig;
                p++;
            }
        }
        return !sig;
    }

    private boolean singleMatch(char c, int p, int ep) {
        char pc = pat.charAt(p);
        switch (pc) {
            case '.':
                return true;
            case '%':
                return matchClass(c, pat.charAt(p + 1));
            case '[':
                return matchClassSet(c, p, ep - 1);
            default:
                return pc == c;
        }
    }

    private int maxExpand(int s, int p, int ep) {
        int i = 0;
        while (s + i < src.length() && singleMatch(src.charAt(s + i), p, ep)) i++;
        while (i >= 0) {
            int res = match(s + i, ep + 1);
            if (res != -1) return res;
            i--;
        }
        return -1;
    }

    private int minExpand(int s, int p, int ep) {
        while (true) {
            int res = match(s, ep + 1);
            if (res != -1) return res;
            if (s < src.length() && singleMatch(src.charAt(s), p, ep)) s++;
            else return -1;
        }
    }

    private int startCapture(int s, int p, int what) {
        if (level >= MAXCAPTURES) throw new LuaError("too many captures");
        capStart[level] = s;
        capLen[level] = what;
        level++;
        int res = match(s, p);
        if (res == -1) level--;
        return res;
    }

    private int endCapture(int s, int p) {
        int l = captureToClose();
        capLen[l] = s - capStart[l];
        int res = match(s, p);
        if (res == -1) capLen[l] = CAP_UNFINISHED;
        return res;
    }

    private int captureToClose() {
        int lvl = level;
        for (lvl--; lvl >= 0; lvl--) if (capLen[lvl] == CAP_UNFINISHED) return lvl;
        throw new LuaError("invalid pattern capture");
    }

    private int matchBalance(int s, int p) {
        if (p + 1 >= pat.length()) throw new LuaError("malformed pattern (missing arguments to '%b')");
        if (s >= src.length() || src.charAt(s) != pat.charAt(p)) return -1;
        char b = pat.charAt(p), e = pat.charAt(p + 1);
        int cont = 1;
        int i = s + 1;
        while (i < src.length()) {
            char c = src.charAt(i);
            if (c == e) {
                if (--cont == 0) return match(i + 1, p + 2);
            } else if (c == b) {
                cont++;
            }
            i++;
        }
        return -1;
    }

    private int matchCapture(int s, char l) {
        int idx = l - '1';
        if (idx < 0 || idx >= level || capLen[idx] == CAP_UNFINISHED) throw new LuaError("invalid capture index %" + l);
        int len = capLen[idx];
        if (src.length() - s >= len && src.regionMatches(capStart[idx], src, s, len)) return s + len;
        return -1;
    }

    /** Liefert Capture i (oder den ganzen Treffer, wenn es keine gibt). */
    Object getCapture(int i, int s, int e) {
        if (i >= level) {
            if (i == 0) return src.substring(s, e);
            throw new LuaError("invalid capture index %" + (i + 1));
        }
        int l = capLen[i];
        if (l == CAP_UNFINISHED) throw new LuaError("unfinished capture");
        if (l == CAP_POSITION) return (double) (capStart[i] + 1);
        return src.substring(capStart[i], capStart[i] + l);
    }

    Object[] captures(int s, int e, boolean wholeIfNone) {
        int n = (level == 0 && wholeIfNone) ? 1 : level;
        Object[] r = new Object[n];
        for (int i = 0; i < n; i++) r[i] = getCapture(i, s, e);
        return r;
    }
}
