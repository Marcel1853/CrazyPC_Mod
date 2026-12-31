package de.marcel1853.crazypc.suit;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Schild-Modul: fängt bis zu fünf Herzen ab und lädt sich nach einer ruhigen Weile wieder auf. */
public final class SuitShield {
    public static final int MAX = 10;
    /** Strom je Schildpunkt und Ruhe nach einem Treffer in Sekunden. */
    static final int POINT_USE = 2000, REST = 5;

    private float points;
    private int rest, sent = -1;

    public float points() {
        return points;
    }

    /** Jede Sekunde. */
    void second(ServerPlayer p) {
        if (!SuitModule.SHIELD.active(p)) points = 0;
        else if (rest > 0) rest--;
        else if (points < MAX && Suit.use(p, POINT_USE)) points = Math.min(MAX, points + 1);
        send(p);
    }

    /** Was an der Rüstung vorbeigeht (Gift, Hunger, Leere), hält auch der Schild nicht auf. */
    static void hit(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        SuitSession s = SuitSession.of(p);
        if (s == null || e.getNewDamage() <= 0 || e.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;
        SuitShield shield = s.shield;
        shield.rest = REST;
        if (shield.points <= 0 || !SuitModule.SHIELD.active(p)) return;
        float take = Math.min(shield.points, e.getNewDamage());
        shield.points -= take;
        e.setNewDamage(e.getNewDamage() - take);
        p.level().playSound(null, p.blockPosition(), shield.points > 0 ? SoundEvents.AMETHYST_BLOCK_HIT : SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.7f, 1.3f);
        shield.send(p);
    }

    /** Für die Anzeige im Visier; 0 = kein Schild. */
    private void send(ServerPlayer p) {
        int now = (int) Math.ceil(points) + (SuitModule.SHIELD.active(p) ? 1 : 0);
        if (now == sent) return;
        sent = now;
        SuitSession.send(p, new SuitPayloads.Shield(now));
    }
}
