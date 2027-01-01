package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.smelter.SmelterBlock;
import de.marcel1853.crazypc.smelter.SmelterBlockEntity;
import de.marcel1853.crazypc.smelter.SmelterShape;
import de.marcel1853.crazypc.menu.AmbientGeneratorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Strom aus der Umgebung, ohne Brennstoff. Der Wärmegenerator misst die Temperatur rundherum, der Leere-Generator den
 * offenen Abgrund unter sich. Schmelzöfen nebenan geben dem Wärmegenerator ihre Hitze ab und werden dabei kälter. Beide schaffen höchstens {@link #MAX_RATE} FE/t.
 */
public class AmbientGeneratorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int MAX_RATE = 200, CAPACITY = 50_000, OUTPUT = 1_000;
    /** Ab dieser Temperatur gibt es Strom; bei {@link #MAX_TEMP} ist die Grenze erreicht. */
    public static final int MIN_TEMP = 40, MAX_TEMP = 1_240;
    /** Ab so vielen Blöcken Tiefe zählt eine Säule Abgrund ganz. */
    public static final int FULL_DEPTH = 40;
    private static final int MEASURE_EVERY = 40;

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, 0, OUTPUT) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    /** Temperatur in °C oder offene Leere in Prozent. */
    private int value;
    private int rate, wait;
    /** Schmelzöfen nebenan und was sie zuletzt zusammen gebracht haben. */
    private final Set<SmelterBlockEntity> smelters = new LinkedHashSet<>();
    private int waste;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return i == 0 ? value : i == 1 ? rate + waste : i == 2 ? energy.getAmountAsInt() / 10 : waste;
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return AmbientGeneratorMenu.DATA_COUNT;
        }
    };

    public AmbientGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AMBIENT_GENERATOR.get(), pos, state);
    }

    public boolean heat() {
        return getBlockState().getBlock() instanceof AmbientGeneratorBlock b && b.kind == AmbientGeneratorBlock.Kind.HEAT;
    }

    public int value() {
        return value;
    }

    public int rate() {
        return rate;
    }

    /** FE/t aus Schmelzöfen nebenan. */
    public int waste() {
        return waste;
    }

    /** FE/t bei dieser Temperatur. */
    public static int heatRate(int celsius) {
        return Mth.clamp((celsius - MIN_TEMP) * MAX_RATE / (MAX_TEMP - MIN_TEMP), 0, MAX_RATE);
    }

    /** FE/t bei so viel Prozent offener Leere. */
    public static int voidRate(int percent) {
        return Mth.clamp(percent * MAX_RATE / 100, 0, MAX_RATE);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AmbientGeneratorBlockEntity be) {
        if (--be.wait <= 0) {
            be.wait = MEASURE_EVERY;
            be.measure();
        }
        int made = Math.min(be.rate, CAPACITY - be.energy.getAmountAsInt());
        if (made > 0) be.energy.set(be.energy.getAmountAsInt() + made);
        be.waste = 0;
        int room = Math.min(MAX_RATE - be.rate, CAPACITY - be.energy.getAmountAsInt());   // voll: Der Ofen behält seine Hitze
        boolean warm = false;
        for (SmelterBlockEntity s : be.smelters) {
            if (s.isRemoved() || !s.formed()) continue;
            warm |= s.wasteHeat() > 0;
            be.waste += s.drawHeat(level.getGameTime(), room - be.waste);
        }
        if (be.waste > 0) be.energy.set(be.energy.getAmountAsInt() + be.waste);
        be.push();
        boolean on = be.rate > 0 || warm;
        if (state.getValue(AmbientGeneratorBlock.ON) != on) level.setBlock(pos, state.setValue(AmbientGeneratorBlock.ON, on), Block.UPDATE_ALL);
    }

    private void measure() {
        value = heat() ? temperature() : openness();
        rate = heat() ? heatRate(value) : voidRate(value);
    }

    // ------------------------------------------------------------------ Wärme

    /** Grundwärme der Gegend und alles Heiße oder Kalte in den 26 Blöcken rundherum. */
    private int temperature() {
        smelters.clear();
        var biome = level.getBiome(worldPosition);
        boolean nether = biome.is(BiomeTags.IS_NETHER);
        double t = nether ? 200 : biome.is(BiomeTags.IS_END) ? -20 : biome.value().getBaseTemperature() * 22;
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
            if (p.equals(worldPosition) || !level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            SmelterBlockEntity oven = s.getBlock() instanceof SmelterBlock ? SmelterShape.core(level, p, s) : null;
            if (oven != null) smelters.add(oven);
            int d = warmth(s);
            t += d > 0 && nether ? d * 1.5 : d;
        }
        return (int) Math.round(Mth.clamp(t, -100, 2_000));
    }

    /** So viele °C bringt ein Block direkt daneben. */
    private int warmth(BlockState s) {
        if (s.is(getBlockState().getBlock())) return -60;   // Nachbar-Generatoren nehmen sich die Wärme weg
        if (s.getFluidState().is(FluidTags.LAVA)) return s.getFluidState().isSource() ? 40 : 20;
        if (s.is(Blocks.LAVA_CAULDRON)) return 40;
        if (s.is(Blocks.MAGMA_BLOCK)) return 12;
        if (s.getBlock() instanceof BaseFireBlock || CampfireBlock.isLitCampfire(s)) return 15;
        if (s.getFluidState().is(FluidTags.WATER) || s.is(Blocks.ICE) || s.is(Blocks.PACKED_ICE) || s.is(Blocks.BLUE_ICE)
                || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)) return -20;
        return 0;
    }

    // ------------------------------------------------------------------ Leere

    /** Prozent offener Abgrund unter 3 × 3 Säulen; außerhalb des End zählt er nur ein Viertel. */
    private int openness() {
        double open = 0;
        int others = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos side = worldPosition.offset(dx, 0, dz);
            if (!level.isLoaded(side)) continue;
            open += column(side);
            if ((dx != 0 || dz != 0) && level.getBlockState(side).is(getBlockState().getBlock())) others++;
        }
        double p = open / 9 * 100 * (level.getBiome(worldPosition).is(BiomeTags.IS_END) ? 1 : 0.25);
        return (int) Math.round(p * Math.max(0, 1 - others * 0.1));   // Nachbar-Generatoren teilen sich den Abgrund
    }

    /** 0, sobald ein Block im Weg ist, sonst nach Tiefe bis 1. */
    private double column(BlockPos from) {
        int depth = from.getY() - level.getMinY();
        BlockPos.MutableBlockPos p = from.mutable();
        for (int i = 0; i < depth; i++) if (!level.getBlockState(p.move(Direction.DOWN)).isAir()) return 0;
        return Math.min(1, depth / (double) FULL_DEPTH);
    }

    // ------------------------------------------------------------------ Strom und Fenster

    /** Strom an angrenzende Geräte abgeben, zusammen höchstens {@link #OUTPUT} FE/t. */
    private void push() {
        int left = Math.min(OUTPUT, energy.getAmountAsInt());
        for (Direction d : Direction.values()) {
            if (left <= 0) break;
            EnergyHandler target = level.getCapability(Capabilities.Energy.BLOCK, worldPosition.relative(d), d.getOpposite());
            if (target == null) continue;
            try (Transaction tx = Transaction.openRoot()) {
                int put = target.insert(left, tx);
                if (put > 0) {
                    tx.commit();
                    left -= put;
                    energy.set(energy.getAmountAsInt() - put);
                }
            }
        }
    }

    public void openMenu(ServerPlayer player) {
        player.openMenu(this, buf -> buf.writeBlockPos(worldPosition).writeBoolean(heat()));
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AmbientGeneratorMenu(id, data, worldPosition, heat());
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        energy.serialize(out.child("Energy"));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        in.child("Energy").ifPresent(energy::deserialize);
    }
}
