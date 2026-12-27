package de.marcel1853.crazypc.block;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.computer.ComputerHeat;
import de.marcel1853.crazypc.computer.Hardware;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.core.init.ModSounds;
import de.marcel1853.crazypc.item.PartItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Energieverbrauch und Hitze einer Recheneinheit (pro Tick). */
final class ComputerPower {
    private ComputerPower() {
    }

    static void tickEnergy(ComputerUnit be, Computer c) {
        Hardware hw = c.hardware();
        if (!c.isOn() || hw == null) {
            be.energyUsage = be.busUsage = 0;
            return;
        }
        if (be.tickCount % 20 == 0 && be.getLevel() != null) be.busUsage = BusPower.share(c, be.getLevel().getGameTime());
        be.energyUsage = hw.energyPerTick(c.getCpuLoadForEnergy(), c.gpu.load(), c.music.activeBoxes()) + be.busUsage;
        if (!CrazyConfig.energyEnabled() || be.owner.creative()) return;
        be.energyDebt += be.energyUsage;
        int whole = (int) be.energyDebt;
        if (whole <= 0) return;
        var energy = be.owner.energy();
        int stored = energy.getAmountAsInt();
        if (stored < whole) {
            energy.set(0);
            be.energyDebt = 0;
            c.shutdown();
            if (be.program() != null) {
                be.program().log(14, tr("Kein Strom mehr."));
                return;
            }
            c.terminal.setTextColor(14);
            c.terminal.setCursorPos(1, 1);
            c.terminal.write(tr("Kein Strom mehr."));
        } else {
            energy.set(stored - whole);
            be.energyDebt -= whole;
        }
    }

    static void tickHeat(ComputerUnit be, ServerLevel level, Computer c) {
        if (!CrazyConfig.heatEnabled() || be.owner.creative()) {
            be.temperature = ComputerHeat.AMBIENT;
            return;
        }
        BlockPos pos = be.getBlockPos();
        if (be.tickCount % 20 == 1) {
            double[] env = ComputerHeat.environment(level, pos);
            be.envCooling = env[0];
            be.envHeat = env[1];
            be.ambient = ComputerHeat.ambient(level, pos);
            int water = be.waterBlocks();
            be.waterCooling = water == 0 ? 0 : water * CoolingLoops.coolingPerBlock(level, pos, be.owner.totalWaterBlocks(be));
        }
        double gen = be.envHeat / 20.0;
        double base = level.getBlockState(pos).getBlock() instanceof ComputerBlock cb ? cb.kind.baseCooling : ComputerHeat.BASE_COOLING;
        double cooling = base + be.envCooling + be.waterCooling;
        Hardware hw = c.isOn() ? c.hardware() : null;
        if (hw != null) {
            gen += hw.heatPerTick(c.getCpuLoadForEnergy(), c.gpu.load(), c.music.activeBoxes() > 0);
            cooling += hw.coolingPower();
        } else {
            // Kühlkörper kühlen auch im ausgeschalteten Zustand
            for (int slot : new int[]{ComputerUnit.SLOT_COOL1, ComputerUnit.SLOT_COOL2}) {
                if (be.kindIn(slot) == PartKind.HEATSINK) cooling += PartKind.HEATSINK.cooling;
            }
        }
        double before = be.temperature;
        be.temperature = ComputerHeat.step(be.temperature, gen, cooling, be.ambient);
        if (Math.abs(before - be.temperature) > 0.05) be.statsDirty = true;

        if (c.isOn() && be.temperature >= ComputerHeat.WARN_TEMP && be.tickCount % 100 == 0) {
            c.queueEvent("overheat", be.temperature);
            level.playSound(null, pos, ModSounds.OVERHEAT_WARNING.get(), SoundSource.BLOCKS, 0.5f, 1.0f);
        }
        if (be.temperature >= ComputerHeat.DAMAGE_TEMP && be.tickCount % 20 == 0 && CrazyConfig.partDamage()
                && level.getRandom().nextFloat() < 0.15f) {
            burnRandomPart(be, level, c);
        }
        if (be.temperature >= ComputerHeat.WARN_TEMP && be.tickCount % 10 == 0) {
            level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5,
                    2, 0.25, 0.05, 0.25, 0.01);
        }
    }

    /** Lässt ein zufälliges Teil durchbrennen (Überhitzung). Die CPU trifft es doppelt so oft. */
    private static void burnRandomPart(ComputerUnit be, ServerLevel level, Computer c) {
        SimpleContainer parts = be.getParts();
        List<Integer> candidates = new ArrayList<>();
        for (int i = 0; i < parts.getContainerSize(); i++) {
            if (parts.getItem(i).getItem() instanceof PartItem p && !p.kind.creative()) {
                candidates.add(i);
                if (i == ComputerUnit.SLOT_CPU) candidates.add(i);
            }
        }
        if (candidates.isEmpty()) return;
        int slot = candidates.get(level.getRandom().nextInt(candidates.size()));
        Component name = parts.getItem(slot).getHoverName();
        parts.setItem(slot, new ItemStack(ModItems.broken(((PartItem) parts.getItem(slot).getItem()).kind)));
        if (c.isOn()) c.shutdown();
        c.terminal.reset();
        c.terminal.setTextColor(14);
        c.terminal.setCursorPos(1, 1);
        c.terminal.write(tr("Überhitzung! Bauteil durchgebrannt:"));
        c.terminal.setTextColor(0);
        c.terminal.setCursorPos(1, 2);
        c.terminal.write(name.getString());
        BlockPos pos = be.getBlockPos();
        level.playSound(null, pos, ModSounds.PART_BURNOUT.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                20, 0.3, 0.2, 0.3, 0.02);
        level.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                6, 0.2, 0.1, 0.2, 0.0);
    }
}
