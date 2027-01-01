package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.config.ServerOptions;
import de.marcel1853.crazypc.config.SoundSettings;
import de.marcel1853.crazypc.music.BeatMap;
import de.marcel1853.crazypc.music.PcmSources;
import de.marcel1853.crazypc.music.SoundGroup;
import de.marcel1853.crazypc.music.Tone;
import de.marcel1853.crazypc.music.ToneFilter;
import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.network.SettingsPayloads.Set;
import de.marcel1853.crazypc.network.SettingsPayloads.State;
import it.unimi.dsi.fastutil.floats.FloatConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Spieltests zum Fenster „Ton“: Lautheit, eigene Regler, Rechte und die drei Tonlagen der Membranen. */
final class SoundTests {
    private SoundTests() {
    }

    /** Bass auf den Schlag, Zischen genau dazwischen: Tieftöner und Hochtöner bewegen sich abwechselnd. */
    static void lagen(GameTestHelper h) {
        try {
            byte[] map = BeatMap.compute(new PcmSources.Source() {
                private int i;

                public int channels() { return 2; }

                public float rate() { return 44100; }

                public boolean next(FloatConsumer out) {
                    for (int k = 0; k < 4410; k++, i++) {
                        double t = i / 44100.0, b = t % 0.5, c = (t + 0.25) % 0.5;
                        float v = (float) ((b < 0.1 ? 0.6 * Math.sin(2 * Math.PI * 60 * b) : 0) + (c < 0.1 ? 0.2 * Math.sin(2 * Math.PI * 9000 * c) : 0));
                        out.accept(v);
                        out.accept(v);
                    }
                    return i < 44100 * 4;
                }

                public void close() { }
            });
            for (int beat = 2; beat < 7; beat++) {
                float bass = top(map, BeatMap.BASS, beat * 500), bassOff = top(map, BeatMap.BASS, beat * 500 + 250);
                float high = top(map, BeatMap.HIGH, beat * 500 + 250), highOff = top(map, BeatMap.HIGH, beat * 500);
                h.assertTrue(bass > 0.6f && bassOff < 0.3f && high > 0.6f && highOff < 0.3f, "Schlag " + beat + ": " + bass + " " + bassOff + " " + high + " " + highOff);
            }
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        byte[] unknown = {0};
        h.assertTrue(BeatMap.level(unknown, BeatMap.BASS, 1000) > 0.5f && BeatMap.level(unknown, BeatMap.MID, 1000) < 0.2f, "unbekanntes Lied");
        h.succeed();
    }

    private static float top(byte[] map, int band, long ms) {
        return Math.max(BeatMap.level(map, band, ms + 25), BeatMap.level(map, band, ms + 60));
    }

    /** Lautheit hebt leise Musik voll an, laute nur bis zum Begrenzer; eigene Regler kommen dazu. */
    static void lautheit(GameTestHelper h) {
        Tone t = new Tone();
        double quiet = peak(t, 0.1), loud = peak(t, 0.85);
        t.boost = 6;
        h.assertTrue(Math.abs(peak(t, 0.1) / quiet - 2) < 0.1, "leise: " + peak(t, 0.1) / quiet);
        t.boost = 12;
        double most = peak(t, 0.85);
        h.assertTrue(most >= loud * 0.98 && most <= 0.9, "laut: " + loud + " → " + most);
        h.assertTrue(Tone.of(t.pack()).boost == 12 && !Tone.of(t.pack()).small, "gepackt");
        Tone server = new Tone();
        server.volume = 60;
        server.boost = 6;
        Tone half = SoundSettings.mix(server, 50, 70, 50), twice = SoundSettings.mix(server, 200, 50, 50), same = SoundSettings.mix(server, 100, 50, 50);
        h.assertTrue(half.volume == 30 && half.bass == 70 && half.boost == 6, "halb: " + half.volume + " " + half.bass);
        h.assertTrue(twice.volume == 60 && twice.boost == 15 && same.pack() == server.pack(), "doppelt: " + twice.boost);
        h.assertTrue(peak(SoundSettings.mix(server, 0, 50, 50), 0.5) == 0, "stumm");
        h.succeed();
    }

    private static double peak(Tone t, double loud) {
        ToneFilter f = new ToneFilter(t, 48000, true);
        double max = 0;
        for (int i = 0; i < 48000; i++) {
            float v = f.next((float) (loud * Math.sin(2 * Math.PI * 700 * i / 48000)));
            if (i > 24000) max = Math.max(max, Math.abs(v));
        }
        return max;
    }

    /** Ändern darf nur ein Betreiber; Werte bleiben in ihren Grenzen; Nachbarboxen spielen lauter. Alles in einem Tick. */
    static void server(GameTestHelper h) {
        int loud = CrazyConfig.loudness(), hear = CrazyConfig.hearing(), motion = CrazyConfig.motionRange();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        var players = h.getLevel().getServer().getPlayerList();
        SoundGroup g = new SoundGroup(new Tone());
        try {
            players.deop(p.nameAndId());
            h.assertTrue(!Set.apply(p, new Set("loudness", "11")) && CrazyConfig.loudness() == loud, "ohne Rechte geändert");
            h.assertTrue(!State.now(p).mayEdit() && !State.now(p).values().containsKey("voicePlayers"), "ohne Rechte: " + State.now(p));
            // „op“ gibt auf dem Testserver nur Stufe 0, darum die Stufe selbst eintragen
            players.getOps().add(new net.minecraft.server.players.ServerOpListEntry(p.nameAndId(), net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER, false));
            h.assertTrue(State.now(p).mayEdit(), "Betreiber darf nicht");
            h.assertTrue(Set.apply(p, new Set("loudness", "99")) && CrazyConfig.loudness() == CrazyConfig.MAX_LOUDNESS, "Grenze");
            Set.apply(p, new Set("loudness", "3"));
            Set.apply(p, new Set("hearingRange", "150"));
            Set.apply(p, new Set("motionRange", "32"));
            State s = State.now(p);
            h.assertTrue(s.values().get("loudness").equals("3") && s.values().get("hearingRange").equals("150") && s.values().get("motionRange").equals("32") && CrazyConfig.hearing(48) == 72, "Stand: " + s);
            h.assertFalse(Set.apply(p, new Set("voicePlayers", "a b")), "falscher Name");
            h.assertFalse(Set.apply(p, new Set("", "")), "nur nachsehen");

            Path song = Ids.baseDir(h.getLevel().getServer()).resolve("ton_test.wav");
            Files.createDirectories(song.getParent());
            MusicTests.silentWav(song);
            BlockPos b = h.absolutePos(new BlockPos(2, 2, 2));
            g.play(h.getLevel(), List.of(b), MusicFiles.track(song), h.getLevel().getGameTime());
            h.assertTrue(g.outs().getFirst().range() == 72 && g.outs().getFirst().tone().boost == 3, "eine Stelle: " + g.outs());
            Set.apply(p, new Set("hearingRange", "100"));
            Set.apply(p, new Set("loudness", "5"));
            g.update();
            h.assertTrue(g.outs().getFirst().range() == 48 && g.outs().getFirst().tone().boost == 5, "mitten im Lied: " + g.outs());
            g.play(h.getLevel(), List.of(b, b.above(), b.above(2), b.above(3)), MusicFiles.track(song), h.getLevel().getGameTime());
            h.assertTrue(g.outs().getFirst().tone().boost == 9, "vier Boxen: " + g.outs().getFirst().tone().boost);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        } finally {
            g.stop();
            CrazyConfig.setSound(loud, hear, motion);
            players.deop(p.nameAndId());
            players.remove(p);
        }
        h.succeed();
    }

    /** Jede Servereinstellung lässt sich lesen, setzen und zurücksetzen; Unsinn wird abgelehnt. */
    static void einstellungen(GameTestHelper h) {
        java.util.Map<String, String> before = new java.util.HashMap<>();
        for (ServerOptions.Option o : ServerOptions.ALL.values()) before.put(o.key(), ServerOptions.get(o));
        try {
            for (ServerOptions.Option o : ServerOptions.ALL.values()) {
                String now = before.get(o.key()), other = switch (o.kind()) {
                    case SWITCH -> now.equals("true") ? "false" : "true";
                    case NUMBER -> String.valueOf(now.equals("" + o.max()) ? o.min() : o.max());
                    case LIST -> o.key().equals("lockedModules") ? "scanner\nglider" : "Beispiel1\nBeispiel2";
                };
                h.assertTrue(ServerOptions.set(o.key(), other) && ServerOptions.get(o).equals(other), o.key() + ": " + ServerOptions.get(o));
                h.assertFalse(ServerOptions.set(o.key(), "a b/ä"), o.key() + " nimmt Unsinn an");
                h.assertTrue(ServerOptions.get(o).equals(other), o.key() + " nach Unsinn geändert");
            }
            h.assertTrue(CrazyConfig.voicePlayers().size() == 2 && CrazyConfig.internetHosts().contains("beispiel2"), "Listen nicht übernommen");
            h.assertTrue(!CrazyConfig.suitModule("scanner") && CrazyConfig.suitModule("night"), "Rüstungsmodul nicht gesperrt");
            h.assertTrue(ServerOptions.set("allowedHosts", "") && CrazyConfig.internetHosts().isEmpty(), "Liste nicht leer");
            h.assertFalse(ServerOptions.set("gibtEsNicht", "true"), "unbekannter Schlüssel");
        } finally {
            before.forEach(ServerOptions::set);
        }
        for (ServerOptions.Option o : ServerOptions.ALL.values()) h.assertTrue(ServerOptions.get(o).equals(before.get(o.key())), o.key() + " nicht zurückgesetzt");
        h.succeed();
    }
}
