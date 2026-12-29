package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.core.init.ModTrains;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.train.CartLoader;
import de.marcel1853.crazypc.train.Locomotive;
import de.marcel1853.crazypc.train.TrainLook;
import de.marcel1853.crazypc.train.Wagon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Spieltests: Waggons und das wählbare Aussehen. */
final class WagonTests {
    private WagonTests() {
    }

    private static void check(GameTestHelper h, boolean ok, String text) {
        if (!ok) throw h.assertionException(Component.literal(text));
    }

    private static void track(GameTestHelper h, int x) {
        for (int z = 0; z < 8; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            h.setBlock(new BlockPos(x, 1, z), Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH));
        }
    }

    private static Wagon wagon(GameTestHelper h, double x, double z, TrainLook look) {
        Wagon w = Wagon.create(h.getLevel(), h.absoluteVec(new Vec3(x, 1.0625, z)));
        w.setLook(look);
        h.getLevel().addFreshEntity(w);
        return w;
    }

    /** Abstände im Zug, zwei Sitzplätze nur im Personenwagen, Belader füllt den Waggon, beim Abbauen fällt alles heraus. */
    static void waggons(GameTestHelper h) {
        track(h, 3);
        Locomotive l = Locomotive.create(h.getLevel(), h.absoluteVec(new Vec3(3.5, 1.0625, 6.5)), false);
        l.setEnergy(50_000);
        l.setOwner(new PlayerRef(UUID.randomUUID(), "Test"));
        h.getLevel().addFreshEntity(l);
        Wagon a = wagon(h, 3.5, 4.7, TrainLook.STEAM), b = wagon(h, 3.5, 2.9, TrainLook.RETRO);
        BlockPos belader = new BlockPos(4, 1, 4);
        h.setBlock(belader, ModTrains.CART_LOADER.get().defaultBlockState().setValue(StationBlock.FACING, Direction.WEST));
        ((CartLoader) h.getLevel().getBlockEntity(h.absolutePos(belader))).box.setItem(0, new ItemStack(Items.COAL, 64));
        a.setItem(Wagon.SIZE - 1, new ItemStack(Items.DIAMOND));
        var leute = new net.minecraft.world.entity.player.Player[]{h.makeMockPlayer(GameType.SURVIVAL), h.makeMockPlayer(GameType.SURVIVAL), h.makeMockPlayer(GameType.SURVIVAL)};
        h.startSequence()
                .thenExecuteAfter(3, () -> {
                    check(h, l.train.couple() == 2, "gekuppelt: " + l.train.wagons().size());
                    double eins = l.position().distanceTo(a.position()), zwei = a.position().distanceTo(b.position());
                    check(h, Math.abs(eins - 1.8) < 0.01 && Math.abs(zwei - 1.8) < 0.01, "Abstände " + eins + " und " + zwei);
                    check(h, !leute[0].startRiding(a), "sitzt im Kohlewagen");
                    check(h, leute[0].startRiding(b) && leute[1].startRiding(b) && !leute[2].startRiding(b), "Plätze im Personenwagen: " + b.getPassengers().size());
                    leute[0].stopRiding();
                    leute[1].stopRiding();
                })
                .thenWaitUntil(() -> check(h, a.countItem(Items.COAL) == 64, "Belader: " + a.countItem(Items.COAL)))
                .thenExecute(() -> a.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 100))
                .thenExecuteAfter(2, () -> {
                    int kohle = 0, diamant = 0, wagen = 0;
                    for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, a.getBoundingBox().inflate(3))) {
                        ItemStack s = e.getItem();
                        if (s.is(Items.COAL)) kohle += s.getCount();
                        if (s.is(Items.DIAMOND)) diamant += s.getCount();
                        if (s.is(ModTrains.WAGON.get()) && TrainLook.of(s) == TrainLook.STEAM) wagen++;
                        e.discard();
                    }
                    check(h, kohle == 64 && diamant == 1 && wagen == 1, "Kohle " + kohle + ", Diamant " + diamant + ", Waggon " + wagen);
                    check(h, l.train.wagons().isEmpty(), "der Rest hängt noch: " + l.train.wagons().size());
                })
                .thenSucceed();
    }

    /** Das Aussehen kommt aus dem Item, bleibt beim Speichern und steckt wieder im Item; der Waggon steht immer längs. */
    static void aussehen(GameTestHelper h) {
        track(h, 1);
        track(h, 5);
        var spieler = h.makeMockPlayer(GameType.SURVIVAL);
        spieler.setYRot(Direction.EAST.toYRot());   // quer zum Gleis
        place(h, spieler, TrainLook.PLOUGH.put(new ItemStack(ModTrains.LOCOMOTIVE.get())), new BlockPos(1, 1, 3));
        place(h, spieler, TrainLook.HEAD.put(new ItemStack(ModTrains.WAGON.get())), new BlockPos(5, 1, 3));
        check(h, TrainLook.at(-1) == TrainLook.PLOUGH && TrainLook.at(6) == TrainLook.BOX, "im Kreis");
        check(h, ItemStack.isSameItemSameComponents(TrainLook.BOX.put(TrainLook.STEAM.put(new ItemStack(ModTrains.WAGON.get()))), new ItemStack(ModTrains.WAGON.get())), "Grundaussehen steht im Item");
        h.startSequence().thenExecuteAfter(3, () -> {
            var box = new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO)).expandTowards(7, 3, 7);
            Locomotive l = h.getLevel().getEntitiesOfClass(Locomotive.class, box).getFirst();
            Wagon w = h.getLevel().getEntitiesOfClass(Wagon.class, box).getFirst();
            check(h, l.look() == TrainLook.PLOUGH && TrainLook.of(l.getPickResult()) == TrainLook.PLOUGH, "Lok " + l.look());
            check(h, w.look() == TrainLook.HEAD && TrainLook.of(w.getPickResult()) == TrainLook.HEAD, "Waggon " + w.look());
            check(h, Direction.fromYRot(w.getYRot()).getAxis() == Direction.Axis.Z, "steht quer: " + w.getYRot());
            check(h, TrainTests.reload(h, l).look() == TrainLook.PLOUGH, "nach dem Laden");
        }).thenSucceed();
    }

    private static void place(GameTestHelper h, net.minecraft.world.entity.player.Player p, ItemStack s, BlockPos rail) {
        BlockPos at = h.absolutePos(rail);
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        s.useOn(new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, s, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
        check(h, p.getMainHandItem().isEmpty(), "Item nicht verbraucht");
    }
}
