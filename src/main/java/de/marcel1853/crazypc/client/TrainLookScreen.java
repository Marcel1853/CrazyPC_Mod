package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.network.TrainLookPayload;
import de.marcel1853.crazypc.train.RailVehicleItem;
import de.marcel1853.crazypc.train.TrainLook;
import net.minecraft.client.Minecraft;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import de.marcel1853.crazypc.port.KeyEvent;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.InputEvent;
import de.marcel1853.crazypc.port.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/** Auswahl des Aussehens für die Lok oder den Waggon in der Hand. Schneller geht es ohne Fenster: Schleichen + Mausrad. */
public class TrainLookScreen extends de.marcel1853.crazypc.port.PortScreen {
    private static final int COLUMNS = 3, CARD_W = 94, CARD_H = 78, GAP = 6, TOP = 22, BOTTOM = 16;
    private static final int W = COLUMNS * (CARD_W + GAP) + GAP, H = TOP + 2 * (CARD_H + GAP) + BOTTOM;

    private final InteractionHand hand;

    private TrainLookScreen(InteractionHand hand) {
        super(Component.literal(tr("Aussehen wählen")));
        this.hand = hand;
    }

    public static void open(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new TrainLookScreen(hand));
    }

    /** Schleichen + Mausrad mit Lok oder Waggon in der Hand. */
    static void scroll(InputEvent.MouseScrollingEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.isCanceled() || mc.screen != null || mc.player == null || !mc.player.isShiftKeyDown() || e.getScrollDeltaY() == 0) return;
        ItemStack s = mc.player.getMainHandItem();
        if (!(s.getItem() instanceof RailVehicleItem)) return;
        choose(mc.player, InteractionHand.MAIN_HAND, TrainLook.at(TrainLook.of(s).ordinal() + (e.getScrollDeltaY() > 0 ? -1 : 1)));
        e.setCanceled(true);   // die Schnellleiste soll dabei stehen bleiben
    }

    private static void choose(Player p, InteractionHand hand, TrainLook look) {
        ItemStack s = p.getItemInHand(hand);
        if (!(s.getItem() instanceof RailVehicleItem item)) return;
        look.put(s);   // gleich zeigen, der Server zieht nach
        ClientPacketDistributor.sendToServer(new TrainLookPayload(hand == InteractionHand.OFF_HAND, look));
        p.displayClientMessage(look.title(item.wagon()), true);
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private int cardX(int i) {
        return left() + GAP + i % COLUMNS * (CARD_W + GAP);
    }

    private int cardY(int i) {
        return top() + TOP + i / COLUMNS * (CARD_H + GAP);
    }

    private @Nullable TrainLook under(double x, double y) {
        for (TrainLook l : TrainLook.values()) {
            int cx = cardX(l.ordinal()), cy = cardY(l.ordinal());
            if (x >= cx && x < cx + CARD_W && y >= cy && y < cy + CARD_H) return l;
        }
        return null;
    }

    private ItemStack held() {
        return minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getItemInHand(hand);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        ItemStack held = held();
        if (!(held.getItem() instanceof RailVehicleItem item)) {
            onClose();
            return;
        }
        Theme.window(g, left(), top(), W, H);
        g.text(font, title, left() + GAP + 2, top() + 8, Theme.TEXT, false);
        TrainLook now = TrainLook.of(held), hover = under(mouseX, mouseY);
        for (TrainLook l : TrainLook.values()) {
            int x = cardX(l.ordinal()), y = cardY(l.ordinal());
            Theme.card(g, x, y, CARD_W, CARD_H, 3, l == hover ? Theme.PANEL_LIGHT : Theme.PANEL, l == now ? Theme.ACCENT : l == hover ? Theme.VIOLET : Theme.BORDER);
            g.pose().pushMatrix();
            g.pose().translate(x + CARD_W / 2f - 32, y + 1);
            g.pose().scale(4, 4);
            g.item(l.put(new ItemStack(item)), 0, 0);
            g.pose().popMatrix();
            Component name = l.title(item.wagon());
            g.text(font, name, x + (CARD_W - font.width(name)) / 2, y + CARD_H - 12, l == now ? Theme.ACCENT : Theme.TEXT, false);
            g.text(font, String.valueOf(l.ordinal() + 1), x + 5, y + 5, Theme.MUTED, false);
        }
        g.text(font, tr("Schneller: Schleichen + Mausrad wechselt in der Hand"), left() + GAP + 2, top() + H - 13, Theme.MUTED, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        TrainLook l = under(e.x(), e.y());
        return l != null ? pick(l) : super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int n = e.key() - InputConstants.KEY_1;
        if (n >= 0 && n < TrainLook.values().length) return pick(TrainLook.at(n));
        if (minecraft.options.keyInventory.matches(e.key(), 0)) {
            onClose();
            return true;
        }
        return super.keyPressed(e);
    }

    private boolean pick(TrainLook l) {
        if (minecraft.player != null) choose(minecraft.player, hand, l);
        onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
