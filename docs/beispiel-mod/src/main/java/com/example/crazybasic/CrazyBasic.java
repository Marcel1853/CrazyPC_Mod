package com.example.crazybasic;

import de.marcel1853.crazypc.api.BlockAccess;
import de.marcel1853.crazypc.api.BlockCommands;
import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.api.LuaMethods;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.common.Mod;

import java.util.Map;

/** Example add-on for CrazyPC. Everything is registered once, on both server and client. */
@Mod("crazybasic")
public final class CrazyBasic {
    public CrazyBasic() {
        // 1. A programming language: every .bas file now runs like a Lua program
        CrazyPcApi.registerLanguage("bas", new BasicLanguage());

        // 2. Commands for a block of another mod (here: Minecraft's beehive), found with peripheral.find("beehive")
        CrazyPcApi.registerBlockCommands("beehive", new Beehive());

        // 3. A library for all computers: basic.version()
        CrazyPcApi.registerLibrary("basic", m -> m.addFast("version", (computer, args) -> "1.0"));

        // 4. A program for all computers, started with "bees"
        CrazyPcApi.registerProgram("bees", """
                local hive = peripheral.find("beehive")
                if not hive then print("No beehive connected") return end
                local s = hive.getStatus()
                print("Honey: " .. s.honey .. "/5, bees at home: " .. s.bees)
                """);
    }

    private static final class Beehive implements BlockCommands {
        @Override
        public boolean matches(BlockState state, BlockEntity entity) {
            return entity instanceof BeehiveBlockEntity;
        }

        /** add() runs on the server thread, so reading the world is fine. */
        @Override
        public void methods(BlockAccess block, LuaMethods m) {
            m.add("getHoney", (computer, args) -> block.state().getValue(BeehiveBlock.HONEY_LEVEL));
            m.add("getStatus", (computer, args) -> Map.of(
                    "honey", block.state().getValue(BeehiveBlock.HONEY_LEVEL),
                    "bees", block.entity() instanceof BeehiveBlockEntity hive ? hive.getOccupantCount() : 0));
        }
    }
}
