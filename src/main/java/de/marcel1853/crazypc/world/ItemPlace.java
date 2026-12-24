package de.marcel1853.crazypc.world;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

/** Gerät mit Inventar, das Computer lesen, füllen und leeren dürfen (nur Server-Thread). */
public interface ItemPlace {
    ResourceHandler<ItemResource> items();
}
