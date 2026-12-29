package dev.ae2compression;

import appeng.recipes.handlers.InscriberRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public class LiveJei implements IModPlugin {
    private static IJeiRuntime runtime;
    @Override public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(Compression.ID, "smoke");
    }
    @Override public void onRuntimeAvailable(IJeiRuntime value) { runtime = value; }

    static boolean verify() {
        if (runtime == null) return false;
        var manager = runtime.getRecipeManager();
        RecipeType<RecipeHolder<InscriberRecipe>> type = RecipeType.createRecipeHolderType(new CompressionJeiPlugin().getPluginUid());
        var catalysts = manager.createRecipeCatalystLookup(type).getItemStack().toList();
        var crafting = manager.createRecipeLookup(RecipeTypes.CRAFTING).get().map(RecipeHolder::id).toList();
        for (var tier : Tier.enabled()) {
            if (catalysts.stream().noneMatch(s -> s.is(tier.block().asItem()))
                    || !crafting.contains(ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.interfaceId()))
                    || !crafting.contains(ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.providerId()))
                    || !crafting.contains(ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.id())))
                throw new AssertionError("Missing JEI crafting recipe or catalyst for " + tier);
        }
        long count = manager.createRecipeLookup(type).get().count();
        if (count < 15) throw new AssertionError("Missing JEI Inscriber recipes, found " + count);
        com.mojang.logging.LogUtils.getLogger().info("Verified {} JEI crafting recipes, {} catalysts and {} Inscriber recipes",
                3 * Tier.enabled().size(), Tier.enabled().size(), count);
        return true;
    }
}
