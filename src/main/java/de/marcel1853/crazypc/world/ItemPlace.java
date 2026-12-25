package de.marcel1853.crazypc.world;

import de.marcel1853.crazypc.port.ResourceHandler;
import de.marcel1853.crazypc.port.ItemResource;

/** Gerät mit Inventar, das Computer lesen, füllen und leeren dürfen (nur Server-Thread). */
public interface ItemPlace {
    ResourceHandler<ItemResource> items();
}
