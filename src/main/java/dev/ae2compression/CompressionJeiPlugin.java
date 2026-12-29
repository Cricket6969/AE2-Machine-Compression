package dev.ae2compression;

import appeng.recipes.AERecipeTypes;
import appeng.recipes.handlers.InscriberProcessType;
import appeng.recipes.handlers.InscriberRecipe;
import java.util.List;
import net.minecraft.client.renderer.Rect2i;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

// AE2 19.2.20 ships EMI and REI integrations, but no JEI category.
// Keep every reference to the optional API inside this JEI-discovered class.
@JeiPlugin
public final class CompressionJeiPlugin implements IModPlugin {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Compression.ID, "inscribing");
    private static final RecipeType<RecipeHolder<InscriberRecipe>> TYPE = RecipeType.createRecipeHolderType(ID);

    @Override public ResourceLocation getPluginUid() { return ID; }

    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new Category(gui.createDrawableItemLike(Tier.enabled().stream().filter(Tier::active).findFirst().orElse(Tier.COPPER).block())));
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level != null) registration.addRecipes(TYPE, level.getRecipeManager().getAllRecipesFor(AERecipeTypes.INSCRIBER));
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (var tier : Tier.enabled()) if (tier.active()) registration.addRecipeCatalyst(tier.block(), TYPE);
    }

    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(TieredInterfaceScreen.class, new IGuiContainerHandler<TieredInterfaceScreen>() {
            @Override public List<Rect2i> getGuiExtraAreas(TieredInterfaceScreen screen) {
                return screen.extraAreas();
            }
        });
        registration.addGuiContainerHandler(InscriberScreen.class, new IGuiContainerHandler<InscriberScreen>() {
            @Override public List<Rect2i> getGuiExtraAreas(InscriberScreen screen) {
                return screen.extraAreas();
            }
        });
        registration.addRecipeClickArea(InscriberScreen.class, InscriberScreen.ARROW_X, InscriberScreen.ARROW_Y,
                InscriberScreen.ARROW_W, InscriberScreen.ARROW_H, TYPE);
    }

    private record Category(IDrawable icon) implements IRecipeCategory<RecipeHolder<InscriberRecipe>> {
        @Override public RecipeType<RecipeHolder<InscriberRecipe>> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable("gui.ae2compression.jei"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 100; }
        @Override public int getHeight() { return 58; }

        @Override public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<InscriberRecipe> holder, IFocusGroup focus) {
            var recipe = holder.value();
            boolean reusable = recipe.getProcessType() == InscriberProcessType.INSCRIBE;
            input(builder, 1, recipe.getTopOptional(), reusable);
            input(builder, 21, recipe.getMiddleInput(), false);
            input(builder, 41, recipe.getBottomOptional(), reusable);
            builder.addOutputSlot(72, 21).setOutputSlotBackground().addItemStack(recipe.getResultItem());
        }

        private void input(IRecipeLayoutBuilder builder, int y, Ingredient ingredient, boolean reusable) {
            if (ingredient.isEmpty()) return;
            var slot = builder.addInputSlot(11, y).setStandardSlotBackground().addIngredients(ingredient);
            if (reusable) slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(
                    Component.translatable("gui.ae2compression.reusable").withStyle(ChatFormatting.AQUA)));
        }

        @Override public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<InscriberRecipe> recipe, IFocusGroup focus) {
            builder.addAnimatedRecipeArrowWidget(40).setPosition(37, 21);
        }
    }
}
