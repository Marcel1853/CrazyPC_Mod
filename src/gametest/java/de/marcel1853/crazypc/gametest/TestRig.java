package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Baut Test-Computer auf und liest Ergebnisse aus. */
final class TestRig {
    private TestRig() {
    }

    /** Computer mit CPU, RAM und SSD bauen; das Laufwerk bekommt die feste ID {@code driveId}. */
    static ComputerBlockEntity computer(GameTestHelper h, BlockPos pos, int driveId) {
        h.setBlock(pos, ModBlocks.COMPUTER.get());
        ComputerBlockEntity be = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, ComputerBlockEntity.class);
        var parts = be.getParts();
        parts.setItem(ComputerBlockEntity.SLOT_CPU, part(PartKind.CPU_1));
        parts.setItem(ComputerBlockEntity.SLOT_RAM1, part(PartKind.RAM_1));
        ItemStack ssd = part(PartKind.SSD);
        ssd.set(ModComponents.DRIVE_ID.get(), driveId);
        parts.setItem(ComputerBlockEntity.SLOT_STORAGE, ssd);
        return be;
    }

    static ItemStack part(PartKind kind) {
        return new ItemStack(ModItems.PARTS.get(kind).get());
    }

    /** Kreativ-Energieblock unter den Computer setzen. */
    static void power(GameTestHelper h, BlockPos computerPos) {
        h.setBlock(computerPos.below(), ModBlocks.CREATIVE_ENERGY.get());
    }

    /** Radio mit vollem Strompuffer. */
    static void radio(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, ModBlocks.RADIO.get());
        de.marcel1853.crazypc.gametest.PortTests.be(h, pos, de.marcel1853.crazypc.music.MusicRadioBlockEntity.class).energy.set(de.marcel1853.crazypc.music.MusicRadioBlockEntity.CAPACITY);
    }

    /** Funkbrücke mit Strom, sofort betriebsbereit. */
    static void bridge(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, ModBlocks.NETWORK_BRIDGE.get());
        var be = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, de.marcel1853.crazypc.netdev.NetDeviceBlockEntity.class);
        be.energy.set(be.energy.getCapacityAsInt());
        be.device().tick();
    }

    static Path driveDir(GameTestHelper h, int driveId) {
        return Ids.driveDir(h.getLevel().getServer(), driveId);
    }

    static void writeFile(GameTestHelper h, int driveId, String name, String text) {
        try {
            Path dir = driveDir(h, driveId);
            Files.createDirectories(dir);
            Files.writeString(dir.resolve(name), text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Datei nicht schreibbar: " + e);
        }
    }

    static String readFile(GameTestHelper h, int driveId, String name) {
        try {
            Path p = driveDir(h, driveId).resolve(name);
            return Files.exists(p) ? Files.readString(p, StandardCharsets.UTF_8) : null;
        } catch (IOException e) {
            return null;
        }
    }

    /** startup.lua schreiben, die die Prüfungen ausführt und alles in ergebnis.txt festhält. */
    static void script(GameTestHelper h, int driveId, String checks) {
        String lua = """
                local out = {}
                local function check(name, fn)
                  local ok, err = pcall(fn)
                  out[#out + 1] = (ok and "OK " or "FEHLER ") .. name .. (ok and "" or (": " .. tostring(err)))
                end
                """ + checks + """

                out[#out + 1] = "FERTIG"
                local h = fs.open("ergebnis.txt", "w")
                h.write(table.concat(out, "\\n"))
                h.close()
                """;
        writeFile(h, driveId, "startup.lua", lua);
    }

    /** Erfolgreich, sobald ergebnis.txt „FERTIG“ enthält und keine Prüfung fehlschlug. */
    static void succeedWhenScriptPassed(GameTestHelper h, int driveId, ComputerBlockEntity be) {
        boolean[] logged = {false};
        h.succeedWhen(() -> {
            String res = readFile(h, driveId, "ergebnis.txt");
            if (res == null || !res.contains("FERTIG")) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Kein Ergebnis. Bildschirm: " + screen(be.getComputer().terminal));
            }
            if (!logged[0]) {
                logged[0] = true;
                CrazyPC.LOGGER.info("Spieltest Laufwerk {}:\n{}", driveId, res);
            }
            if (res.contains("FEHLER")) {
                throw new net.minecraft.gametest.framework.GameTestAssertException(res.lines().filter(l -> l.startsWith("FEHLER")).reduce((a, b) -> a + " | " + b).orElse(""));
            }
        });
    }

    /** Bildschirminhalt als eine Zeile (für Fehlermeldungen). */
    static String screen(Terminal t) {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < t.getHeight(); y++) {
            String line = t.getLine(y).strip();
            if (!line.isEmpty()) sb.append(sb.isEmpty() ? "" : " / ").append(line);
        }
        return sb.toString();
    }

    static boolean screenContains(Terminal t, String text) {
        return screen(t).contains(text);
    }
}
