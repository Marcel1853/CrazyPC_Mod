package de.marcel1853.crazypc.station;

import de.marcel1853.crazypc.computer.Attachments;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import org.jspecify.annotations.Nullable;


/** Gemeinsames aller Stationen: Netzwerkname, Besitzer, angeschlossene Computer und das Lämpchen. */
public abstract class StationBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, Peripheral {
    private final NetName netName = new NetName();
    private final String type;
    /** Computer → Name, unter dem er dieses Gerät kennt. */
    protected final Attachments computers = new Attachments();
    private PlayerRef owner = PlayerRef.NONE;

    protected StationBlockEntity(BlockEntityType<?> be, String type, BlockPos pos, BlockState state) {
        super(be, pos, state);
        this.type = type;
    }

    /** Jeden Tick auf dem Server. */
    protected void tick() {
    }

    /** Rechtsklick mit leerer Hand. */
    protected abstract void use(ServerPlayer player);

    public PlayerRef owner() {
        return owner;
    }

    /** Einstellen darf der Besitzer; ohne Besitzer jeder. */
    public boolean mayEdit(ServerPlayer p) {
        return owner.isNone() || owner.is(p.getUUID()) || de.marcel1853.crazypc.security.Security.bypass(p);
    }

    public void setOwner(PlayerRef p) {
        owner = p;
        setChanged();
    }

    /** Nummern der angeschlossenen Computer für die Fenster, laufende zuerst. */
    protected String computerNames() {
        return computers.keySet().stream().sorted(java.util.Comparator.comparing((Computer c) -> !c.isOn()).thenComparing(Computer::getId))
                .map(c -> "#" + c.getId()).distinct().limit(6).collect(java.util.stream.Collectors.joining(", "));
    }

    /** Zeile „Computer“: wer ist angeschlossen? */
    protected void computerRow(DevicePanel.Rows r) {
        if (computers.isEmpty()) r.word("Verbundener Computer", "keiner");
        else r.info("Verbundener Computer", computerNames());
    }

    protected ServerLevel server() {
        return (ServerLevel) level;
    }

    private long lampUntil;

    /** Lampe mit drei Sekunden Nachleuchten, für Geräte, die in kurzen Schüben arbeiten: sonst flackert sie. */
    protected void setCalmLamp(boolean on) {
        long now = server().getGameTime();
        if (on) lampUntil = now + 60;
        setLamp(now < lampUntil);
    }

    protected void setLamp(boolean on) {
        BlockState s = getBlockState();
        if (level != null && s.getValue(StationBlock.ON) != on) level.setBlock(worldPosition, s.setValue(StationBlock.ON, on), Block.UPDATE_CLIENTS);
    }

    /** Ereignis an alle angeschlossenen Computer; der Gerätename kommt als letzter Wert dazu. */
    protected void event(Object... ev) {
        computers.forEach((c, name) -> {
            Object[] all = java.util.Arrays.copyOf(ev, ev.length + 1);
            all[ev.length] = name;
            c.queueEvent(all);
        });
    }

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        return this;
    }

    @Override
    public String getPeripheralType() {
        return type;
    }

    @Override
    public String networkName() {
        return netName.get(this, type);
    }

    @Override
    public void attach(Computer c, String name) {
        computers.add(c, name);
    }

    @Override
    public void detach(Computer c, String name) {
        computers.remove(c, name);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        computers.clear();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        netName.save(out);
        if (!owner.isNone()) out.store("Owner", PlayerRef.CODEC, owner);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        netName.load(in);
        owner = in.read("Owner", PlayerRef.CODEC).orElse(PlayerRef.NONE);
    }
}
