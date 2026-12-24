package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fassaden verdecken ein Leitungsbündel mit dem Aussehen eines anderen Blocks. Wer einen Schraubenschlüssel in der Hand
 * hält, sieht und trifft stattdessen die Leitungen – alle oder nur die Sorte, die am Schlüssel eingestellt ist.
 */
public final class Facades {
    private Facades() {
    }

    /** Sichtweisen des Schraubenschlüssels der Reihe nach, als Bitmaske der Leitungsarten. */
    static final int[] VIEWS = {ConduitTypes.MASK, 0xFFFF, 1 << ConduitTypes.POWER, 1 << ConduitTypes.ITEMS, 1 << ConduitTypes.WATER, 1 << ConduitTypes.REDSTONE};
    static final String[] VIEW_NAMES = {"all", "network", "power", "items", "water", "redstone"};

    /** Nur Client: geladene Bündel, damit sie neu gezeichnet werden, wenn der Schraubenschlüssel wechselt. */
    public static final Set<ConduitBlockEntity> LOADED = ConcurrentHashMap.newKeySet();

    static int view(ItemStack wrench) {
        return Math.floorMod(wrench.getOrDefault(ModComponents.WRENCH_VIEW.get(), 0), VIEWS.length);
    }

    /** Leitungsarten, die der Spieler mit dem Schraubenschlüssel sieht; 0 = kein Schraubenschlüssel in der Hand. */
    public static int mask(@Nullable Player p) {
        if (p == null) return 0;
        ItemStack held = p.getMainHandItem().is(ModItems.WRENCH.get()) ? p.getMainHandItem() : p.getOffhandItem();
        return held.is(ModItems.WRENCH.get()) ? VIEWS[view(held)] : 0;
    }

    static int mask(CollisionContext ctx) {
        return ctx instanceof EntityCollisionContext e && e.getEntity() instanceof Player p ? mask(p) : 0;
    }

    /** Verdeckt hier eine Fassade die Leitungen vor diesem Spieler? */
    public static boolean hides(BlockGetter level, BlockPos pos, @Nullable Player p) {
        return mask(p) == 0 && level.getBlockEntity(pos) instanceof ConduitBlockEntity be && be.facade() != null;
    }

    /** Nur ganze Blöcke ohne eigenes Innenleben taugen als Fassade. */
    public static boolean usable(BlockState s) {
        return s.getRenderShape() == RenderShape.MODEL && !(s.getBlock() instanceof EntityBlock) && s.getFluidState().isEmpty()
                && Block.isShapeFullBlock(s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    static ItemStack stack(BlockState look) {
        ItemStack s = new ItemStack(ModItems.FACADE.get());
        s.set(ModComponents.FACADE.get(), look);
        return s;
    }

    /** Nur die Leitungen aus der Maske; null, wenn keine übrig bleibt. */
    public static ConduitGeometry.@Nullable Arms only(ConduitGeometry.@Nullable Arms a, int mask) {
        if (a == null || mask == 0) return a;
        int[] keep = java.util.stream.IntStream.range(0, a.types().length).filter(i -> (mask & 1 << a.types()[i]) != 0).toArray();
        if (keep.length == a.types().length) return a;
        if (keep.length == 0) return null;
        int[] types = new int[keep.length], slots = new int[keep.length], masks = new int[keep.length];
        int arms = 0;
        for (int i = 0; i < keep.length; i++) {
            types[i] = a.types()[keep[i]];
            slots[i] = a.slots()[keep[i]];
            masks[i] = a.masks()[keep[i]];
            arms |= masks[i];
        }
        long adapters = a.adapters();
        for (Direction d : Direction.values()) {
            int own = Adapters.own(adapters, d);
            if (own >= 0 && (mask & 1 << own) == 0) adapters = Adapters.without(adapters, d);
        }
        return new ConduitGeometry.Arms(types, slots, masks, a.plates() & arms, a.blocked(), adapters);
    }
}
