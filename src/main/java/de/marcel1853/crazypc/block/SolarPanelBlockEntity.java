package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;

/**
 * Solarpanel: bis 10 × 10 Panels bilden eine Anlage. Jedes Panel mit freiem Himmel erzeugt mittags {@link #PER_PANEL}
 * FE/t, morgens, abends und bei Regen weniger. Der Strom gehört der ganzen Anlage: Eine Leitung an irgendeinem Panel reicht.
 */
public class SolarPanelBlockEntity extends StorageBlockEntity {
    public static final int PER_PANEL = 8, CAPACITY = 5_000, OUTPUT = 10_000;

    /** Gerät neben der Anlage, das Strom annehmen könnte. */
    private record Neighbor(BlockPos pos, Direction side) {
    }

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, 0, CAPACITY) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    /** Die ganze Anlage, für Leitungen und andere Mods. */
    public final StorageEnergy array = new StorageEnergy(this, OUTPUT);

    private int production, lit;
    private List<Neighbor> neighbors = List.of();   // nur der erste Block der Anlage

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLAR_PANEL.get(), pos, state);
    }

    /** Sonnenstand als Anteil 0–1: mittags 1, nachts 0. angle in Grad, 0 = Mittag. */
    public static double sun(double angle, boolean rain, boolean thunder) {
        double height = Math.cos(Math.toRadians(angle));
        double day = Mth.clamp(height * 1.3, 0, 1);   // rund um den Mittag volle Leistung
        return day * (thunder ? 0.2 : rain ? 0.4 : 1);
    }

    private static double sun(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight() || level.dimension() == Level.END) return 0;
        return sun(level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, pos), level.isRaining(), level.isThundering());
    }

    @Override
    protected void settle(Group g) {
        List<SolarPanelBlockEntity> panels = members(g, SolarPanelBlockEntity.class);
        if (panels.isEmpty()) return;
        double sun = sun(level, worldPosition);
        int bright = 0;
        long total = 0;
        for (SolarPanelBlockEntity p : panels) {
            total += p.energy.getAmountAsInt();
            boolean on = sun > 0.02 && level.canSeeSky(p.worldPosition.above());
            if (on) bright++;
            p.setLook(on ? 1 : 0);
        }
        int made = (int) Math.round(bright * PER_PANEL * sun);
        total = Math.min((long) CAPACITY * panels.size(), total + made * 10L);
        int each = (int) (total / panels.size()), rest = (int) (total % panels.size());
        for (SolarPanelBlockEntity p : panels) {
            int amount = each + (rest-- > 0 ? 1 : 0);
            if (p.energy.getAmountAsInt() != amount) p.energy.set(amount);
            p.production = made;
            p.lit = bright;
        }
        neighbors = findNeighbors(g);
    }

    private List<Neighbor> findNeighbors(Group g) {
        List<Neighbor> out = new ArrayList<>();
        for (BlockPos p : g.members()) {
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (d == Direction.UP || !level.isLoaded(n) || level.getBlockState(n).is(getBlockState().getBlock())) continue;
                if (level.getCapability(Capabilities.Energy.BLOCK, n, d.getOpposite()) != null) out.add(new Neighbor(n, d.getOpposite()));
            }
        }
        return out;
    }

    /** Strom an angrenzende Geräte und Leitungen abgeben, zusammen höchstens {@link #OUTPUT} FE/t. */
    @Override
    protected void everyTick() {
        int left = OUTPUT;
        for (Neighbor n : neighbors) {
            if (left <= 0) return;
            EnergyHandler target = level.isLoaded(n.pos) ? level.getCapability(Capabilities.Energy.BLOCK, n.pos, n.side) : null;
            if (target == null) continue;
            int offer;
            try (Transaction tx = Transaction.openRoot()) {   // erst fragen, wie viel hineinpasst
                offer = target.insert(left, tx);
            }
            if (offer <= 0) continue;
            try (Transaction tx = Transaction.openRoot()) {
                int got = array.extract(offer, tx);
                if (got <= 0) return;   // Anlage leer
                if (target.insert(got, tx) == got) {
                    tx.commit();
                    left -= got;
                }
            }
        }
    }

    @Override
    protected SimpleEnergyHandler energy() {
        return energy;
    }

    @Override
    protected int amount() {
        return energy.getAmountAsInt();
    }

    @Override
    protected int capacityEach() {
        return CAPACITY;
    }

    @Override
    protected int production() {
        return production;
    }

    @Override
    protected int lit() {
        return lit;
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
