package de.marcel1853.crazypc.netdev;

import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import de.marcel1853.crazypc.port.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Block-Entity eines einzeln stehenden Netzwerkgeräts; die Logik steckt in {@link NetDevice}. */
public class NetDeviceBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements NetDevice.Owner, WiredNetworks.NetDeviceHolder, PeripheralProvider {
    public static final int CAPACITY = 10_000;

    private final NetDevice device;
    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, CAPACITY / 4, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };

    public NetDeviceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NET_DEVICE.get(), pos, state);
        device = new NetDevice(state.getBlock() instanceof NetDeviceBlock b ? b.kind : NetDeviceKind.SWITCH, this);
    }

    public NetDevice device() {
        return device;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, NetDeviceBlockEntity be) {
        be.device.tick();
        if ((level.getGameTime() + pos.asLong()) % 20 != 0) return;
        boolean on = be.device.working();
        if (state.getValue(NetDeviceBlock.ON) != on) level.setBlock(pos, state.setValue(NetDeviceBlock.ON, on), Block.UPDATE_CLIENTS);
    }

    @Override
    public @Nullable Level netLevel() {
        return level;
    }

    @Override
    public BlockPos netPos() {
        return worldPosition;
    }

    @Override
    public List<BlockPos> netConnectors() {
        return List.of(worldPosition);
    }

    @Override
    public void netChanged() {
        setChanged();
    }

    @Override
    public SimpleEnergyHandler netEnergy() {
        return energy;
    }

    @Override
    public List<NetDevice> netDevices() {
        return List.of(device);
    }

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        return device;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        device.start();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        device.stop();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        device.save(out);
        energy.serialize(out.child("Energy"));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        device.load(in);
        in.child("Energy").ifPresent(energy::deserialize);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        device.read(components);
        WiredNetworks.invalidate();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModComponents.NET_CONFIG.get(), device.itemConfig());
        components.set(DataComponents.CONTAINER, device.diskContents());
    }

    /** Nach dem Abbauen stehen Einstellungen und Festplatten schon im Item. */
    @Override
    @Deprecated
    public void removeComponentsFromTag(ValueOutput out) {
        out.discard("Config");
        out.discard("Items");
    }
}
