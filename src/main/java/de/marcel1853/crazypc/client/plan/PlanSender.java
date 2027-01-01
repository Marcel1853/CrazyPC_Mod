package de.marcel1853.crazypc.client.plan;

import de.marcel1853.crazypc.network.PlanDataPayload;
import de.marcel1853.crazypc.plan.PlanUploads;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

/** Schickt einen Bauplan zum Server, ein Stück je Tick. */
public final class PlanSender {
    private byte @Nullable [] data;
    private int index;
    private @Nullable Runnable done;

    public void start(byte[] file, Runnable whenDone) {
        data = file;
        index = 0;
        done = whenDone;
    }

    public boolean busy() {
        return data != null;
    }

    /** Fortschritt 0 bis 1. */
    public double progress() {
        return data == null ? 0 : Math.min(1, index * (double) PlanUploads.CHUNK / data.length);
    }

    public void tick() {
        if (data == null) return;
        int from = index * PlanUploads.CHUNK, to = Math.min(data.length, from + PlanUploads.CHUNK);
        ClientPacketDistributor.sendToServer(new PlanDataPayload(index++, Arrays.copyOfRange(data, from, to)));
        if (to < data.length) return;
        data = null;
        done.run();
    }
}
