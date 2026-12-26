package de.marcel1853.crazypc.showcase;

import com.mojang.brigadier.Command;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** {@code /crazypc showcase} baut die Ausstellung ({@code force}: auch über volle Kisten), {@code /crazypc showcase remove confirm} räumt sie wieder ab. */
public final class ShowcaseCommand {
    private ShowcaseCommand() {
    }

    public static void register(IEventBus bus) {
        bus.addListener((RegisterCommandsEvent e) -> e.getDispatcher().register(Commands.literal("crazypc")
                .requires(s -> s.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("showcase")
                        .executes(c -> build(c.getSource(), c.getSource().getPlayer() == null ? PlayerRef.NONE : PlayerRef.of(c.getSource().getPlayer()), false))
                        .then(Commands.literal("force").executes(c -> build(c.getSource(), c.getSource().getPlayer() == null ? PlayerRef.NONE : PlayerRef.of(c.getSource().getPlayer()), true)))
                        .then(Commands.literal("build").then(Commands.argument("owner", GameProfileArgument.gameProfile()).executes(c -> {
                            var p = GameProfileArgument.getGameProfiles(c, "owner").iterator().next();
                            return build(c.getSource(), new PlayerRef(p.getId(), p.getName()), false);
                        })))
                        .then(Commands.literal("remove")
                                .executes(c -> say(c.getSource(), "remove_ask"))
                                .then(Commands.literal("confirm").executes(c -> remove(c.getSource())))))));
        bus.addListener((ServerTickEvent.Post e) -> Showcase.tick());
        bus.addListener((ServerStoppingEvent e) -> Showcase.stop());
    }

    private static int say(CommandSourceStack s, String key, Object... args) {
        s.sendSystemMessage(Component.translatable("message.crazypc.showcase_" + key, args));
        return Command.SINGLE_SUCCESS;
    }

    private static int build(CommandSourceStack s, PlayerRef owner, boolean force) {
        if (Showcase.running()) return say(s, "busy");
        BlockPos at = BlockPos.containing(s.getPosition());
        Showcase.start(new Showcase(s.getLevel(), at, owner, false, force, (key, args) -> {
            say(s, key, args);
            if (key.equals("ask")) s.sendSystemMessage(Component.translatable("message.crazypc.showcase_force").withStyle(st -> st.withColor(ChatFormatting.GREEN).withUnderlined(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/crazypc showcase force"))));
        }));
        return say(s, "check");
    }

    private static int remove(CommandSourceStack s) {
        if (Showcase.running()) return say(s, "busy");
        BlockPos at = Showcase.find(s.getLevel(), BlockPos.containing(s.getPosition()));
        if (at == null) return say(s, "none");
        Showcase.start(new Showcase(s.getLevel(), at, PlayerRef.NONE, true, false, (key, args) -> say(s, key, args)));
        return say(s, "removing");
    }
}
