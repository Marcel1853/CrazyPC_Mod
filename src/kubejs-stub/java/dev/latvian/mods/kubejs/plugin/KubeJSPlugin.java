package dev.latvian.mods.kubejs.plugin;

import dev.latvian.mods.kubejs.script.BindingRegistry;

/** Nur zum Kompilieren: die eine Methode von KubeJS, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public interface KubeJSPlugin {
    default void registerBindings(BindingRegistry bindings) {
    }
}
