package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.LuaError;

import java.util.ArrayList;
import java.util.List;

/** Leeres, schreibgeschütztes Laufwerk (Computer ohne Speicher). */
public final class EmptyMount implements FileSystem.Mount {
    @Override
    public boolean exists(String path) {
        return path.isEmpty();
    }

    @Override
    public boolean isDir(String path) {
        return path.isEmpty();
    }

    @Override
    public List<String> list(String path) {
        return new ArrayList<>();
    }

    @Override
    public String read(String path) {
        throw new LuaError(tr("Datei nicht gefunden"));
    }

    @Override
    public long size(String path) {
        return 0;
    }

    @Override
    public boolean isReadOnly() {
        return true;
    }
}
