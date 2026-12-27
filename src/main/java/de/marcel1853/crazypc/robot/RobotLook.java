package de.marcel1853.crazypc.robot;

import de.marcel1853.crazypc.computer.PixelBuffer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Was der Client vom Roboter weiß: Gesicht, Steckplätze und die laufende Bewegung. */
public final class RobotLook {
    public final ItemStack[] gear = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    public String face = "off";
    /** Eigenes Gesicht aus dem Programm. */
    public @Nullable PixelBuffer own;
    /** Steckplatz des Werkzeugs, das gerade arbeitet, sonst −1. */
    int work = -1;
    private RobotFace shown = RobotFace.AUTO;
    private int motion, direction, turn, age = RobotCore.DURATION, blink;

    void motion(int[] m) {
        if (m.length < 4 || m[0] == motion) return;
        motion = m[0];
        direction = m[1];
        turn = m[2];
        age = m[3];
    }

    void face(String name, RobotFace ownFace) {
        face = name;
        if (ownFace.same(shown)) return;
        shown = ownFace;
        own = ownFace.own() ? ownFace.image() : null;
    }

    void tick() {
        if (age < RobotCore.DURATION) age++;
        blink++;
    }

    /** 1 = eben losgefahren, 0 = angekommen. */
    private float rest(float partialTicks) {
        return age >= RobotCore.DURATION ? 0 : Math.max(0, 1 - (age + partialTicks) / RobotCore.DURATION);
    }

    /** Verschiebung entlang einer Achse: So weit ist er noch vom neuen Platz weg. */
    public float offset(Direction.Axis axis, float partialTicks) {
        if (turn != 0) return 0;
        Direction d = Direction.from3DDataValue(direction);
        return d.getAxis() == axis ? -d.getAxisDirection().getStep() * rest(partialTicks) : 0;
    }

    /** Drehung in Grad, die noch fehlt (im Uhrzeigersinn positiv). */
    public float angle(float partialTicks) {
        return -90f * turn * rest(partialTicks);
    }

    /** Ausschlag des Werkzeugs in Grad, solange es arbeitet. */
    public float swing(int side, float partialTicks) {
        return work == side ? 35 * (float) Math.abs(Math.sin((blink + partialTicks) * 0.45)) : 0;
    }

    /** Ab und zu blinzelt er. */
    public boolean blinking() {
        return blink % 90 < 3;
    }
}
