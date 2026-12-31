package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import java.util.Map;

/** Technik-Rüstung: Werte und Akku. Der Akku sitzt in der Brustplatte und versorgt alle Teile. */
public final class Suit {
    public static final int CAPACITY = 1_000_000;
    /** Grundverbrauch je getragenem Teil und Tick. */
    public static final int USE = 1;
    /** Verbrauch je Schadenspunkt und je Block weicher Landung. */
    public static final int HIT_USE = 400, FALL_USE = 300;
    public static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Ohne Strom schützt sie wie Eisen, siehe {@link SuitPower} für den Rest. Haltbarkeit und Reparatur bleiben ungenutzt: Sie geht nicht kaputt. */
    private static final ArmorMaterial MATERIAL = new ArmorMaterial(37,
            Map.of(ArmorType.HELMET, 2, ArmorType.CHESTPLATE, 6, ArmorType.LEGGINGS, 5, ArmorType.BOOTS, 2), 12, SoundEvents.ARMOR_EQUIP_NETHERITE, 0, 0,
            ItemTags.REPAIRS_NETHERITE_ARMOR, ResourceKey.create(EquipmentAssets.ROOT_ID, id("suit")));

    private Suit() {
    }

    /** Eigenschaften eines Teils: tragbar und verzauberbar, aber ohne Haltbarkeit und feuerfest wie Netherit. */
    public static Item.Properties properties(Item.Properties p, ArmorType type) {
        return p.stacksTo(1).fireResistant().attributes(MATERIAL.createAttributes(type)).enchantable(MATERIAL.enchantmentValue())
                .component(DataComponents.EQUIPPABLE, Equippable.builder(type.getSlot()).setEquipSound(MATERIAL.equipSound()).setAsset(MATERIAL.assetId()).setDamageOnHurt(false).build());
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CrazyPC.MODID, path);
    }

    public static int get(ItemStack chest) {
        return Math.max(0, Math.min(CAPACITY, chest.getOrDefault(ModComponents.SUIT_CHARGE.get(), 0)));
    }

    public static void set(ItemStack chest, int charge) {
        chest.set(ModComponents.SUIT_CHARGE.get(), Math.max(0, Math.min(CAPACITY, charge)));
    }

    public static boolean isChest(ItemStack s) {
        return s.getItem() instanceof SuitItem i && i.slot == EquipmentSlot.CHEST;
    }

    /** Trägt e dieses Teil der Rüstung? */
    public static boolean wears(LivingEntity e, EquipmentSlot slot) {
        return e.getItemBySlot(slot).getItem() instanceof SuitItem i && i.slot == slot;
    }

    public static int worn(LivingEntity e) {
        int n = 0;
        for (EquipmentSlot s : SLOTS) if (wears(e, s)) n++;
        return n;
    }

    /** Liefert der Akku gerade Strom? */
    public static boolean powered(LivingEntity e) {
        ItemStack chest = e.getItemBySlot(EquipmentSlot.CHEST);
        return isChest(chest) && get(chest) > 0;
    }

    /** Zieht Strom ab; false, wenn er nicht reicht. Im Kreativmodus und ohne Strom in den Einstellungen kostet nichts etwas. */
    public static boolean use(LivingEntity e, int amount) {
        ItemStack chest = e.getItemBySlot(EquipmentSlot.CHEST);
        if (!isChest(chest) || get(chest) <= 0) return false;
        if (!CrazyConfig.energyEnabled() || e instanceof Player p && p.hasInfiniteMaterials()) return true;
        boolean enough = get(chest) >= amount;
        set(chest, get(chest) - amount);
        return enough;
    }

    public static int percent(ItemStack chest) {
        return (int) ((get(chest) * 100L + CAPACITY - 1) / CAPACITY);
    }

    public static boolean open(ItemStack helmet) {
        return helmet.getOrDefault(ModComponents.SUIT_OPEN.get(), false);
    }
}
