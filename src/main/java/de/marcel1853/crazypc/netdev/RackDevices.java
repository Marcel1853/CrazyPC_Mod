package de.marcel1853.crazypc.netdev;

import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Die Netzwerkgeräte in den Einschüben eines Server-Racks. */
public final class RackDevices implements NetDevice.Owner {
    private final @Nullable NetDevice[] bays;
    private final ServerRackBlockEntity rack;

    public RackDevices(int size, ServerRackBlockEntity rack) {
        bays = new NetDevice[size];
        this.rack = rack;
    }

    @Override
    public @Nullable Level netLevel() {
        return rack.getLevel();
    }

    @Override
    public BlockPos netPos() {
        return rack.getBlockPos();
    }

    @Override
    public List<BlockPos> netConnectors() {
        return rack.connectors(rack.getBlockPos());
    }

    @Override
    public void netChanged() {
        rack.markDirty();
    }

    @Override
    public net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler netEnergy() {
        return rack.energy;
    }

    public @Nullable NetDevice get(int bay) {
        return bay >= 0 && bay < bays.length ? bays[bay] : null;
    }

    public List<NetDevice> all() {
        List<NetDevice> out = new ArrayList<>();
        for (NetDevice d : bays) if (d != null) out.add(d);
        return out;
    }

    /** Setzt ein Gerät ein, wenn das Item eines ist. */
    public boolean insert(int bay, ItemStack stack) {
        NetDeviceKind kind = NetDeviceBlock.kindOf(stack);
        if (kind == null) return false;
        NetDevice d = new NetDevice(kind, this);
        d.read(stack);
        bays[bay] = d;
        d.start();
        return true;
    }

    public ItemStack extract(int bay) {
        NetDevice d = get(bay);
        if (d == null) return ItemStack.EMPTY;
        d.stop();
        bays[bay] = null;
        ItemStack out = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("crazypc", d.kind.type)));
        NetConfig c = d.itemConfig();
        if (c != null) out.set(ModComponents.NET_CONFIG.get(), c);
        if (d.diskContents() != null) out.set(DataComponents.CONTAINER, d.diskContents());
        return out;
    }

    public void start() {
        for (NetDevice d : all()) d.start();
    }

    public void stop() {
        for (NetDevice d : all()) d.stop();
    }

    public void save(ValueOutput out) {
        for (int i = 0; i < bays.length; i++) {
            if (bays[i] == null) continue;
            ValueOutput c = out.child("Net" + i);
            c.putInt("Kind", bays[i].kind.ordinal());
            bays[i].save(c);
        }
    }

    public void load(ValueInput in) {
        NetDeviceKind[] kinds = NetDeviceKind.values();
        for (int i = 0; i < bays.length; i++) {
            bays[i] = null;
            ValueInput c = in.child("Net" + i).orElse(null);
            int k = c == null ? -1 : c.getIntOr("Kind", -1);
            if (k < 0 || k >= kinds.length) continue;
            bays[i] = new NetDevice(kinds[k], this);
            bays[i].load(c);
        }
    }
}
