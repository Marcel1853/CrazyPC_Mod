package de.marcel1853.crazypc.music;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;

import java.util.List;

import static de.marcel1853.crazypc.lua.Args.*;

/**
 * Lua-Seite des Radios (Typ "radio"): play, stop, next, previous, select, getState, list,
 * setFrequency/getFrequency, setVolume/getVolume, setMode("play"/"receive").
 */
final class RadioPeripheral implements Peripheral {
    private final MusicRadioBlockEntity radio;
    final NetName netName = new NetName();

    RadioPeripheral(MusicRadioBlockEntity radio) {
        this.radio = radio;
    }

    @Override
    public String getPeripheralType() {
        return "radio";
    }

    @Override
    public String networkName() {
        return netName.get(radio, "radio");
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        simple(m, c, "play", radio::play);
        simple(m, c, "stop", radio::stop);
        simple(m, c, "next", () -> radio.skip(1));
        simple(m, c, "previous", () -> radio.skip(-1));
        m.put("select", LuaFunction.of("select", (s, a) -> {
            int n = checkInt(a, 0, "select");
            return c.callMain(() -> {
                List<MusicFiles.Track> list = radio.playlist();
                if (radio.mode != MusicRadioBlockEntity.SOURCE || n < 1 || n > list.size()) return ret(false);
                radio.index = n - 1;
                radio.play();
                return ret(true);
            });
        }));
        m.put("list", LuaFunction.of("list", (s, a) -> c.callMain(() -> {
            LuaTable t = new LuaTable();
            int i = 1;
            for (MusicFiles.Track tr : radio.playlist()) t.set(i++, tr.title());
            return ret(t);
        })));
        m.put("getState", LuaFunction.of("getState", (s, a) -> c.callMain(() -> {
            LuaTable t = new LuaTable();
            t.put("playing", radio.isPlaying());
            t.put("powered", radio.hasPower());
            t.put("title", radio.title());
            t.put("frequency", (double) radio.frequency);
            t.put("volume", (double) radio.volume());
            t.put("mode", radio.mode == MusicRadioBlockEntity.RECEIVE ? "receive" : "play");
            t.put("source", switch (radio.sourceKind()) {
                case 1 -> "disc";
                case 2 -> "usb";
                case 3 -> "pc";
                default -> "folder";
            });
            t.put("track", (double) (radio.index + 1));
            if (radio.current != null) {
                t.put("length", radio.current.durationMs() / 1000.0);
                t.put("position", radio.getLevel() == null ? 0.0 : (radio.getLevel().getGameTime() - radio.trackStart) / 20.0);
            }
            return ret(t);
        })));
        m.put("getFrequency", LuaFunction.of("getFrequency", (s, a) -> c.callMain(() -> ret((double) radio.frequency))));
        m.put("setFrequency", LuaFunction.of("setFrequency", (s, a) -> {
            int f = checkInt(a, 0, "setFrequency");
            return c.callMain(() -> {
                radio.setFrequency(f);
                return ret((double) radio.frequency);
            });
        }));
        m.put("getVolume", LuaFunction.of("getVolume", (s, a) -> c.callMain(() -> ret((double) radio.volume()))));
        m.put("setVolume", LuaFunction.of("setVolume", (s, a) -> {
            int v = checkInt(a, 0, "setVolume");
            return c.callMain(() -> {
                radio.setVolume(v);
                return ret((double) radio.volume());
            });
        }));
        m.put("setMode", LuaFunction.of("setMode", (s, a) -> {
            String mode = checkString(a, 0, "setMode");
            if (!mode.equals("play") && !mode.equals("receive")) throw badArg(0, "setMode", "\"play\" or \"receive\"", mode);
            return c.callMain(() -> {
                radio.setMode(mode.equals("receive") ? MusicRadioBlockEntity.RECEIVE : MusicRadioBlockEntity.SOURCE);
                return ret(true);
            });
        }));
        return m;
    }

    private void simple(LuaTable m, Computer c, String name, Runnable r) {
        m.put(name, LuaFunction.of(name, (s, a) -> c.callMain(() -> {
            r.run();
            return ret(true);
        })));
    }
}
