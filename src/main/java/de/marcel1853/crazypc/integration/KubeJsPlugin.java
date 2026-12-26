package de.marcel1853.crazypc.integration;

import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingRegistry;

/** Lädt nur KubeJS (über kubejs.plugins.txt) und stellt den Skripten das Objekt {@code CrazyPC} bereit. */
public final class KubeJsPlugin implements KubeJSPlugin {
    @Override
    public void registerBindings(BindingRegistry bindings) {
        bindings.add("CrazyPC", ScriptAccess.INSTANCE);
    }
}
