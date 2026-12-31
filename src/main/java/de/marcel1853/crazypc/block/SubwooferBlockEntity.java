package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.box.BoxBlockEntity;
import de.marcel1853.crazypc.box.BoxKind;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Subwoofer: spielt jeden Ton der Lautsprecher im Umkreis (8 Blöcke, Bühnen-Subwoofer mehr) eine Oktave tiefer mit. Die
 * Bassstufe (0–3) stellt man im Fenster oder über Lua ein. Damit Lautsprecher nicht die Welt
 * absuchen müssen, meldet sich jeder Subwoofer beim Laden in einer kleinen Liste pro Dimension an.
 */
public class SubwooferBlockEntity extends BoxBlockEntity implements DevicePanel {
    private static final int NAME = 1, BASS = 2;
    public static final int MAX_BASS = 3;
    private static final int FARTHEST = BoxKind.STAGE_SUB.range(BoxKind.STAGE_SUB.width * BoxKind.STAGE_SUB.height);
    private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED = new ConcurrentHashMap<>();

    private volatile int bass = 2;

    public SubwooferBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SUBWOOFER.get(), "subwoofer", pos, state);
    }

    public int bass() {
        return bass;
    }

    public void setBass(int value) {
        change(b -> ((SubwooferBlockEntity) b).bass = Math.clamp(value, 0, MAX_BASS));
    }

    // ---------------- Fenster ----------------

    @Override
    public void use(ServerPlayer player) {
        DeviceMenu.open(player, this);
    }

    @Override
    public String wikiPage() {
        return "subwoofer";
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        r.input(NAME, "Name", label);
        r.step(BASS, "Bass", bass == 0 ? "Aus" : bass + " / " + MAX_BASS);
        r.info("Name im Netzwerk", networkName());
        if (kind().stacks()) r.info("Blöcke im Verbund", String.valueOf(members().size()));
        r.info("Spielt mit im Umkreis", range() + " m");
        r.text("Verstärkt den Bass der Boxen in der Nähe, auch ohne Kabel.");
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        if (id == NAME) setLabel(value);
        else if (id == BASS) setBass(bass + stepOf(value));
    }

    @Override
    protected boolean configured() {
        return super.configured() || bass != 2;
    }

    @Override
    protected void copyFrom(BoxBlockEntity other) {
        super.copyFrom(other);
        if (other instanceof SubwooferBlockEntity s) bass = s.bass;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) LOADED.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) {
            Set<BlockPos> set = LOADED.get(level.dimension());
            if (set != null) set.remove(worldPosition);
        }
    }

    /** Geladene Subwoofer (je Verbund einer) in Reichweite einer der Boxen, in fester Reihenfolge. */
    public static List<SubwooferBlockEntity> near(ServerLevel level, List<BlockPos> speakers) {
        return LOADED.getOrDefault(level.dimension(), Set.of()).stream().sorted()
                .filter(p -> speakers.stream().anyMatch(s -> p.closerThan(s, FARTHEST)))
                .map(level::getBlockEntity).filter(SubwooferBlockEntity.class::isInstance).map(SubwooferBlockEntity.class::cast)
                .filter(b -> b.origin() == b && speakers.stream().anyMatch(s -> b.worldPosition.closerThan(s, b.range()))).toList();
    }

    /** Vom Lautsprecher aufgerufen (Server-Thread): alle Subwoofer in Reichweite spielen den Ton tiefer mit. */
    public static void echo(ServerLevel level, BlockPos speaker, Holder<SoundEvent> sound, float volume, float pitch) {
        Set<BlockPos> set = LOADED.get(level.dimension());
        if (set == null || set.isEmpty()) return;
        for (SubwooferBlockEntity sub : near(level, List.of(speaker))) {
            if (sub.bass == 0) continue;
            BlockPos p = sub.worldPosition;
            float v = Math.min(3f, volume * (0.45f * sub.bass));
            level.playSeededSound(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, sound, SoundSource.RECORDS,
                    v, Math.max(0.5f, pitch * 0.5f), level.getRandom().nextLong());
        }
    }

    @Override
    public double busPower() {
        return 1;
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = baseMethods(c);
        knob(m, c, "Bass", MAX_BASS, () -> bass, this::setBass);
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Bass", bass);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        bass = in.getIntOr("Bass", 2);
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        LOADED.clear();
    }
}
