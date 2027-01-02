package de.marcel1853.crazypc.security;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.FileSystem;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.netdev.NetDevice;
import de.marcel1853.crazypc.netdev.NetDeviceKind;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.List;

/** Gerät für Computer, deren Besitzer nur ansehen darf: Es bleiben die Methoden, die etwas auslesen. */
public record ReadOnlyPeripheral(Peripheral of) implements Peripheral {
    private static boolean reads(Object name) {
        return name instanceof String s && s.matches("(get|is|has|list)([A-Z].*)?") && !s.equals("getCode");   // der Code einer Funkbrücke ist geheim
    }

    @Override
    public String getPeripheralType() {
        return of.getPeripheralType();
    }

    @Override
    public @Nullable Object identity() {
        return of.identity();
    }

    @Override
    public List<String> extraTypes() {
        return of.extraTypes();
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable all = of.createMethods(c, side), out = new LuaTable();
        for (Object[] e = all.next(null); e != null; e = all.next(e[0])) if (reads(e[0])) out.set(e[0], e[1]);
        return out;
    }

    /** Das Gerät selbst erfährt nichts vom Computer; nur der Netzwerkspeicher wird schreibgeschützt eingehängt. */
    @Override
    public void attach(Computer c, String side) {
        if (of instanceof NetDevice d && d.kind == NetDeviceKind.STORAGE && c.fileSystem() != null) c.fileSystem().mount(d.networkName(), new ReadMount(d.pool()));
    }

    @Override
    public void detach(Computer c, String side) {
        if (of instanceof NetDevice d && d.kind == NetDeviceKind.STORAGE && c.fileSystem() != null) c.fileSystem().unmount(d.networkName());
    }

    @Override
    public @Nullable String networkName() {
        return of.networkName();
    }

    /** Alles, was schreibt, verweigert schon {@link FileSystem.Mount} selbst. */
    private record ReadMount(FileSystem.Mount of) implements FileSystem.Mount {
        @Override
        public boolean exists(String path) {
            return of.exists(path);
        }

        @Override
        public boolean isDir(String path) {
            return of.isDir(path);
        }

        @Override
        public List<String> list(String path) {
            return of.list(path);
        }

        @Override
        public String read(String path) {
            return of.read(path);
        }

        @Override
        public @Nullable PlayerRef author(String path) {
            return of.author(path);
        }

        @Override
        public long size(String path) {
            return of.size(path);
        }

        @Override
        public boolean isReadOnly() {
            return true;
        }

        @Override
        public @Nullable Path realPath(String path) {
            return of.realPath(path);
        }

        @Override
        public byte @Nullable [] readBytes(String path) {
            return of.readBytes(path);
        }

        @Override
        public long capacity() {
            return of.capacity();
        }
    }
}
