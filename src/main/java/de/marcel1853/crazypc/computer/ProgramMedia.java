package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * Speichermedien mit fertigem Programm (z. B. aus dem Datenbunker). Das Item trägt nur den Namen; die Datei
 * data/crazypc/lua/programme/&lt;name&gt;.lua kommt beim ersten Einstecken auf das Medium.
 */
public final class ProgramMedia {
    /** Alle Programme, die es auf Medien gibt: erst die guten (extrem selten), dann die Scherzprogramme. */
    public static final List<String> PROGRAMS = List.of("radiosender",
            "turbo_cpu", "diamant_finder", "virenscanner", "gratis_strom", "bunker_code", "update");
    /** Vorführ-Programme der Ausstellung, die auch allein laufen: zufällige Funde im Datenbunker. */
    public static final List<String> DEMOS = List.of("flatter", "viergewinnt", "wuerfel", "apfel", "klavier");

    /** Beispiele für die Technik-Rüstung; auf der NVMe heißen sie suit.lua, damit sie von selbst starten. */
    public static final List<String> SUIT = List.of("suit_uebersicht", "suit_anzeige", "suit_gesichter", "suit_disko");

    private ProgramMedia() {
    }

    /** Laufwerks-ID eines Mediums; vergibt beim ersten Mal eine neue und spielt das Programm auf. */
    public static int idOf(MinecraftServer server, ItemStack stack) {
        Integer id = stack.get(ModComponents.DRIVE_ID.get());
        if (id != null) return id;
        id = Ids.next(server, "drive");
        stack.set(ModComponents.DRIVE_ID.get(), id);
        String program = stack.get(ModComponents.PROGRAM.get());
        if (program != null && (PROGRAMS.contains(program) || DEMOS.contains(program) || SUIT.contains(program))) copy(program, Ids.driveDir(server, id));
        return id;
    }

    private static void copy(String program, Path dir) {
        try {
            boolean suit = SUIT.contains(program);
            if (!install(suit ? "ruestung" : DEMOS.contains(program) ? "demos" : "programme", program, dir, suit ? "suit" : program)) throw new IOException(tr("Datei fehlt in der Mod"));
        } catch (IOException e) {
            CrazyPC.LOGGER.warn("Programm {} konnte nicht auf das Medium kopiert werden", program, e);
        }
    }

    /** Kopiert lua/&lt;ordner&gt;/&lt;name&gt;.lua aus der Mod auf ein Laufwerk; false, wenn es die Datei nicht gibt. */
    public static boolean install(String folder, String program, Path dir) throws IOException {
        return install(folder, program, dir, program);
    }

    private static boolean install(String folder, String program, Path dir, String as) throws IOException {
        try (InputStream in = ProgramMedia.class.getResourceAsStream("/data/crazypc/lua/" + folder + "/" + program + ".lua")) {
            if (in == null) return false;
            Files.createDirectories(dir);
            Files.copy(in, dir.resolve(as + ".lua"));
            return true;
        }
    }

    public static ItemStack with(ItemStack medium, String program) {
        medium.set(ModComponents.PROGRAM.get(), program);
        return medium;
    }

    public static void tooltip(ItemStack stack, Consumer<Component> tip) {
        String program = stack.get(ModComponents.PROGRAM.get());
        if (program != null) tip.accept(Component.translatable("tooltip.crazypc.program", program).withStyle(ChatFormatting.AQUA));
    }
}
