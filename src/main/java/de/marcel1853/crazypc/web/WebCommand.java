package de.marcel1853.crazypc.web;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.marcel1853.crazypc.config.WebConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;

/** {@code /crazypc web}: eigene Internet-Anfragen von Programmen ein- und ausschalten oder nur bestimmten Spielern erlauben. */
public final class WebCommand {
    private WebCommand() {
    }

    public static void register(IEventBus bus) {
        bus.addListener((RegisterCommandsEvent e) -> e.getDispatcher().register(Commands.literal("crazypc")
                .requires(s -> s.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(tree())));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> tree() {
        return Commands.literal("web").executes(c -> status(c.getSource()))
                .then(Commands.literal("on").executes(c -> enable(c.getSource(), true)))
                .then(Commands.literal("off").executes(c -> enable(c.getSource(), false)))
                .then(Commands.literal("everyone").executes(c -> restrict(c.getSource(), false)))
                .then(Commands.literal("listed").executes(c -> restrict(c.getSource(), true)))
                .then(Commands.literal("add").then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(c.getSource().getOnlinePlayerNames(), b))
                        .executes(c -> change(c, true))))
                .then(Commands.literal("remove").then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(WebConfig.players(), b))
                        .executes(c -> change(c, false))));
    }

    private static int enable(CommandSourceStack s, boolean on) {
        WebConfig.setEnabled(on);
        return status(s);
    }

    private static int restrict(CommandSourceStack s, boolean listed) {
        WebConfig.setOnlyListed(listed);
        return status(s);
    }

    private static int change(CommandContext<CommandSourceStack> c, boolean add) throws CommandSyntaxException {
        for (var p : GameProfileArgument.getGameProfiles(c, "player")) WebConfig.setPlayer(p.getName(), add);
        return status(c.getSource());
    }

    /** Nach jeder Änderung: was gilt jetzt? */
    private static int status(CommandSourceStack s) {
        List<String> names = WebConfig.players();
        Component list = names.isEmpty() ? Component.translatable("message.crazypc.web_nobody") : Component.literal(String.join(", ", names));
        if (!WebConfig.enabled()) s.sendSystemMessage(Component.translatable("message.crazypc.web_off"));
        else if (WebConfig.onlyListed()) s.sendSystemMessage(Component.translatable("message.crazypc.web_listed", list));
        else {
            s.sendSystemMessage(Component.translatable("message.crazypc.web_everyone"));
            if (!names.isEmpty()) s.sendSystemMessage(Component.translatable("message.crazypc.web_hint", list));
        }
        return Command.SINGLE_SUCCESS;
    }
}
