package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.MonitorSync;
import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.computer.Terminal;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Random;

/** Sparsame Monitor-Übertragung: alle Zuschauer müssen immer dasselbe Bild haben wie der Server. */
final class MonitorSyncTests {
    private MonitorSyncTests() {
    }

    static void sync(GameTestHelper h) {
        Random r = new Random(42);
        Terminal server = new Terminal(20, 8, true), early = new Terminal(1, 1, true), late = null;
        MonitorSync sync = new MonitorSync();
        for (int i = 0; i < 600; i++) {
            if (i == 200) late = copy(server);   // kommt mitten im Betrieb dazu, wie beim Laden des Chunks
            step(server, r);
            if (r.nextInt(3) == 0) continue;     // mehrere Änderungen in einem Paket
            byte[] data = sync.next(server);
            if (data != null) {
                MonitorSync.apply(early, data);
                if (late != null) MonitorSync.apply(late, data);
            }
            h.assertTrue(bytes(server).equals(bytes(early)), "Erster Zuschauer weicht ab, Schritt " + i);
            if (late != null) h.assertTrue(bytes(server).equals(bytes(late)), "Später Zuschauer weicht ab, Schritt " + i);
            h.assertTrue(sync.next(server) == null, "Ohne Änderung darf nichts gesendet werden, Schritt " + i);
        }
        // Eine kleine Änderung ist ein kleines Paket
        PixelBuffer px = server.enablePixels(6, 9);
        sync.next(server);
        px.set(5, 5, px.get(5, 5) == 3 ? 4 : 3);
        int size = sync.next(server).length;
        h.assertTrue(size < 200, "Ein Pixel braucht " + size + " Byte");
        h.succeed();
    }

    private static void step(Terminal t, Random r) {
        PixelBuffer px = t.getPixels();
        switch (r.nextInt(9)) {
            case 0 -> t.write("Hallo " + r.nextInt(1000));
            case 1 -> t.setColor(r.nextInt(4) != 0);
            case 2 -> t.enablePixels(6, 9);
            case 3 -> {
                if (r.nextInt(4) == 0) t.disablePixels();
            }
            case 4 -> {
                if (r.nextInt(4) == 0) t.resize(5 + r.nextInt(30), 3 + r.nextInt(12));
            }
            default -> {
                if (px == null) return;
                if (r.nextInt(6) == 0) px.setPaletteColor(r.nextInt(255), r.nextInt(0xFFFFFF));
                else if (r.nextInt(8) == 0) px.clear(r.nextInt(256));
                else px.fill(r.nextInt(100), r.nextInt(60), 1 + r.nextInt(30), 1 + r.nextInt(10), r.nextInt(256));
                t.markDirty();
            }
        }
    }

    private static Terminal copy(Terminal t) {
        Terminal c = new Terminal(1, 1, true);
        c.read(bytes(t));
        return c;
    }

    private static FriendlyByteBuf bytes(Terminal t) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        t.write(buf);
        return buf;
    }
}
