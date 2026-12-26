package de.marcel1853.crazypc.client;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.menu.RadioMenu;
import de.marcel1853.crazypc.music.MusicRadioBlockEntity;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import de.marcel1853.crazypc.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Radio-Fenster im CrazyOS-Stil: Anzeige mit Frequenz und Lied, Platz für Platte/Stick, Bedienknöpfe. */
public class RadioScreen extends de.marcel1853.crazypc.port.PortContainerScreen<RadioMenu> {
    private static final int AMBER = 0xFFFFB347, DISPLAY = 0xFF10161C;
    private static final int BTN_Y = 76, BTN_H = 14;
    /** Knöpfe: x, Breite, Menü-Knopfnummer (-1 = Wiedergabe umschalten). */
    private static final int[][] BUTTONS = {{8, 20, RadioMenu.PREV}, {30, 24, -1}, {56, 20, RadioMenu.NEXT},
            {86, 14, RadioMenu.FREQ_DOWN}, {102, 14, RadioMenu.FREQ_UP}, {118, 50, RadioMenu.MODE}};

    public RadioScreen(RadioMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 190);   // Beschriftung „Inventar“ liegt so unter der Knopfreihe
    }

    /** Knopf „PC“ neben der Quelle. */
    private static final int PC_X = 146, PC_W = 22, PC_Y = 55, PC_H = 14;

    private boolean overPc(int rx, int ry) {
        return menu.pcButton() && rx >= PC_X && rx < PC_X + PC_W && ry >= PC_Y && ry < PC_Y + PC_H;
    }

    /** Lautstärkeregler rechts neben „Inventar“. */
    private static final int VOL_X = 118, VOL_W = 50, VOL_Y = 95, VOL_H = 9;
    private boolean dragVolume;
    private final SoundButton sound = new SoundButton();

    private boolean overVolume(int rx, int ry) {
        return rx >= VOL_X - 2 && rx < VOL_X + VOL_W + 2 && ry >= VOL_Y && ry < VOL_Y + VOL_H;
    }

    private void sendVolume(int step) {
        int n = Math.clamp(step, 0, RadioMenu.VOLUME_STEPS);
        if (minecraft.gameMode != null && n != menu.volume() * RadioMenu.VOLUME_STEPS / 100) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, RadioMenu.VOLUME + n);
        }
    }

    private void volumeAt(double mouseX) {
        sendVolume((int) Math.round((mouseX - leftPos - VOL_X) * RadioMenu.VOLUME_STEPS / VOL_W));
    }

    /** Frequenz gibt es nur beim Empfang, Vor/Zurück nur bei eigener Quelle. */
    private boolean shown(int button) {
        return switch (button) {
            case RadioMenu.FREQ_DOWN, RadioMenu.FREQ_UP -> menu.receiving();
            case RadioMenu.PREV, RadioMenu.NEXT -> !menu.receiving();
            default -> true;
        };
    }

    private String titleNow() {
        return minecraft.level != null && minecraft.level.getBlockEntity(menu.pos) instanceof MusicRadioBlockEntity be ? be.shownTitle : "";
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = leftPos, y = topPos;
        Theme.window(g, x, y, imageWidth, imageHeight);
        Theme.card(g, x + 8, y + 20, 160, 30, 3, DISPLAY, Theme.BORDER);   // Anzeige
        if (menu.playing()) g.fill(x + 10, y + 46, x + 166, y + 47, Theme.alpha(AMBER, 0x60));
        Theme.card(g, x + RadioMenu.SLOT_X - 1, y + RadioMenu.SLOT_Y - 1, 18, 18, 3, Theme.SLOT,
                menu.getSlot(0).getItem().isEmpty() ? Theme.BORDER : AMBER);
        int rx = mouseX - x, ry = mouseY - y;
        if (menu.pcButton()) Theme.card(g, x + PC_X, y + PC_Y, PC_W, PC_H, 3, overPc(rx, ry) ? Theme.PANEL_LIGHT : Theme.SLOT, menu.source() == 3 ? AMBER : Theme.BORDER);
        for (int[] b : BUTTONS) {
            if (!shown(b[2])) continue;
            boolean hover = rx >= b[0] && rx < b[0] + b[1] && ry >= BTN_Y && ry < BTN_Y + BTN_H;
            boolean active = b[2] == RadioMenu.MODE && menu.receiving() || b[2] == -1 && menu.wantPlay();
            Theme.card(g, x + b[0], y + BTN_Y, b[1], BTN_H, 3, hover ? Theme.PANEL_LIGHT : Theme.SLOT, active ? AMBER : Theme.BORDER);
        }
        g.fill(x + 8, y + 92, x + imageWidth - 8, y + 93, Theme.BORDER);
        int knob = x + VOL_X + menu.volume() * VOL_W / 100;
        g.fill(x + VOL_X, y + VOL_Y + 3, x + VOL_X + VOL_W, y + VOL_Y + 6, Theme.BORDER);
        g.fill(x + VOL_X, y + VOL_Y + 3, knob, y + VOL_Y + 6, AMBER);
        g.fill(knob - 1, y + VOL_Y, knob + 2, y + VOL_Y + VOL_H, dragVolume || overVolume(rx, ry) ? Theme.TEXT : AMBER);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) Theme.card(g, x + 7 + col * 18, y + 107 + row * 18, 18, 18, 3, Theme.SLOT, Theme.BORDER);
        }
        for (int col = 0; col < 9; col++) Theme.card(g, x + 7 + col * 18, y + 165, 18, 18, 3, Theme.SLOT, Theme.BORDER);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int xm, int ym) {
        g.text(font, title, 8, 7, Theme.TEXT, false);
        String state = menu.playing() ? (menu.receiving() ? tr("empfängt") : tr("spielt")) 
                : menu.wantPlay() && menu.energy() >= 0 && menu.energy() < MusicRadioBlockEntity.USE * 20 ? tr("kein Strom")
                : menu.wantPlay() && menu.source() == 3 && menu.count() > 0 && !menu.receiving() ? tr("lädt …") : tr("still");
        int sw = font.width(state);
        Theme.dot(g, imageWidth - 14 - sw, 10, menu.playing() ? Theme.OK : Theme.MUTED);
        g.text(font, state, imageWidth - 8 - sw, 7, Theme.MUTED, false);
        // Anzeige: Frequenz groß, darunter Lied
        String freq = menu.receiving() ? "FM " + menu.frequency() : tr("Eigene Musik");
        g.text(font, freq, 13, 25, AMBER, false);
        if (menu.energy() >= 0) {   // Strom rechts oben in der Anzeige
            String fe = String.format(de.marcel1853.crazypc.Lang.locale(), "%,d FE", menu.energy());
            g.text(font, fe, 163 - font.width(fe), 25, menu.energy() < MusicRadioBlockEntity.USE * 20 ? Theme.BAD : Theme.MUTED, false);
        }
        if (menu.receiving()) g.text(font, tr("Empfang"), 13 + font.width(freq) + 6, 25, Theme.MUTED, false);
        String t = titleNow();
        if (t.isEmpty()) t = menu.receiving() ? tr("kein Sender auf dieser Frequenz") : "–";
        g.text(font, clip(t, 150), 13, 37, menu.playing() ? Theme.TEXT : Theme.MUTED, false);
        // Quelle neben dem Platz
        String src = menu.receiving() ? tr("Funkempfang") : switch (menu.source()) {
            case 1 -> tr("Schallplatte");
            case 2 -> tr("USB-Stick");
            case 3 -> tr("Musik vom PC");
            default -> tr("Musikordner der Welt");
        };
        g.text(font, clip(src, menu.pcButton() ? 104 : 128), 40, 55, Theme.TEXT, false);
        String info = menu.receiving() ? tr("gesendet von Computern") : menu.source() == 1 ? tr("läuft in Schleife")
                : menu.count() == 0 ? tr("leer (mp3, ogg, wav)") : tr("Lied ") + (menu.index() + 1) + tr(" von ") + menu.count();
        g.text(font, clip(info, menu.pcButton() ? 104 : 128), 40, 65, Theme.MUTED, false);
        if (menu.pcButton()) g.text(font, "PC", PC_X + (PC_W - font.width("PC")) / 2, PC_Y + 3, Theme.TEXT, false);
        String[] labels = {"<<", menu.wantPlay() ? "■" : "▶", ">>", "-", "+", menu.receiving() ? tr("Empfang") : tr("Abspielen")};
        for (int i = 0; i < BUTTONS.length; i++) {
            int[] b = BUTTONS[i];
            if (!shown(b[2])) continue;
            g.text(font, labels[i], b[0] + (b[1] - font.width(labels[i])) / 2, BTN_Y + 3, Theme.TEXT, false);
        }
        g.text(font, playerInventoryTitle, 8, 96, Theme.MUTED, false);
        String vol = tr("Laut ") + menu.volume() + " %";
        g.text(font, vol, VOL_X - 5 - font.width(vol), 96, Theme.MUTED, false);
    }

    private String clip(String s, int width) {
        if (font.width(s) <= width) return s;
        while (!s.isEmpty() && font.width(s + "…") > width) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        int rx = mouseX - leftPos, ry = mouseY - topPos;
        String tip = null;
        if (ry >= BTN_Y && ry < BTN_Y + BTN_H) {
            if (menu.receiving() && rx >= 86 && rx < 116) tip = tr("Frequenz ändern (oder Mausrad über der Anzeige)");
            else if (rx >= 118 && rx < 168) tip = tr("Abspielen: Schallplatte, USB-Stick oder Musikordner. Empfang: spielt mit, was ein Computer auf der Frequenz sendet.");
        }
        if (overVolume(rx, ry)) tip = tr("Lautstärke dieses Radios (ziehen oder Mausrad). Schallplatten sind immer gleich laut.");
        if (overPc(rx, ry)) tip = tr("Lieder von deinem PC: Leg sie in den Ordner crazypc_musik deines Minecraft-Profils. Nur mit Simple Voice Chat.");
        if (tip != null) g.setTooltipForNextFrame(font, font.split(Component.literal(tip), 180), mouseX, mouseY);
        sound.draw(g, font, leftPos + 66, topPos + 94, mouseX, mouseY);
        extractTooltip(g, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (sound.click(e.x(), e.y())) return true;
        int rx = (int) e.x() - leftPos, ry = (int) e.y() - topPos;
        if (ry >= BTN_Y && ry < BTN_Y + BTN_H) {
            for (int[] b : BUTTONS) {
                if (rx < b[0] || rx >= b[0] + b[1] || !shown(b[2])) continue;
                int id = b[2] == -1 ? (menu.wantPlay() ? RadioMenu.STOP : RadioMenu.PLAY) : b[2];
                if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
                return true;
            }
        }
        if (overPc(rx, ry) && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, RadioMenu.PC);
            return true;
        }
        if (overVolume(rx, ry)) {
            dragVolume = true;
            volumeAt(e.x());
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!dragVolume) return super.mouseDragged(e, dx, dy);
        volumeAt(e.x());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragVolume = false;
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        int rx = (int) x - leftPos, ry = (int) y - topPos;
        if (sy != 0 && overVolume(rx, ry)) {
            sendVolume(menu.volume() * RadioMenu.VOLUME_STEPS / 100 + (sy > 0 ? 1 : -1));
            return true;
        }
        if (sy != 0 && menu.receiving() && rx >= 8 && rx < 168 && ry >= 20 && ry < 50 && minecraft.gameMode != null) {
            boolean big = net.minecraft.client.gui.screens.Screen.hasShiftDown();
            int id = sy > 0 ? (big ? RadioMenu.FREQ_UP10 : RadioMenu.FREQ_UP) : (big ? RadioMenu.FREQ_DOWN10 : RadioMenu.FREQ_DOWN);
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            return true;
        }
        return super.mouseScrolled(x, y, sx, sy);
    }
}
