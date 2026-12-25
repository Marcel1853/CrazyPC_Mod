package de.marcel1853.crazypc.phone;

import de.marcel1853.crazypc.core.init.ModTriggers;
import de.marcel1853.crazypc.music.VoiceBridge;
import de.marcel1853.crazypc.station.Numbers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Ein Gespräch zwischen zwei Telefonen: erst klingelt es, dann reden beide über Voice-Chat und als Text. */
final class Call {
    static final int RING_TICKS = 30 * 20, MAX_LINES = 40;

    record Line(int from, String name, String text) {
    }

    final Phone caller, called;
    final List<Line> lines = new ArrayList<>();
    boolean talking;
    private int age;
    private UUID a, b;   // verbundene Stimmen

    Call(Phone caller, Phone called) {
        this.caller = caller;
        this.called = called;
    }

    Phone other(Phone p) {
        return p == caller ? called : caller;
    }

    /** Vom anrufenden Telefon jeden Tick. */
    void tick() {
        age++;
        if (age % 40 == 0 && (!Numbers.alive(called, caller.world()) || !Numbers.connected(caller, called, "phone"))) {
            end(Phone.LOST);
            return;
        }
        if (talking) {
            if (age % 20 == 0) link();   // Voice-Chat kann mitten im Gespräch erlaubt oder gesperrt werden
            return;
        }
        if (age % 40 == 1 || age % 40 == 7 || age % 40 == 13) called.sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f, age % 40 == 7 ? 1.5f : 1.8f);
        if (age % 40 == 1) caller.sound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.25f, 0.9f);
        if (age > RING_TICKS) end(Phone.NO_ANSWER);
    }

    void accept() {
        talking = true;
        a = caller.user();
        b = called.user();
        link();
        if (a != null && b != null && !a.equals(b)) {
            ModTriggers.action(caller.holder(), ModTriggers.CALL);
            ModTriggers.action(called.holder(), ModTriggers.CALL);
        }
        called.sound(SoundEvents.UI_BUTTON_CLICK.value(), 0.4f, 1.4f);
    }

    /** Stimmen verbinden, wenn der Server es beiden erlaubt; sonst bleibt das Schreiben. */
    private void link() {
        if (a == null || b == null) return;
        ServerPlayer p = caller.holder(), q = called.holder();
        if (p != null && q != null && VoiceBridge.allowed(p) && VoiceBridge.allowed(q)) VoiceBridge.connect(a, b);
        else VoiceBridge.hangUp(a, b);
    }

    void say(Phone from, String name, String text) {
        lines.add(new Line(from.number(), name, text));
        if (lines.size() > MAX_LINES) lines.removeFirst();
        Phone to = other(from);
        to.heard(text, name);
        to.sound(SoundEvents.NOTE_BLOCK_HAT.value(), 0.3f, 1.8f);
    }

    void end(int reason) {
        if (a != null && b != null) VoiceBridge.hangUp(a, b);
        a = b = null;
        caller.ended(this, reason);
        called.ended(this, talking || reason == Phone.LOST ? reason : reason == Phone.REFUSED ? Phone.ENDED : Phone.MISSED);
    }
}
