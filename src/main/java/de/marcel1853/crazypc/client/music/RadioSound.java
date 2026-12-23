package de.marcel1853.crazypc.client.music;

import de.marcel1853.crazypc.core.init.ModSounds;
import de.marcel1853.crazypc.music.Tone;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

/** Ein Lied aus einer eigenen Datei, abgespielt an Radio, Box oder Subwoofer (bass > 0). Läuft unter „Musikblöcke“ (Schallplatten-Lautstärke). */
final class RadioSound extends AbstractSoundInstance implements TickableSoundInstance {
    private final Path file;
    private final long offsetMs;
    private final int bass;
    final Tone tone;
    private final long started = System.currentTimeMillis();

    RadioSound(BlockPos pos, Path file, long offsetMs, int bass, Tone tone) {
        super(ModSounds.RADIO_STREAM.get(), SoundSource.RECORDS, RandomSource.create());
        this.file = file;
        this.offsetMs = offsetMs;
        this.bass = bass;
        this.tone = tone;
        this.x = pos.getX() + 0.5;
        this.y = pos.getY() + 0.5;
        this.z = pos.getZ() + 0.5;
    }

    /** Dasselbe Lied ab der jetzigen Stelle mit anderen Bass- und Höhenreglern (Minecraft puffert Sekunden voraus). */
    RadioSound restarted(BlockPos pos, Tone t) {
        return new RadioSound(pos, file, offsetMs + System.currentTimeMillis() - started, bass, t);
    }

    @Override
    public float getVolume() {
        return tone.gain();
    }

    /** Auch bei Lautstärke 0 starten, damit man später aufdrehen kann. */
    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public boolean isStopped() {
        return false;
    }

    /** Leer: durch TickableSoundInstance fragt Minecraft jeden Tick die Lautstärke ab. */
    @Override
    public void tick() {
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary soundBuffers, Sound sound, boolean looping) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return AudioDecoders.open(file, offsetMs, bass, tone);
            } catch (Exception e) {
                throw new java.util.concurrent.CompletionException(e);
            }
        }, Util.nonCriticalIoPool());
    }
}
