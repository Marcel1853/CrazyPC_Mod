package de.marcel1853.crazypc.client.suit;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.suit.Suit;
import de.marcel1853.crazypc.suit.SuitActionPayload;
import de.marcel1853.crazypc.suit.SuitItem;
import de.marcel1853.crazypc.suit.SuitModule;
import de.marcel1853.crazypc.suit.SuitPayloads;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import com.mojang.blaze3d.platform.InputConstants;

/** Meldet Anzeige und Tasten der Technik-Rüstung an. */
public final class SuitClient {
    private static final KeyMapping.Category KEYS = new KeyMapping.Category(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "suit"));
    private static final KeyMapping VISOR = new KeyMapping("key.crazypc.suit_visor", KeyConflictContext.IN_GAME, InputConstants.Type.KEYBOARD, InputConstants.KEY_H, KEYS);

    private static final KeyMapping PROGRAM = free("suit_program");
    /** Freie Tasten für eigene Programme; ab Werk ohne Belegung, damit nichts mit anderen Tasten kollidiert. */
    private static final KeyMapping[] FREE = new KeyMapping[SuitActionPayload.KEYS];
    private static final boolean[] DOWN = new boolean[SuitActionPayload.KEYS];

    /** Module zum Umschalten; der Erz-Sensor sucht einmal, die Lager-Verbindung öffnet das Lager. */
    private static final SuitModule[] SWITCHED = {SuitModule.SCANNER, SuitModule.NIGHT, SuitModule.MAGNET, SuitModule.SPEED, SuitModule.JUMP, SuitModule.LOCKER};
    private static final KeyMapping[] MODULES = new KeyMapping[SWITCHED.length];

    static {
        for (int i = 0; i < MODULES.length; i++) MODULES[i] = free("suit_" + SWITCHED[i].id);
        for (int i = 0; i < FREE.length; i++) FREE[i] = free("suit_key_" + (i + 1));
    }

    private static KeyMapping free(String name) {
        return new KeyMapping("key.crazypc." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEYS);
    }

    private static void send(int action, int value) {
        if (Minecraft.getInstance().getConnection() != null) ClientPacketDistributor.sendToServer(new SuitActionPayload(action, value));
    }

    private SuitClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(SuitClient::addLayers);
        modBus.addListener((RegisterRenderStateModifiersEvent e) -> e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState s) {
                s.setRenderData(SuitLayer.OPEN, VisorMotion.open(avatar, s.partialTick));
                if (avatar.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SuitItem i && i.screen) s.setRenderData(SuitLayer.FACE, SuitFaces.texture(avatar.getId(), s.ageInTicks));
            }
        }));
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.registerCategory(KEYS);
            e.register(VISOR);
            e.register(PROGRAM);
            for (KeyMapping k : MODULES) e.register(k);
            for (KeyMapping k : FREE) e.register(k);
        });
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerBelowAll(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "suit"), SuitHud::draw));
        modBus.addListener((RegisterClientPayloadHandlersEvent e) -> {
            e.register(SuitPayloads.Face.TYPE, (p, ctx) -> SuitFaces.set(p.player(), p.face()));
            e.register(SuitPayloads.Hud.TYPE, (p, ctx) -> SuitHud.set(p));
            e.register(SuitPayloads.Shield.TYPE, (p, ctx) -> SuitHud.shield = p.points());
            e.register(SuitPayloads.Ores.TYPE, (p, ctx) -> SuitSense.found(p));
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre e) -> {
            if (SuitHud.hides(e.getName())) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            SuitFaces.clear();
            SuitHud.reset();
            SuitSense.reset();
        });
        NeoForge.EVENT_BUS.addListener((RenderArmEvent e) -> {
            var p = Minecraft.getInstance().player;
            if (p != null && Suit.isChest(p.getItemBySlot(EquipmentSlot.CHEST)))
                SuitLayer.arm(e.getPoseStack(), e.getSubmitNodeCollector(), e.getArm() == HumanoidArm.RIGHT, e.getLightCoords(), Suit.powered(p));
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            var p = Minecraft.getInstance().player;
            boolean wears = p != null && Suit.worn(p) > 0;
            while (VISOR.consumeClick()) if (wears) send(SuitActionPayload.VISOR, 0);
            while (PROGRAM.consumeClick()) if (wears) send(SuitActionPayload.PROGRAM, 0);
            for (int i = 0; i < MODULES.length; i++) while (MODULES[i].consumeClick()) if (wears) send(SuitActionPayload.MODULE, SWITCHED[i].ordinal());
            if (wears) SuitSense.tick(p);
            for (int i = 0; i < FREE.length; i++) {
                boolean down = wears && FREE[i].isDown();
                if (down != DOWN[i]) send(SuitActionPayload.KEY, down ? i + 1 : -i - 1);
                DOWN[i] = down;
            }
        });
    }

    /** An alles, was wie ein Mensch gebaut ist: Spieler, Rüstungsständer, Zombies … */
    private static void addLayers(EntityRenderersEvent.AddLayers e) {
        SuitMesh.reset();
        for (EntityType<?> t : e.getEntityTypes()) add(e.getRenderer(t));
        for (var skin : e.getSkins()) {
            add(e.getPlayerRenderer(skin));
            add(e.getMannequinRenderer(skin));
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(EntityRenderer<?, ?> r) {
        if (r instanceof LivingEntityRenderer l && l.getModel() instanceof HumanoidModel) l.addLayer(new SuitLayer(l));
    }
}
