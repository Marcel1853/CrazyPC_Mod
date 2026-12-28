package de.marcel1853.crazypc.port;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** setblock und fill mit „strict“ am Ende: Der Block bleibt genau so, wie er dasteht. Das kann erst ein neueres Minecraft. */
public final class StrictCommands {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private StrictCommands() {
    }

    /** Führt die Zeile aus; ok sagt, ob es ging. */
    public static void run(CommandSourceStack source, String line, Runnable failed) {
        if (!line.endsWith(" strict")) {
            Commands all = source.getServer().getCommands();
            CommandSourceStack answer = source.withCallback((ok, n) -> {
                if (!ok) failed.run();
            });
            var parsed = all.getDispatcher().parse(line, answer);
            // Schreibfehler melden sich sonst nicht zurück
            if (Commands.getParseException(parsed) != null) failed.run();
            else all.performCommand(parsed, line);
            return;
        }
        String[] w = line.split(" ");
        ServerLevel level = source.getLevel();
        BlockPos from = pos(source, w, 1), to = w[0].equals("fill") ? pos(source, w, 4) : from;
        try {
            var block = BlockStateParser.parseForBlock(level.holderLookup(Registries.BLOCK), w[w.length - 2], true);
            for (BlockPos p : BlockPos.betweenClosed(from, to)) {
                set(level, p.immutable(), block.blockState());
                if (block.nbt() != null && level.getBlockEntity(p) instanceof BlockEntity be) be.loadWithComponents(block.nbt(), level.registryAccess());
            }
        } catch (CommandSyntaxException e) {
            failed.run();
        }
    }

    /** Setzt den Block, ohne dass er sich beim Hinstellen selbst verändert (Schienen, Portale). */
    private static void set(ServerLevel level, BlockPos p, BlockState state) {
        BlockState old = level.getBlockState(p);
        level.captureBlockSnapshots = true;
        try {
            level.setBlock(p, state, FLAGS);
        } finally {
            level.captureBlockSnapshots = false;
            level.capturedBlockSnapshots.clear();
        }
        level.markAndNotifyBlock(p, level.getChunkAt(p), old, state, FLAGS, 0);
    }

    private static BlockPos pos(CommandSourceStack s, String[] w, int i) {
        return BlockPos.containing(at(s.getPosition().x, w[i]), at(s.getPosition().y, w[i + 1]), at(s.getPosition().z, w[i + 2]));
    }

    private static double at(double base, String s) {
        return s.startsWith("~") ? base + (s.length() > 1 ? Double.parseDouble(s.substring(1)) : 0) : Double.parseDouble(s);
    }
}
