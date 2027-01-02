package de.marcel1853.crazypc.core;

import de.marcel1853.crazypc.block.MonitorTouch;
import de.marcel1853.crazypc.block.RemoteConsoles;
import de.marcel1853.crazypc.block.SubwooferBlockEntity;
import de.marcel1853.crazypc.enet.EnetChunks;
import de.marcel1853.crazypc.enet.EnetNetwork;
import de.marcel1853.crazypc.gps.GpsNetwork;
import de.marcel1853.crazypc.keyboard.KeyboardLink;
import de.marcel1853.crazypc.music.MusicBroadcast;
import de.marcel1853.crazypc.music.MusicPlayer;
import de.marcel1853.crazypc.plan.PlanDownloads;
import de.marcel1853.crazypc.plan.PlanStore;
import de.marcel1853.crazypc.plan.PlanUploads;
import de.marcel1853.crazypc.rail.RailSignal;
import de.marcel1853.crazypc.tablet.TabletBattery;
import de.marcel1853.crazypc.tablet.TabletItem;
import de.marcel1853.crazypc.train.Locomotive;
import de.marcel1853.crazypc.train.StationRail;
import de.marcel1853.crazypc.train.Train;
import de.marcel1853.crazypc.train.TrainControl;
import de.marcel1853.crazypc.world.BlockPeripheral;
import de.marcel1853.crazypc.web.WebRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Vergisst beim Schließen einer Welt alles, was sich Klassen über sie gemerkt haben. Im Einzelspieler läuft das Spiel weiter:
 * Sonst zählen geladene Chunks der alten Welt in der nächsten mit, und die alte Welt bleibt im Arbeitsspeicher.
 */
public final class WorldMemory {
    private WorldMemory() {
    }

    public static void register(IEventBus bus) {
        bus.addListener((ServerStoppedEvent e) -> forget());
    }

    public static void forget() {
        EnetChunks.forgetAll();
        RemoteConsoles.forgetAll();
        KeyboardLink.forgetAll();
        TabletItem.forgetAll();
        TabletBattery.forgetAll();
        MonitorTouch.forgetAll();
        MusicPlayer.forgetAll();
        MusicBroadcast.forgetAll();
        EnetNetwork.forgetAll();
        GpsNetwork.forgetAll();
        SubwooferBlockEntity.forgetAll();
        Locomotive.forgetAll();
        StationRail.forgetAll();
        TrainControl.forgetAll();
        Train.forgetAll();
        RailSignal.forgetAll();
        BlockPeripheral.forgetAll();
        PlanStore.forgetAll();
        WebRules.forgetAll();
        de.marcel1853.crazypc.computer.FileAuthors.forgetAll();
        PlanUploads.forgetAll();
        PlanDownloads.forgetAll();
        de.marcel1853.crazypc.suit.SuitSession.forgetAll();
    }
}
