package de.marcel1853.crazypc.compat;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.client.MachineScreen;
import de.marcel1853.crazypc.client.SmelterScreen;
import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.core.init.ModRecipes;
import de.marcel1853.crazypc.core.init.ModResources;
import de.marcel1853.crazypc.machine.MachineKind;
import de.marcel1853.crazypc.machine.MachineMenu;
import de.marcel1853.crazypc.machine.MachineRecipe;
import de.marcel1853.crazypc.machine.MachineRecipes;
import de.marcel1853.crazypc.smelter.SmelterTier;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Zeigt die Maschinenrezepte in JEI. Wird nur geladen, wenn JEI installiert ist. */
@JeiPlugin
public class JeiCompat implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(CrazyPC.MODID, "machines");
    }

    private static IRecipeHolderType<MachineRecipe> type(MachineKind kind) {
        return IRecipeHolderType.create(ModRecipes.TYPES.get(kind).get());
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        for (MachineKind kind : MachineKind.values()) reg.addRecipeCategories(new Category(kind, reg.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        for (MachineKind kind : MachineKind.values()) reg.addRecipes(type(kind), MachineRecipes.onClient(kind));
        reg.addIngredientInfo(ModResources.RUBBER_RESIN.get(), Component.translatable("crazypc.jei.rubber_resin"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        for (MachineKind kind : MachineKind.values()) reg.addCraftingStation(type(kind), ModResources.MACHINES.get(kind).get());
        for (SmelterTier tier : SmelterTier.values()) {
            Block core = ModResources.SMELTER.get("smelter_core_" + tier.number()).get();
            reg.addCraftingStation(RecipeTypes.SMELTING, core);
            if (!tier.burns()) reg.addCraftingStation(RecipeTypes.BLASTING, core);
        }
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration reg) {
        for (MachineKind kind : MachineKind.values()) reg.addRecipeTransferHandler(new Transfer(kind));
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration reg) {
        reg.addGuiContainerHandler(MachineScreen.class, new IGuiContainerHandler<MachineScreen>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(MachineScreen screen, double mouseX, double mouseY) {
                Rect2i a = screen.arrowArea();
                return List.of(IGuiClickableArea.createBasic(a.getX(), a.getY(), a.getWidth(), a.getHeight(), type(screen.getMenu().kind)));
            }

            /** Hier klappen die Upgrades auf, JEI rückt dafür zur Seite. */
            @Override
            public List<Rect2i> getGuiExtraAreas(MachineScreen screen) {
                return List.of(screen.panelArea());
            }
        });
        reg.addGuiContainerHandler(SmelterScreen.class, new IGuiContainerHandler<SmelterScreen>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(SmelterScreen screen, double mouseX, double mouseY) {
                Rect2i a = screen.arrowArea();
                return List.of(screen.getMenu().tier.burns() ? IGuiClickableArea.createBasic(a.getX(), a.getY(), a.getWidth(), a.getHeight(), RecipeTypes.SMELTING)
                        : IGuiClickableArea.createBasic(a.getX(), a.getY(), a.getWidth(), a.getHeight(), RecipeTypes.SMELTING, RecipeTypes.BLASTING));
            }

            @Override
            public List<Rect2i> getGuiExtraAreas(SmelterScreen screen) {
                return List.of(screen.panelArea());
            }
        });
    }

    private static final class Category extends AbstractRecipeCategory<RecipeHolder<MachineRecipe>> {
        private final MachineKind kind;

        Category(MachineKind kind, IGuiHelper gui) {
            super(type(kind), ModResources.MACHINES.get(kind).get().getName(),
                    gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(ModResources.MACHINES.get(kind).get())),
                    kind.inputs == 1 ? 84 : 120, kind.inputs == 1 ? 37 : 50);
            this.kind = kind;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<MachineRecipe> holder, IFocusGroup focuses) {
            MachineRecipe r = holder.value();
            for (int i = 0; i < r.ingredients().size(); i++) {
                SizedIngredient in = r.ingredients().get(i);
                builder.addInputSlot(1 + i % 3 * 18, 1 + i / 3 * 18).setStandardSlotBackground()
                        .addItemStacks(in.ingredient().items().map(h -> new ItemStack(h, in.count())).toList());
            }
            builder.addOutputSlot(getWidth() - 21, kind.inputs == 1 ? 5 : 11).setOutputSlotBackground().add(r.result());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<MachineRecipe> holder, IFocusGroup focuses) {
            builder.addAnimatedRecipeArrow(holder.value().time()).setPosition(kind.inputs == 1 ? 26 : 62, kind.inputs == 1 ? 1 : 10);
            builder.addText(Component.literal(holder.value().time() / 20 + " s · " + holder.value().time() * kind.usage + " FE"), getWidth(), 9)
                    .setPosition(0, getHeight() - 9).setColor(0xFF808080);
        }
    }

    /** „+“ in JEI: Zutaten aus dem Inventar in die Maschine legen – nur bei der passenden Maschine. */
    private record Transfer(MachineKind kind) implements IRecipeTransferInfo<MachineMenu, RecipeHolder<MachineRecipe>> {
        @Override
        public Class<? extends MachineMenu> getContainerClass() {
            return MachineMenu.class;
        }

        @Override
        public Optional<MenuType<MachineMenu>> getMenuType() {
            return Optional.of(ModMenus.MACHINE.get());
        }

        @Override
        public IRecipeHolderType<MachineRecipe> getRecipeType() {
            return type(kind);
        }

        @Override
        public boolean canHandle(MachineMenu menu, RecipeHolder<MachineRecipe> recipe) {
            return menu.kind == kind;
        }

        @Override
        public List<Slot> getRecipeSlots(MachineMenu menu, RecipeHolder<MachineRecipe> recipe) {
            return menu.slots.subList(0, Math.min(kind.inputs, menu.kind.inputs));
        }

        @Override
        public List<Slot> getInventorySlots(MachineMenu menu, RecipeHolder<MachineRecipe> recipe) {
            return menu.slots.subList(menu.kind.size(), menu.slots.size());
        }
    }
}
