package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.FacingEntityBlock;
import de.marcel1853.crazypc.block.SpeakerBlockEntity;
import de.marcel1853.crazypc.block.SubwooferBlockEntity;
import de.marcel1853.crazypc.box.BoxBlockEntity;
import de.marcel1853.crazypc.box.BoxKind;
import de.marcel1853.crazypc.box.PanelBoxBlock;
import de.marcel1853.crazypc.box.StackBoxBlock;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.core.init.ModTabs;
import de.marcel1853.crazypc.music.BeatMap;
import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.music.PcmSources;
import de.marcel1853.crazypc.music.SoundGroup;
import de.marcel1853.crazypc.music.Tone;
import de.marcel1853.crazypc.music.VoiceBridge;
import it.unimi.dsi.fastutil.floats.FloatConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Boxen: Verbund, eigene Regler, Hörweite, Einbau an jeder Fläche und die Takte für die Membranen. */
final class BoxTests {
    private BoxTests() {
    }

    private static BlockState facing(Block b) {
        return b.defaultBlockState().setValue(FacingEntityBlock.FACING, Direction.SOUTH);
    }

    private static BoxBlockEntity box(GameTestHelper h, BlockPos p) {
        return de.marcel1853.crazypc.gametest.PortTests.be(h, p, BoxBlockEntity.class);
    }

    /** Aneinandergesetzte Boxen werden ein Rechteck, behalten Regler und Namen und zerfallen beim Abbauen wieder. */
    static void verbund(GameTestHelper h) {
        BlockState s = facing(ModBlocks.STAGE_SPEAKER.get());
        BlockPos first = new BlockPos(3, 3, 3);
        h.setBlock(first, s);
        ((SpeakerBlockEntity) box(h, first)).setVolume(40);
        box(h, first).setLabel("Bühne");
        String net = box(h, first).networkName();
        for (int x = 2; x <= 4; x++) for (int y = 2; y <= 3; y++) if (x != 3 || y != 3) h.setBlock(new BlockPos(x, y, 3), s);
        BlockPos origin = new BlockPos(2, 2, 3);   // Front nach Süden: links für den Betrachter ist Westen
        for (int x = 2; x <= 4; x++) {
            for (int y = 2; y <= 3; y++) {
                SpeakerBlockEntity b = (SpeakerBlockEntity) box(h, new BlockPos(x, y, 3));
                h.assertTrue(b.origin() == box(h, origin) && b.members().size() == 6, "Verbund bei " + x + "/" + y + ": " + b.members());
                h.assertTrue(b.own().volume == 40 && b.label().equals("Bühne"), "Regler nicht übernommen bei " + x + "/" + y);
            }
        }
        h.assertTrue(box(h, origin).networkName().equals(net), "Netzwerkname wechselt: " + net + " → " + box(h, origin).networkName());
        h.assertTrue(box(h, origin).range() == BoxKind.STAGE.range(6) && box(h, origin).range() > 48, "Reichweite " + box(h, origin).range());
        BlockState corner = h.getBlockState(origin);
        h.assertTrue(corner.getValue(StackBoxBlock.UP) && corner.getValue(StackBoxBlock.RIGHT) && !corner.getValue(StackBoxBlock.LEFT) && !corner.getValue(StackBoxBlock.DOWN), "Ecke: " + corner);
        // Mitte oben weg: unten bleiben drei nebeneinander, oben zwei einzelne
        h.setBlock(first, Blocks.AIR);
        h.assertTrue(box(h, origin).members().size() == 3, "nach dem Abbau: " + box(h, origin).members());
        h.assertTrue(box(h, new BlockPos(2, 3, 3)).members().size() == 1 && box(h, new BlockPos(4, 3, 3)).members().size() == 1, "oben nicht getrennt");
        // Höchstens 3 Soundbars nebeneinander, andere Blickrichtung verbindet sich nicht
        for (int x = 1; x <= 5; x++) h.setBlock(new BlockPos(x, 2, 5), facing(ModBlocks.SOUNDBAR.get()));
        h.setBlock(new BlockPos(6, 2, 5), ModBlocks.SOUNDBAR.get().defaultBlockState().setValue(FacingEntityBlock.FACING, Direction.NORTH));
        List<Integer> sizes = java.util.stream.IntStream.rangeClosed(1, 6).mapToObj(x -> box(h, new BlockPos(x, 2, 5)).members().size()).toList();
        h.assertTrue(sizes.stream().max(Integer::compare).orElse(0) == 3 && sizes.get(5) == 1, "Soundbars: " + sizes);
        h.succeed();
    }

    /** Einbaulautsprecher hängt an jeder Fläche; andere Boxen öffnen ihr Fenster. */
    static void einbau(GameTestHelper h) {
        BlockPos mid = new BlockPos(3, 2, 3);
        h.setBlock(mid.below(), Blocks.AIR);
        h.setBlock(mid, Blocks.STONE);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        var stand = h.absoluteVec(new net.minecraft.world.phys.Vec3(3, 1, 1));
        p.setPos(stand.x, stand.y, stand.z);
        h.getLevel().getServer().getPlayerList().remove(p);   // siehe DoorTests.build
        for (Direction d : Direction.values()) {
            BlockPos at = h.absolutePos(mid);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(ModItems.PANEL_SPEAKER.get()));
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at).relative(d, 0.5), d, at, false);
            p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
            BlockState s = h.getBlockState(mid.relative(d));
            h.assertTrue(s.is(ModBlocks.PANEL_SPEAKER.get()) && s.getValue(PanelBoxBlock.FACING) == d, d + ": " + s);
            var box = s.getShape(h.getLevel(), at.relative(d)).bounds();
            double gap = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.min(d.getAxis()) : 1 - box.max(d.getAxis());
            h.assertTrue(gap < 0.01, d + " schwebt: " + box);
        }
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        BoxBlockEntity b = box(h, mid.above());
        b.use(p);
        h.assertTrue(p.containerMenu instanceof de.marcel1853.crazypc.station.DeviceMenu, "kein Fenster");
        ((SpeakerBlockEntity) b).action(p, (de.marcel1853.crazypc.station.DeviceMenu) p.containerMenu, 2, "-1");
        h.assertTrue(((SpeakerBlockEntity) b).own().volume == 95, "Regler im Fenster: " + ((SpeakerBlockEntity) b).own().volume);
        p.closeContainer();
        h.succeed();
    }

    /** Beide Subwoofer haben ein Fenster; der Bass bleibt zwischen 0 und 3. */
    static void subwoofer(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        var stand = h.absoluteVec(new net.minecraft.world.phys.Vec3(3, 1, 1));
        p.setPos(stand.x, stand.y, stand.z);
        h.getLevel().getServer().getPlayerList().remove(p);   // siehe DoorTests.build
        int x = 2;
        for (Block b : List.of(ModBlocks.SUBWOOFER.get(), ModBlocks.STAGE_SUBWOOFER.get())) {
            BlockPos at = new BlockPos(x++ * 2 - 2, 2, 3);
            h.setBlock(at, facing(b));
            h.useBlock(at, p);
            h.assertTrue(p.containerMenu instanceof de.marcel1853.crazypc.station.DeviceMenu, "kein Fenster: " + b);
            SubwooferBlockEntity sub = (SubwooferBlockEntity) box(h, at);
            var menu = (de.marcel1853.crazypc.station.DeviceMenu) p.containerMenu;
            for (int i = 0; i < 5; i++) sub.action(p, menu, 2, "+1");
            h.assertTrue(sub.bass() == 3, "Bass hoch: " + sub.bass());
            for (int i = 0; i < 5; i++) sub.action(p, menu, 2, "-1");
            sub.action(p, menu, 1, "Wumms");
            h.assertTrue(sub.bass() == 0 && sub.label().equals("Wumms"), "Bass runter: " + sub.bass() + " " + sub.label());
            p.closeContainer();
        }
        h.succeed();
    }

    /** Jeder Gegenstand liegt in genau einem Kreativ-Tab, und die Listen nennen nichts, was es nicht gibt. */
    static void tabs(GameTestHelper h) {
        var seen = new java.util.HashSet<net.minecraft.world.item.Item>();
        for (String tab : ModTabs.CONTENT.keySet()) {
            var items = ModTabs.items(tab);
            h.assertTrue(items.size() >= ModTabs.CONTENT.get(tab).size(), "unbekannter Gegenstand in " + tab);
            items.forEach(i -> h.assertTrue(seen.add(i.get()), "doppelt: " + i.get()));
        }
        h.assertTrue(seen.size() == ModItems.ITEMS.getEntries().size() - 1, "fehlt in den Tabs: " + seen.size());
        h.succeed();
    }

    /** Zwei Boxen an einem Computer, eine per Programm leiser und mit mehr Bass; die Musik läuft dabei ohne Neustart weiter. */
    static void einzeln(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 3);
        ComputerBlockEntity be = SoundCardTests.rig(h, pos, 9760, PartKind.SOUND_CARD_2);
        h.setBlock(pos.west(), ModBlocks.HORN_SPEAKER.get());
        TestRig.script(h, 9760, """
                check("Regler", function()
                  local box = peripheral.wrap("right")
                  if box.getRange() ~= 48 then box = peripheral.wrap("left") end
                  assert(box.getRange() == 48 and box.getVolume() == 100 and box.getBass() == 50 and box.getTreble() == 50)
                  assert(music.play("lied.wav"))
                  box.setVolume(50) box.setBass(80) box.setTreble(500) box.setLabel("Ecke")
                  sleep(0.2)
                  assert(box.getVolume() == 50 and box.getBass() == 80 and box.getTreble() == 100 and box.getLabel() == "Ecke")
                  assert(music.getState().speakers == 2)
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9760, be);
    }

    /** Klang einer Box = Regler am Computer + eigene Regler + Bauart; läuft das Lied schon, wird nicht neu gestartet. */
    static void klang(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 3);
        ComputerBlockEntity be = SoundCardTests.rig(h, pos, 9761, PartKind.SOUND_CARD_2);
        h.setBlock(pos.west(), ModBlocks.HORN_SPEAKER.get());
        int[] starts = {0};
        SoundGroup[] group = {null};
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        h.runAfterDelay(20, () -> {
            VoiceBridge.set(new VoiceBridge.Impl() {
                public boolean hears(ServerPlayer p) { return true; }

                public boolean start(SoundGroup g, ServerLevel l, List<BlockPos> spots, MusicFiles.Track t, long offsetMs) {
                    starts[0]++;
                    group[0] = g;
                    return true;
                }

                public void stop(SoundGroup g) { }

                public boolean near(ServerLevel l, SoundGroup g, int margin) { return true; }
            });
            try {
                String error = be.getComputer().music.play(MusicFiles.track(TestRig.driveDir(h, 9761).resolve("lied.mp3")), "lied.mp3");
                h.assertTrue(error == null && starts[0] == 1, "spielt nicht: " + error);
                SpeakerBlockEntity left = (SpeakerBlockEntity) box(h, pos.east()), horn = (SpeakerBlockEntity) box(h, pos.west());
                h.assertTrue(out(group[0], horn).range() == 72 && out(group[0], left).range() == 48, "Hörweiten: " + group[0].outs());
                h.assertTrue(out(group[0], horn).tone().bass == 0 && out(group[0], left).tone().bass == 50, "Bauart");
                h.assertTrue(out(group[0], left).tone().sub == 2, "Subwoofer: " + out(group[0], left).tone().sub);
                left.setVolume(50);
                left.setBass(70);
                Tone t = out(group[0], left).tone(), other = out(group[0], horn).tone();
                h.assertTrue(t.volume == 50 && t.bass == 70 && other.volume == 100, "eigene Regler: " + t.volume + " " + t.bass + " " + other.volume);
                ((SubwooferBlockEntity) box(h, pos.above())).setBass(3);
                h.assertTrue(out(group[0], left).tone().sub == 3 && starts[0] == 1, "neu gestartet: " + starts[0]);
                be.getComputer().music.stop();
            } finally {
                VoiceBridge.set(null);
            }
            Tone small = new Tone();
            small.small = true;
            h.assertTrue(small.gain() < 0.8f * new Tone().gain() && Tone.of(small.pack()).small, "Radio nicht leiser");
            h.succeed();
        });
    }

    private static SoundGroup.Out out(SoundGroup g, SpeakerBlockEntity b) {
        return g.outs().stream().filter(o -> o.pos().equals(b.getBlockPos())).findFirst().orElseThrow(() -> new IllegalStateException("Box spielt nicht mit"));
    }

    /** Zwei Bassschläge je Sekunde: genau dort schlägt die Membran aus, ein hoher Dauerton bewegt sie nicht. */
    static void takt(GameTestHelper h) {
        try {
            byte[] map = BeatMap.compute(song(true));
            h.assertTrue(map.length >= 120 && map.length <= 126, "Länge " + map.length);
            for (int beat = 2; beat < 7; beat++) {
                float hit = Math.max(BeatMap.level(map, BeatMap.BASS, beat * 500 + 25), BeatMap.level(map, BeatMap.BASS, beat * 500 + 60)), rest = BeatMap.level(map, BeatMap.BASS, beat * 500 + 400);
                h.assertTrue(hit > 0.6f && rest < 0.25f, "Schlag " + beat + ": " + hit + " / " + rest);
            }
            h.assertTrue(BeatMap.level(map, BeatMap.BASS, 100_000) == 0 && BeatMap.level(map, BeatMap.BASS, -5) == 0, "außerhalb des Lieds");
            float still = BeatMap.level(BeatMap.compute(song(false)), BeatMap.BASS, 2000);
            h.assertTrue(still <= 0.5f, "Dauerton: " + still);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        h.succeed();
    }

    private static PcmSources.Source song(boolean kicks) {
        return new PcmSources.Source() {
            private int i;

            public int channels() { return 1; }

            public float rate() { return 8000; }

            public boolean next(FloatConsumer out) {
                for (int k = 0; k < 800; k++, i++) {
                    double t = i / 8000.0, b = t % 0.5;
                    out.accept((float) (0.2 * Math.sin(2 * Math.PI * 2000 * t) + (kicks && b < 0.1 ? 0.7 * Math.sin(2 * Math.PI * 60 * b) : 0)));
                }
                return i < 32000;
            }

            public void close() { }
        };
    }
}
