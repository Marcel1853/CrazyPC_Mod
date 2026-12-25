"""Macht aus dem Java-Code der 26.3-Fassung Code für Minecraft 1.21.1: neue Klassennamen werden zu den alten, fehlende Klassen
kommen aus dem Paket port. Mehrfaches Ausführen schadet nicht. Aufruf nach jedem Zusammenführen: python3 tools/port/umschreiben.py"""
import glob, re

P = "de.marcel1853.crazypc.port."
# Klassen, die 1.21.1 nicht kennt und die das Paket port nachbildet
SHIM = """net.minecraft.client.gui.GuiGraphicsExtractor net.minecraft.client.input.CharacterEvent net.minecraft.client.input.KeyEvent
net.minecraft.client.input.MouseButtonEvent net.minecraft.world.level.storage.ValueInput net.minecraft.world.level.storage.ValueOutput
net.neoforged.neoforge.transfer.energy.EnergyHandler net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil
net.neoforged.neoforge.transfer.energy.InfiniteEnergyHandler net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler
net.neoforged.neoforge.transfer.fluid.FluidResource net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler
net.neoforged.neoforge.transfer.fluid.FluidUtil net.neoforged.neoforge.transfer.item.ItemResource
net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper net.neoforged.neoforge.transfer.item.VanillaContainerWrapper
net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper net.neoforged.neoforge.transfer.ResourceHandler
net.neoforged.neoforge.transfer.ResourceHandlerUtil net.neoforged.neoforge.transfer.transaction.SnapshotJournal
net.neoforged.neoforge.transfer.transaction.Transaction net.neoforged.neoforge.transfer.transaction.TransactionContext
net.neoforged.neoforge.capabilities.Capabilities net.neoforged.neoforge.client.network.ClientPacketDistributor
net.minecraft.world.item.ItemStackTemplate net.minecraft.world.level.redstone.Orientation
net.minecraft.world.entity.InsideBlockEffectApplier net.minecraft.world.item.component.TooltipDisplay net.minecraft.world.ContainerHelper
net.minecraft.core.component.DataComponentGetter net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener""".split()
MODEL = """com.mojang.math.Quadrant net.minecraft.client.renderer.block.dispatch.BlockStateModel net.minecraft.client.renderer.block.dispatch.BlockStateModelPart
net.minecraft.client.renderer.block.dispatch.Variant net.minecraft.client.resources.model.ModelBaker net.minecraft.client.resources.model.SimpleModelWrapper
net.minecraft.client.resources.model.sprite.Material net.minecraft.client.resources.model.geometry.QuadCollection
net.neoforged.neoforge.client.model.DynamicBlockStateModel net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel
net.minecraft.client.renderer.SubmitNodeCollector net.minecraft.client.renderer.blockentity.BlockEntityRenderer""".split()
RENAME = {
    "net.minecraft.client.renderer.block.dispatch.ModelState": "net.minecraft.client.resources.model.ModelState",
    "net.minecraft.client.renderer.rendertype.RenderTypes": "net.minecraft.client.renderer.RenderType",
    "net.minecraft.util.LightCoordsUtil": "net.minecraft.client.renderer.LightTexture",
    "net.minecraft.resources.Identifier": "net.minecraft.resources.ResourceLocation",
    "net.minecraft.util.Util": "net.minecraft.Util",
    "net.minecraft.util.TriState": "net.neoforged.neoforge.common.util.TriState",
    "net.minecraft.world.level.gamerules.GameRules": "net.minecraft.world.level.GameRules",
    "net.minecraft.world.inventory.ContainerInput": "net.minecraft.world.inventory.ClickType",
    "net.minecraft.world.entity.vehicle.boat.": "net.minecraft.world.entity.vehicle.",
    "net.minecraft.world.entity.vehicle.minecart.": "net.minecraft.world.entity.vehicle.",
    "net.minecraft.advancements.triggers.": "net.minecraft.advancements.critereon.",
    "net.neoforged.neoforge.model.data.": "net.neoforged.neoforge.client.model.data.",
    "net.minecraft.client.renderer.block.BlockAndTintGetter": "net.minecraft.world.level.BlockAndTintGetter",
    "net.minecraft.world.level.ScheduledTickAccess": "net.minecraft.world.level.LevelAccessor",
    "net.minecraft.advancements.critereon.CriterionTrigger": "net.minecraft.advancements.CriterionTrigger",
    "net.neoforged.neoforge.event.AddServerReloadListenersEvent": "net.neoforged.neoforge.event.AddReloadListenerEvent",
    "net.neoforged.neoforge.event.level.block.BreakBlockEvent": "net.neoforged.neoforge.event.level.BlockEvent",
    "net.minecraft.client.resources.model.geometry.BakedQuad": "net.minecraft.client.renderer.block.model.BakedQuad",
}
WORDS = [(r"\bIdentifier\b", "ResourceLocation"), (r"\bContainerInput\b", "ClickType"),
         (r"\b((?:[A-Za-z]+\.)?(?:level|l|world|server\(\)|level\(\)|getLevel\(\)))\.getCapability\((?:[a-z.]+\.)?Capabilities\.", r"Capabilities.find(\1, Capabilities.")]

# Grundklassen mit den neuen Methoden
BASE = {"BlockEntity": "PortBlockEntity", "BaseContainerBlockEntity": "PortContainerBlockEntity", "BaseEntityBlock": "PortEntityBlock",
        "Block": "PortBlock", "Item": "PortItem", "BaseRailBlock": "PortRailBlock", "RotatedPillarBlock": "PortPillarBlock",
        "AbstractContainerMenu": "PortMenu", "Screen": "PortScreen", "AbstractContainerScreen": "PortContainerScreen"}
WORDS += [(r"(class \w+(?:<[^{]*?>)? extends )(%s)\b" % "|".join(BASE), lambda m: m[1] + P + BASE[m[2]]),
          (r"\bScheduledTickAccess\b", "LevelAccessor"), (r"\bInteractionResult\.TRY_WITH_EMPTY_HAND", P + "PortBlock.TRY_WITH_EMPTY_HAND"),
          (r"\bInteractionResult\.SUCCESS_SERVER", "InteractionResult.SUCCESS"), (r"\buseItemOn\(", "portUseItemOn("),
          (r"InteractionResult use\(Level", "InteractionResult portUse(Level"), (r"super\.use\(level", "super.portUse(level"),
          (r"event\.registerBlockEntity\(Capabilities\.", "Capabilities.register(event, Capabilities."),
          (r"\.gui\.setScreen\(", ".setScreen("), (r"\.gui\.screen\(\)", ".screen"),
          (r"DefaultedRegistry", "DefaultedRegistry"), (r"(BuiltInRegistries\.[A-Z_]+)\.getValue\(", r"\1.get(")]

# Umbenannte oder anders aufgebaute Methoden
WORDS += [(r"\.identifier\(\)", ".location()"), (r"\bnew BlockEntityType<>\(", P + "PortUtil.blockEntity("),
          (r"DeferredRegister\.createBlocks\(", "new " + P + "PortBlocks("), (r"DeferredRegister\.createItems\(", "new " + P + "PortItems("),
          (r"DeferredRegister\.Blocks BLOCKS", P + "PortBlocks BLOCKS"), (r"DeferredRegister\.Items ITEMS", P + "PortItems ITEMS"),
          (r"(updateNeighborsAt(?:ExceptFromFacing)?\(.*), null\);", r"\1);"), (r"getOverworldClockTime\(\)", "getDayTime()"),
          (r"isBrightOutside\(\)", "isDay()"), (r"ChunkPos\.containing\(", "new ChunkPos("), (r"preventsBlockDrops\(\)", "hasInfiniteMaterials()"),
          (r"net\.minecraft\.world\.level\.redstone\.@Nullable Orientation", "de.marcel1853.crazypc.port.@Nullable Orientation"),
          (r"getApproximateNearest\(", "getNearest("), (r"\b(\w+)\.getUnitVec3\(\)", P + r"PortUtil.vector(\1)"),
          (r"\b(\w+)\.getCurrentBlockPosOrRailBelow\(\)", P + r"PortUtil.railPos(\1)"),
          (r"\.handleExtraItemsCreatedOnUse\(", ".getInventory().placeItemBackInInventory("), (r", net\.minecraft\.util\.Prediction\.SERVER_ONLY\)", ")"),
          (r"DyeColor\.VALUES\b", "DyeColor.values()"), (r"nonEmptyItemCopyStream\(", "nonEmptyStream("),
          (r"isWithinBlockInteractionRange\(", "canInteractWithBlock("), (r"\.getMinY\(\)", ".getMinBuildHeight()"),
          (r"\.getMaxY\(\)", ".getMaxBuildHeight() - 1"), (r"entityTags\(\)", "getTags()"), (r"\.noCollision\(\)", ".noCollission()"),
          (r"\.requires\(Commands\.hasPermission\((Commands\.\w+)\)\)", r".requires(s -> s.hasPermission(\1))"),
          (r"getGameProfile\(\)\.name\(\)", "getGameProfile().getName()"), (r"getGameProfile\(\)\.id\(\)", "getGameProfile().getId()"),
          (r"\.permissions\(\)\.hasPermission\(Permissions\.COMMANDS_GAMEMASTER\)", ".hasPermissions(2)"), (r"import net\.minecraft\.server\.permissions\.Permissions;\n", ""),
          (r"\(BreakBlockEvent ", "(BlockEvent.BreakEvent "), (r"\bAddServerReloadListenersEvent\b", "AddReloadListenerEvent"),
          (r"event\.addListener\(ResourceLocation\.fromNamespaceAndPath\([^()]*\), ", "event.addListener("),
          (r"new HoverEvent\.ShowText\(", "new HoverEvent(HoverEvent.Action.SHOW_TEXT, "), (r"\.getGameRules\(\)\.get\(GameRules\.", ".getGameRules().getBoolean(GameRules.RULE_"),
          (r"RULE_MOB_GRIEFING", "RULE_MOBGRIEFING"), (r"RULE_ENTITY_DROPS", "RULE_DOENTITYDROPS"),
          (r"Items\.DYE\.pick\(", "net.minecraft.world.item.DyeItem.byColor("), (r"\br\.playToClient\((.*)\);", P + r"ClientPayloads.playToClient(r, \1);"),
          (r"\b(tag)\.store\((\"\w+\"), (\w+\.CODEC), ops,", P + r"PortUtil.store(\1, \2, \3, ops,"),
          (r"\.enchantable\(\d+\)", ""), (r"import net\.minecraft\.world\.entity\.vehicle\.AbstractBoat;\n", ""), (r"Registries\.FEATURE\b", "Registries.CONFIGURED_FEATURE")]

# Anzeige
WORDS += [(r"\bRenderTypes\.", "RenderType."), (r"\bLightCoordsUtil\.", "LightTexture."), (r"extends BlockEntityRenderState\b", "extends BlockEntityRenderer.State"),
          (r"import net\.minecraft\.client\.renderer\.(blockentity\.state\.BlockEntityRenderState|feature\.ModelFeatureRenderer|state\.level\.CameraRenderState);\n", ""),
          (r"ModelFeatureRenderer\.@Nullable CrumblingOverlay", "@Nullable Object"), (r"\bCameraRenderState camera", "@Nullable Object camera"),
          (r"\.rotateDegrees\((Axis\.\w+), (.*)\);", r".mulPose(\1.rotationDegrees(\2));"), (r"context\.font\(\)", "context.getFont()"),
          (r"\bimg\.setPixel\(", P + "PortUtilClient.setPixel(img, "), (r"new DynamicTexture\(\(\) -> [^,]*, ", "new DynamicTexture("),
          (r"new FontDescription\.Resource\((ResourceLocation\.\w+\([^)]*\))\)", r"\1"), (r"import net\.minecraft\.network\.chat\.FontDescription;\n", ""),
          (r"\n *minecraft\.onTextInputFocusChange\(.*", ""), (r"\b(?:minecraft|mc|Minecraft\.getInstance\(\))\.has(Shift|Control|Alt)Down\(\)", r"net.minecraft.client.gui.screens.Screen.has\1Down()"),
          (r"\b(f|input)\.keyPressed\(e\)", r"\1.keyPressed(e.key(), e.scancode(), e.modifiers())"), (r"\bf\.mouseClicked\(e, doubleClick\)", "f.mouseClicked(e.x(), e.y(), e.button())"),
          (r"\bf\.extractRenderState\(g,", "f.render(g.real,"), (r"InputConstants\.MOUSE_BUTTON_4", "3"), (r"InputConstants\.KEY_LGUI", "InputConstants.KEY_LWIN"),
          (r"InputConstants\.KEY_RGUI", "InputConstants.KEY_RWIN"), (r"int gui = minecraft\.getWindow\(\)\.getGuiScale\(\)", "int gui = (int) minecraft.getWindow().getGuiScale()")]

# Vor 1.21.2 muss die auslösende Stelle angegeben sein
WORDS += [(r"\.neighborChanged\((\w+|[\w.]+\([^()]*\)), ([^;]*?), null\)", r".neighborChanged(\1, \2, \1)")]

# Kartenfarben: Rot und Blau sind in 1.21.1 vertauscht
WORDS += [(r"(?<![\w.])MapColor\.getColorFromPackedId\(", P + "PortUtil.mapColor(")]

# Tasten kommen in 1.21.1 schon als GLFW-Codes, die Umrechnungstabelle entfällt
WORDS += [(r"/\*\*\n \* Minecraft 26\.3 liefert Tasten als SDL(?:.|\n)*?\*/", "/** Tasten für die Computer (GLFW-Codes wie keys.* in Lua); 1.21.1 liefert sie schon so. */"),
          (r"    private static final int\[\] TABLE = new int\[256\];(?:.|\n)*?(?=    /\*\* GLFW-Code)", ""),
          (r"return key >= 0 && key < TABLE\.length \? TABLE\[key\] : -1;", "return key;")]

# Spieltests
T = "de.marcel1853.crazypc.gametest.PortTests."
TESTS = [(r"@EventBusSubscriber\(modid = CrazyPC\.MODID\)", "@EventBusSubscriber(modid = CrazyPC.MODID, bus = EventBusSubscriber.Bus.MOD)"), (r"\b(gameMode|full)\.portUseItemOn\(", r"\1.useItemOn("), (r"\bh\.getBlockEntity\((?!h\))", T + "be(h, "), (r"\.get(Int|String|Boolean)Or\((\"\w+\"), [^()]*?\)", r".get\1(\2)"), (r"\bEntityTypes\b", "EntityType"), (r"\bRedstoneWireBlock\b", "RedStoneWireBlock"),
          (r"\.recipeAccess\(\)", ".getRecipeManager()"), (r"\bCriteriaTriggers;", "CriteriaTriggers;"), (r"critereon\.CriteriaTriggers", "CriteriaTriggers"), (r"getStructureTemplateManager\(", "getStructureManager("),
          (r"level\.new ChunkPos\(", "level.ChunkPos("), (r"= net\.minecraft\.world\.level\.ChunkPos\(", "= new net.minecraft.world.level.ChunkPos("),(r"static void register\(RegisterEvent event\) \{\n( *)event\.register\(Registries\.TEST_FUNCTION, r -> \{", r"static void register(RegisterGameTestsEvent event) {\n\1PortTests.register(event, r -> {"),
          (r"import net\.neoforged\.neoforge\.registries\.RegisterEvent;(?=(?:.|\n)*RegisterGameTestsEvent)", "import net.neoforged.neoforge.event.RegisterGameTestsEvent;"),
          (r"\bh\.assertionException\((?:net\.minecraft\.network\.chat\.)?Component\.literal\(((?:[^()]|\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\))*)\)\)", r"new net.minecraft.gametest.framework.GameTestAssertException(\1)")]


def end(s, i):
    """Stelle der Klammer, die zu der öffnenden vor i gehört."""
    d = 1
    while d:
        d += {"(": 1, ")": -1}.get(s[i], 0)
        i += 1
    return i - 1


def fields(s):
    """Zahl der Angaben auf oberster Ebene."""
    d = n = 0
    for c in s:
        d += {"(": 1, "[": 1, "{": 1, ")": -1, "]": -1, "}": -1}.get(c, 0)
        n += c == "," and d == 0
    return n + 1


def calls(s):
    """Aufrufe, bei denen sich die Zahl der Angaben unterscheidet."""
    while (i := s.find(".sendOverlayMessage(")) >= 0:
        a = i + len(".sendOverlayMessage(")
        e = end(s, a)
        s = s[:i] + ".displayClientMessage(" + s[a:e] + ", true" + s[e:]
    for m in reversed(list(re.finditer(r"(?<![\w.])StreamCodec\.composite\(", s))):
        if fields(re.sub(r"<[^<>()]*>", "", s[m.end():end(s, m.end())])) > 13:
            s = s[:m.start()] + P + "PortCodecs" + s[m.start() + len("StreamCodec"):]
    return s


for f in glob.glob("src/**/*.java", recursive=True):
    if "/crazypc/port/" in f or f.endswith("PortTests.java"):
        continue
    s = old = open(f, encoding="utf-8").read()
    for c in SHIM:
        s = re.sub(re.escape(c) + r"\b(?!\.EnergyStorage)", P + c.rsplit(".", 1)[1], s)
    for c in MODEL:
        s = re.sub(re.escape(c) + r"\b", P + "model." + c.rsplit(".", 1)[1], s)
    for a, b in RENAME.items():
        s = re.sub(re.escape(a) + (r"\b" if a[-1] != "." else ""), b, s)
    for a, b in WORDS + (TESTS if "/gametest/" in f else []):
        s = re.sub(a, b, s)
    s = calls(s)
    if s != old:
        open(f, "w", encoding="utf-8").write(s)
