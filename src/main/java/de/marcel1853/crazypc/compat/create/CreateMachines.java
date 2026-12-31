package de.marcel1853.crazypc.compat.create;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.compat.create.CreateCompat.lower;
import static de.marcel1853.crazypc.compat.create.CreateCompat.type;

import com.simibubi.create.content.contraptions.IDisplayAssemblyExceptions;
import com.simibubi.create.content.contraptions.bearing.ClockworkBearingBlockEntity;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.bearing.WindmillBearingBlockEntity;
import com.simibubi.create.content.contraptions.elevator.ElevatorColumn;
import com.simibubi.create.content.contraptions.elevator.ElevatorContactBlock;
import com.simibubi.create.content.contraptions.elevator.ElevatorContactBlockEntity;
import com.simibubi.create.content.contraptions.piston.LinearActuatorBlockEntity;
import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;
import com.simibubi.create.content.kinetics.transmission.sequencer.Instruction;
import com.simibubi.create.content.kinetics.transmission.sequencer.InstructionSpeedModifiers;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencerInstructions;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlock;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import de.marcel1853.crazypc.api.LuaApiException;
import de.marcel1853.crazypc.api.LuaArguments;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Drehkraft, Einstellungen, bewegte Bauwerke, Anzeigen, Kessel und Schalter von Create. */
final class CreateMachines {
    private CreateMachines() {
    }

    private static final int LONGEST_TEXT = 256;

    static void register() {
        kinetics();
        settings();
        contraptions();
        displays();
        rest();
    }

    private static void kinetics() {
        type("create_kinetic", KineticBlockEntity.class, be -> true, (be, t) -> {
            t.put("speed", be.getSpeed());
            t.put("overstressed", be.isOverStressed());
            t.put("stress", stress(be));
            t.put("stressCapacity", capacity(be));
        }).add("getSpeed", (be, a, b) -> be.getSpeed())
                .add("isOverstressed", (be, a, b) -> be.isOverStressed())
                .add("getStress", (be, a, b) -> stress(be))
                .add("getStressCapacity", (be, a, b) -> capacity(be));
        type("create_motor", KineticBlockEntity.class, be -> motor(be) != null, (be, t) -> t.put("targetSpeed", motor(be).getValue()))
                .add("setSpeed", (be, a, b) -> set(motor(be), a.getInt(0)))
                .add("getTargetSpeed", (be, a, b) -> motor(be).getValue());
        type("create_gearshift", SequencedGearshiftBlockEntity.class, be -> true, (be, t) -> t.put("busy", !be.isIdle()))
                .add("rotate", (be, a, b) -> run(be, SequencerInstructions.TURN_ANGLE, a))
                .add("move", (be, a, b) -> run(be, SequencerInstructions.TURN_DISTANCE, a))
                .add("isBusy", (be, a, b) -> !be.isIdle());
    }

    /** Belastung des ganzen Netzes, an dem die Maschine hängt. */
    private static float stress(KineticBlockEntity be) {
        return be.hasNetwork() ? be.getOrCreateNetwork().calculateStress() : 0;
    }

    private static float capacity(KineticBlockEntity be) {
        return be.hasNetwork() ? be.getOrCreateNetwork().calculateCapacity() : 0;
    }

    private static @Nullable ScrollValueBehaviour motor(KineticBlockEntity be) {
        return be instanceof SpeedControllerBlockEntity s ? s.targetSpeed : be instanceof CreativeMotorBlockEntity m ? m.generatedSpeed : null;
    }

    /** rotate(grad, tempo) und move(blöcke, tempo): Tempo 1 oder 2, negativ = rückwärts. */
    private static Object run(SequencedGearshiftBlockEntity be, SequencerInstructions what, LuaArguments a) {
        int amount = a.getInt(0), speed = a.getInt(1, 1);
        if (be.getSpeed() == 0) throw new LuaApiException(tr("Hier kommt keine Drehkraft an"));
        if (amount < 0) speed = -speed;
        InstructionSpeedModifiers how = speed >= 2 ? InstructionSpeedModifiers.FORWARD_FAST : speed >= 0 ? InstructionSpeedModifiers.FORWARD
                : speed == -1 ? InstructionSpeedModifiers.BACK : InstructionSpeedModifiers.BACK_FAST;
        be.getInstructions().clear();
        be.getInstructions().add(new Instruction(what, how, Math.abs(amount)));
        be.getInstructions().add(new Instruction(SequencerInstructions.END));
        be.run(0);
        return true;
    }

    // ------------------------------------------------------------------ Einstellung am Block (das Feld zum Scrollen)

    private static void settings() {
        type("create_setting", SmartBlockEntity.class, be -> be.getBehaviour(ScrollValueBehaviour.TYPE) != null, (be, t) -> {
            ScrollValueBehaviour s = be.getBehaviour(ScrollValueBehaviour.TYPE);
            t.put("value", s.getValue());
            if (s instanceof ScrollOptionBehaviour<?> o) t.put("option", lower(o.get()));
        }).add("getValue", (be, a, b) -> be.getBehaviour(ScrollValueBehaviour.TYPE).getValue())
                .add("getOptions", (be, a, b) -> options(be.getBehaviour(ScrollValueBehaviour.TYPE)))
                .add("setValue", (be, a, b) -> {
                    ScrollValueBehaviour s = be.getBehaviour(ScrollValueBehaviour.TYPE);
                    if (!(a.get(0) instanceof String name)) return set(s, a.getInt(0));
                    int i = options(s).indexOf(name);
                    if (i < 0) throw new LuaApiException(tr("Diese Einstellung gibt es hier nicht: ") + name);
                    return set(s, i);
                });
    }

    /** Create begrenzt den Wert selbst; zurück kommt, was wirklich gilt. */
    private static int set(ScrollValueBehaviour s, int value) {
        s.setValue(value);
        return s.getValue();
    }

    private static List<String> options(ScrollValueBehaviour s) {
        List<String> out = new ArrayList<>();
        if (s instanceof ScrollOptionBehaviour<?> o) for (Object e : ((Enum<?>) o.get()).getDeclaringClass().getEnumConstants()) out.add(lower((Enum<?>) e));
        return out;
    }

    // ------------------------------------------------------------------ Bewegte Bauwerke

    private static void contraptions() {
        type("create_contraption", KineticBlockEntity.class, be -> be instanceof MechanicalBearingBlockEntity || be instanceof ClockworkBearingBlockEntity
                || be instanceof LinearActuatorBlockEntity, (be, t) -> {
            t.put("assembled", assembled(be));
            if (be instanceof MechanicalBearingBlockEntity m) t.put("angle", m.getInterpolatedAngle(1));
            if (be instanceof LinearActuatorBlockEntity l) t.put("offset", l.offset);
            // warum das Zusammenbauen nicht geklappt hat, in Creates eigenen Worten
            if (be instanceof IDisplayAssemblyExceptions d && d.getLastAssemblyException() != null) t.put("problem", d.getLastAssemblyException().component.getString());
        }).add("isAssembled", (be, a, b) -> assembled(be))
                .add("assemble", (be, a, b) -> {
                    if (assembled(be)) return true;
                    if (be.getSpeed() == 0 && !(be instanceof WindmillBearingBlockEntity)) throw new LuaApiException(tr("Hier kommt keine Drehkraft an"));
                    if (be instanceof MechanicalBearingBlockEntity m) m.assemble();
                    else if (be instanceof ClockworkBearingBlockEntity c) c.assemble();
                    else if (be instanceof LinearActuatorBlockEntity l) l.assembleNextTick = true;
                    return be instanceof LinearActuatorBlockEntity || assembled(be);
                })
                .add("disassemble", (be, a, b) -> {
                    if (!assembled(be)) return true;
                    if (be instanceof MechanicalBearingBlockEntity m) m.disassemble();
                    else if (be instanceof ClockworkBearingBlockEntity c) c.disassemble();
                    else if (be instanceof LinearActuatorBlockEntity l) l.disassemble();
                    return !assembled(be);
                });
        type("create_elevator", ElevatorContactBlockEntity.class, be -> true, (be, t) -> {
            t.put("floor", be.shortName);
            t.put("floorName", be.longName);
            t.put("currentFloor", be.lastReportedCurrentFloor);
        }).add("callElevator", (be, a, b) -> {
            Level level = b.level();
            ElevatorColumn column = ElevatorColumn.get(level, ElevatorContactBlock.getColumnCoords(level, b.pos()));
            if (column == null || !column.isActive() || !(b.state().getBlock() instanceof ElevatorContactBlock block)) {
                throw new LuaApiException(tr("Hier fährt gerade kein Aufzug"));
            }
            block.callToContactAndUpdate(column, b.state(), level, b.pos(), false);
            return true;
        });
    }

    private static boolean assembled(KineticBlockEntity be) {
        return be instanceof MechanicalBearingBlockEntity m ? m.isRunning() : be instanceof ClockworkBearingBlockEntity c ? c.isRunning()
                : be instanceof LinearActuatorBlockEntity l && l.running;
    }

    // ------------------------------------------------------------------ Anzeigen

    private static void displays() {
        type("create_nixie", NixieTubeBlockEntity.class, be -> true, (be, t) -> t.put("text", be.getFullText().getString()))
                .add("setText", (be, a, b) -> {
                    Level level = b.level();
                    String json = Component.Serializer.toJson(Component.literal(text(a.get(0))), level.registryAccess());
                    NixieTubeBlock.walkNixies(level, b.pos(), true, (pos, row) -> {
                        if (level.getBlockEntity(pos) instanceof NixieTubeBlockEntity n) n.displayCustomText(json, row);
                    });
                    return true;
                });
        type("create_board", FlapDisplayBlockEntity.class, be -> true, (be, t) -> {
            FlapDisplayBlockEntity c = be.getController();
            if (c == null) return;
            t.put("lines", c.ySize * 2);
            t.put("columns", c.getMaxCharCount());
        }).add("setText", (be, a, b) -> {
            FlapDisplayBlockEntity c = board(be);
            int line = a.getInt(0);
            if (line < 1 || line > c.ySize * 2) throw new LuaApiException(tr("Diese Zeile gibt es nicht: ") + line);
            c.applyTextManually(line - 1, a.has(1) ? Component.literal(text(a.get(1))) : null);
            DyeColor color = color(a, 2);
            if (color != null) c.setColour(line - 1, color);
            return true;
        }).add("clear", (be, a, b) -> {
            FlapDisplayBlockEntity c = board(be);
            for (int i = 0; i < c.ySize * 2; i++) c.applyTextManually(i, null);
            return true;
        }).add("getSize", (be, a, b) -> new Object[]{board(be).getMaxCharCount(), board(be).ySize * 2});
    }

    private static FlapDisplayBlockEntity board(FlapDisplayBlockEntity be) {
        FlapDisplayBlockEntity c = be.getController();
        if (c == null) throw new LuaApiException(tr("Die Anzeigetafel ist noch nicht fertig"));
        return c;
    }

    private static String text(@Nullable Object o) {
        String s = o == null ? "" : o instanceof Double d && d == Math.rint(d) && Math.abs(d) < 1e15 ? Long.toString(d.longValue()) : o.toString();
        return s.length() > LONGEST_TEXT ? s.substring(0, LONGEST_TEXT) : s;
    }

    private static @Nullable DyeColor color(LuaArguments a, int i) {
        if (!a.has(i)) return null;
        DyeColor c = DyeColor.byName(a.getString(i), null);
        if (c == null) throw new LuaApiException(tr("Diese Farbe gibt es nicht: ") + a.getString(i));
        return c;
    }

    // ------------------------------------------------------------------ Kessel, Lohenbrenner, Schalter

    private static void rest() {
        type("create_boiler", FluidTankBlockEntity.class, be -> be.getControllerBE() instanceof FluidTankBlockEntity c && c.boiler != null && c.boiler.isActive(), (be, t) -> {
            FluidTankBlockEntity c = be.getControllerBE();
            BoilerData d = c.boiler;
            int size = d.getMaxHeatLevelForBoilerSize(c.getTotalTankSize()), water = d.getMaxHeatLevelForWaterSupply();
            t.put("boilerLevel", Math.min(d.activeHeat, Math.min(size, water)));
            t.put("passive", d.passiveHeat && d.activeHeat == 0);
            t.put("heat", d.activeHeat);
            t.put("water", water);
            t.put("size", size);
            t.put("engines", d.attachedEngines);
        });
        type("create_burner", BlazeBurnerBlockEntity.class, be -> true, (be, t) -> {
            t.put("fire", lower(be.getHeatLevelFromBlock()));
            t.put("burnTime", be.isCreative() ? -1 : be.getRemainingBurnTime() / 20);
        });
        type("create_threshold", ThresholdSwitchBlockEntity.class, be -> true, (be, t) -> {
            t.put("level", be.currentLevel);
            t.put("minLevel", be.getMinLevel());
            t.put("maxLevel", be.getMaxLevel());
            t.put("onAbove", be.onWhenAbove);
            t.put("offBelow", be.offWhenBelow);
            t.put("active", be.isPowered());
        }).add("setRange", (be, a, b) -> {
            int off = a.getInt(0), on = a.getInt(1);
            if (off >= on) throw new LuaApiException(tr("Der untere Wert muss kleiner sein als der obere"));
            be.offWhenBelow = off;
            be.onWhenAbove = on;
            if (a.has(2)) be.setInverted(a.getBoolean(2));
            be.notifyUpdate();
            return true;
        });
        type("create_lever", AnalogLeverBlockEntity.class, be -> true, (be, t) -> t.put("signal", be.getState()))
                .add("setSignal", (be, a, b) -> {
                    int want = Mth.clamp(a.getInt(0), 0, 15);
                    for (int i = 0; i < 15 && be.getState() != want; i++) be.changeState(be.getState() > want);
                    return be.getState();
                });
    }
}
