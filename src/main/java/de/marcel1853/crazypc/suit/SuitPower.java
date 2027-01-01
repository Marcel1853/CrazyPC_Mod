package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Was die Rüstung mit Strom kann: mehr Schutz, weiche Landung, Visier. Rechnet nur bei Spielern, die sie tragen. */
public final class SuitPower {
    private static final ResourceLocation BONUS = Suit.id("suit");
    private static final int CHECK = 20, PAY = 100;

    private SuitPower() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(SuitPower::tick);
        bus.addListener(SuitPower::hit);
        bus.addListener(SuitShield::hit);
        bus.addListener(SuitPower::fall);
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) SuitSession.close(p);
        });
        bus.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getTarget() instanceof ServerPlayer wearer && e.getEntity() instanceof ServerPlayer viewer) SuitSession.show(wearer, viewer);
        });
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.isDeadOrDying()) return;
        SuitSession.tick(p);
        if ((p.tickCount + p.getId()) % SuitEffects.MAGNET_TICKS == 0) SuitEffects.magnet(p);
        if ((p.tickCount + p.getId()) % CHECK != 0) return;
        update(p);
        SuitSession.check(p);
        // Selten abrechnen: Jede Änderung am Item geht an alle Spieler in der Nähe
        if ((p.tickCount + p.getId()) % PAY == 0 && Suit.powered(p)) Suit.use(p, (Suit.worn(p) * Suit.USE + (running(p) ? SuitSession.PROGRAM_USE : 0) + SuitModules.use(p)) * PAY);
    }

    private static boolean running(ServerPlayer p) {
        SuitSession s = SuitSession.of(p);
        return s != null && s.running();
    }

    /** Schutz an den Akku anpassen: voll getragen etwas stärker als Netherit. */
    public static void update(ServerPlayer p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (Suit.isChest(chest) && !CrazyConfig.energyEnabled() && Suit.get(chest) < Suit.CAPACITY) Suit.set(chest, Suit.CAPACITY);
        int worn = Suit.powered(p) ? Suit.worn(p) : 0;
        bonus(p, Attributes.ARMOR, worn * 2);
        bonus(p, Attributes.ARMOR_TOUGHNESS, worn * 4);
        bonus(p, Attributes.KNOCKBACK_RESISTANCE, worn * 0.1);
        SuitEffects.update(p);
    }

    static void bonus(LivingEntity e, Holder<Attribute> what, double amount) {
        AttributeInstance a = e.getAttribute(what);
        if (a == null) return;
        AttributeModifier old = a.getModifier(BONUS);
        if ((old == null ? 0 : old.amount()) == amount) return;
        if (amount == 0) a.removeModifier(BONUS);
        else a.addOrUpdateTransientModifier(new AttributeModifier(BONUS, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    private static void hit(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !Suit.powered(p)) return;
        if (SuitSession.of(p) != null) SuitSession.of(p).hurt(event.getNewDamage());
        Suit.use(p, (int) Math.min(100_000, event.getNewDamage() * Suit.HIT_USE));
    }

    /** Die Dämpfer der Stiefel fangen jeden Sturz ab, solange der Strom reicht. */
    private static void fall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !Suit.wears(p, EquipmentSlot.FEET) || !Suit.powered(p)) return;
        double deep = event.getDistance() - 3;
        if (deep <= 0 || !Suit.use(p, (int) Math.min(100_000, Math.ceil(deep) * Suit.FALL_USE))) return;
        event.setDamageMultiplier(0);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, 0.5f, 1.4f);
    }

    /** Taste: Visier oder Bildschirm auf- und zuklappen. */
    public static void toggleVisor(ServerPlayer p) {
        if (!Suit.wears(p, EquipmentSlot.HEAD) || p.isSpectator()) return;
        ItemStack helmet = p.getItemBySlot(EquipmentSlot.HEAD);
        boolean open = !Suit.open(helmet);
        helmet.set(ModComponents.SUIT_OPEN.get(), open);
        update(p);
        p.level().playSound(null, p.blockPosition(), open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.35f, 1.7f);
    }
}
