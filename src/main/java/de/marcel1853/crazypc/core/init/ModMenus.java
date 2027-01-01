package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.menu.ComputerMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    private ModMenus() {
    }

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CrazyPC.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<ComputerMenu>> COMPUTER =
            MENUS.register("computer", () -> IMenuTypeExtension.create(ComputerMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.menu.AmbientGeneratorMenu>> AMBIENT_GENERATOR =
            MENUS.register("ambient_generator", () -> IMenuTypeExtension.create(de.marcel1853.crazypc.menu.AmbientGeneratorMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.menu.GeneratorMenu>> GENERATOR =
            MENUS.register("generator", () -> IMenuTypeExtension.create(de.marcel1853.crazypc.menu.GeneratorMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.machine.MachineMenu>> MACHINE =
            MENUS.register("machine", () -> IMenuTypeExtension.create(de.marcel1853.crazypc.machine.MachineMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.smelter.SmelterMenu>> SMELTER =
            MENUS.register("smelter", () -> IMenuTypeExtension.create(de.marcel1853.crazypc.smelter.SmelterMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.menu.ServerConsoleMenu>> SERVER_CONSOLE =
            MENUS.register("server_console", () -> IMenuTypeExtension.create(de.marcel1853.crazypc.menu.ServerConsoleMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.menu.StorageMenu>> STORAGE =
            MENUS.register("storage", () -> IMenuTypeExtension.create(de.marcel1853.crazypc.menu.StorageMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.menu.RadioMenu>> RADIO =
            MENUS.register("music_radio", () -> IMenuTypeExtension.create(de.marcel1853.crazypc.menu.RadioMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.netdev.NetDeviceMenu>> NET_DEVICE =
            MENUS.register("net_device", () -> IMenuTypeExtension.create(de.marcel1853.crazypc.netdev.NetDeviceMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.menu.ChunkAnchorMenu>> CHUNK_ANCHOR =
            MENUS.register("chunk_anchor", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.menu.ChunkAnchorMenu(id, inv)));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.enet.RadioStatusMenu>> RADIO_STATUS =
            MENUS.register("radio_status", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.enet.RadioStatusMenu(id, inv)));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.menu.CoolingMenu>> COOLING =
            MENUS.register("cooling", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.menu.CoolingMenu(id, inv)));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.enet.EnderMenu>> ENDER =
            MENUS.register("ender_transmitter", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.enet.EnderMenu(id, inv)));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.security.SecurityMenu>> SECURITY =
            MENUS.register("security_block", () -> IMenuTypeExtension.create(de.marcel1853.crazypc.security.SecurityMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.expansion.ExpansionMenu>> EXPANSION =
            MENUS.register("expansion_unit", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.expansion.ExpansionMenu(id, inv)));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.robot.RobotMenu>> ROBOT =
            MENUS.register("robot", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.robot.RobotMenu(id, inv)));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.train.LocoMenu>> LOCOMOTIVE =
            MENUS.register("locomotive", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.train.LocoMenu(id, inv)));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.station.LockerMenu>> LOCKER =
            MENUS.register("player_locker", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.station.LockerMenu(id, inv)));
    /** Einfache Gerätefenster: Chat-Gerät, Sensor-Station, Stromzähler, Rechen-Beschleuniger. */
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.station.DeviceMenu>> DEVICE =
            MENUS.register("device", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.station.DeviceMenu(id, inv)));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.print.PrinterMenu>> PRINTER =
            MENUS.register("printer", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.print.PrinterMenu(id, inv)));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.phone.PhoneMenu>> PHONE =
            MENUS.register("phone", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.phone.PhoneMenu(id, inv)));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.door.DoorMenu>> DOOR =
            MENUS.register("door_lock", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.door.DoorMenu(id, inv)));
    public static final DeferredHolder<MenuType<?>, MenuType<de.marcel1853.crazypc.conduit.ConduitMenu>> CONDUIT =
            MENUS.register("conduit", () -> IMenuTypeExtension.create((id, inv, buf) -> new de.marcel1853.crazypc.conduit.ConduitMenu(id, inv)));
}
