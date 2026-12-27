package de.marcel1853.crazypc.gametest;

import static de.marcel1853.crazypc.gametest.SecurityTests.LOCK;
import static de.marcel1853.crazypc.gametest.SecurityTests.lock;
import static de.marcel1853.crazypc.gametest.SecurityTests.someone;

import de.marcel1853.crazypc.door.KeycardItem;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.SecurityBlockEntity;
import de.marcel1853.crazypc.security.SecurityLevel;
import de.marcel1853.crazypc.security.SecurityMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Sicherheitsblock: Karten und gespeicherte Listen. */
final class SecurityCardTests {
    private SecurityCardTests() {
    }

    /** Gebundene Sicherheitskarte: einstecken gibt Rechte, herausnehmen nimmt sie, beim Abbauen fällt sie heraus. */
    static void karte(GameTestHelper h) {
        PlayerRef me = someone("Ich"), friend = someone("Freund"), listed = someone("Zuschauer");
        SecurityBlockEntity be = lock(h, LOCK, me);
        be.put(listed, SecurityLevel.VIEW);
        h.runAfterDelay(3, () -> {
            h.assertTrue("security_card_unbound".equals(be.insert(card(PlayerRef.NONE, 1))), "ungebunden");
            h.assertTrue("security_card_owner".equals(be.insert(card(me, 1))), "eigene Karte");
            ItemStack two = card(friend, 2);
            h.assertTrue(be.insert(two) == null && two.getCount() == 1 && be.level(friend.id()) == SecurityLevel.USE, "einstecken");
            h.assertTrue("security_card_twice".equals(be.insert(two)) && two.getCount() == 1, "zweite Karte geschluckt");
            h.assertTrue(be.insert(card(listed, 1)) == null && be.level(listed.id()) == SecurityLevel.VIEW, "Stufe überschrieben");
            be.put(friend, SecurityLevel.LISTEN);
            var saved = be.saveWithoutMetadata(h.getLevel().registryAccess()).toString();
            h.assertTrue(saved.split("crazypc:security_card", -1).length == 3, "Karten nicht gespeichert: " + saved);
            NetTests.run(h, "data merge block " + at(h) + " {Since:5L}");   // einmal speichern und laden
            ItemStack back = be.remove(friend.id());
            h.assertTrue(back.is(ModItems.SECURITY_CARD.get()) && KeycardItem.owner(back).is(friend.id()), "Karte nicht zurück: " + back);
            h.assertTrue(be.level(friend.id()) == SecurityLevel.BLOCKED, "darf ohne Karte noch hinein");
            h.assertTrue(be.remove(friend.id()).isEmpty(), "Karte verdoppelt");
            // im Fenster ins Fach legen
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(LOCK)));
            be.setOwner(PlayerRef.of(p));
            p.getInventory().setItem(9, back);
            SecurityMenu menu = new SecurityMenu(1, p.getInventory(), h.absolutePos(LOCK), p);
            menu.quickMoveStack(p, 1);
            menu.takeCard();
            h.assertTrue(be.entry(friend.id()) != null && be.entry(friend.id()).card().isPresent() && p.getInventory().getItem(9).isEmpty(), "Fach nimmt die Karte nicht");
            p.getInventory().setItem(9, card(friend, 1));
            menu.quickMoveStack(p, 1);
            menu.takeCard();
            h.assertTrue(p.getInventory().countItem(ModItems.SECURITY_CARD.get()) == 1 && !menu.getSlot(0).hasItem(), "Unpassende Karte verschwunden");
            h.getLevel().getServer().getPlayerList().remove(p);
            h.getLevel().destroyBlock(h.absolutePos(LOCK), false);
            h.assertItemEntityCountIs(ModItems.SECURITY_CARD.get(), LOCK, 2, 2);
            h.succeed();
        });
    }

    private static ItemStack card(PlayerRef p, int count) {
        ItemStack s = new ItemStack(ModItems.SECURITY_CARD.get(), count);
        if (!p.isNone()) s.set(ModComponents.CARD_OWNER.get(), p);
        return s;
    }

    private static String at(GameTestHelper h) {
        BlockPos p = h.absolutePos(LOCK);
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }

    /** Sicherheitsblöcke aus 0.0.3: erlaubt = Bedienen, gesperrt = Gesperrt, alle anderen durften Sendungen hören. */
    static void alterBlock(GameTestHelper h) {
        PlayerRef friend = someone("Freund"), other = someone("Fremder"), third = someone("Dritter");
        SecurityBlockEntity be = lock(h, LOCK, someone("Ich"));
        be.put(friend, SecurityLevel.VIEW);
        be.put(other, SecurityLevel.VIEW);
        String at = at(h);
        h.runAfterDelay(3, () -> {
            h.assertTrue(be.level(friend.id()) == SecurityLevel.VIEW && be.level(third.id()) == SecurityLevel.BLOCKED, "neu");
            NetTests.run(h, "data remove block " + at + " Players[0].level");
            NetTests.run(h, "data remove block " + at + " Others");
            h.assertTrue(be.level(friend.id()) == SecurityLevel.BLOCKED && be.level(other.id()) == SecurityLevel.VIEW && be.level(third.id()) == SecurityLevel.LISTEN, "alt, gesperrt");
            be.put(friend, SecurityLevel.USE);
            NetTests.run(h, "data remove block " + at + " Players[0].level");
            h.assertTrue(be.level(friend.id()) == SecurityLevel.USE, "alt, erlaubt");
            h.succeed();
        });
    }
}
