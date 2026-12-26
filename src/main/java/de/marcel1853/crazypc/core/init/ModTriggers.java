package de.marcel1853.crazypc.core.init;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.CrazyPC;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/** Auslöser {@code crazypc:action} für Erfolge, die man nicht am Inventar erkennt (Erfolge: tools/assets/gen_advancements.py). */
public final class ModTriggers {
    private ModTriggers() {
    }

    public static final String BOOT = "boot", PROGRAM = "program", BLUEPRINT = "blueprint", CALL = "call", CRASH = "crash";

    private static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE, CrazyPC.MODID);
    private static final DeferredHolder<CriterionTrigger<?>, ActionTrigger> ACTION = TRIGGERS.register("action", ActionTrigger::new);

    public static void register(IEventBus bus) {
        TRIGGERS.register(bus);
    }

    public static void action(@Nullable ServerPlayer player, String action) {
        if (player != null) ACTION.get().fire(player, action);
    }

    /** Datei am Computer gespeichert: Lua-Programm oder Blueprint? */
    public static void saved(ServerPlayer player, String path, String text) {
        if (text.isBlank()) return;
        if (de.marcel1853.crazypc.api.CrazyPcApi.isProgram(path)) action(player, PROGRAM);
        else if (path.endsWith(".bp")) action(player, BLUEPRINT);
    }

    private static final class ActionTrigger extends SimpleCriterionTrigger<Instance> {
        @Override
        public Codec<Instance> codec() {
            return Instance.CODEC;
        }

        void fire(ServerPlayer player, String action) {
            trigger(player, t -> t.action.equals(action));
        }
    }

    private record Instance(Optional<ContextAwarePredicate> player, String action) implements SimpleCriterionTrigger.SimpleInstance {
        static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                Codec.STRING.fieldOf("action").forGetter(Instance::action)).apply(i, Instance::new));
    }
}
