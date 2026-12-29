package dev.ae2compression;

import appeng.core.definitions.AEBlocks;
import appeng.recipes.AERecipeTypes;
import appeng.recipes.handlers.InscriberRecipe;
import net.minecraft.client.Minecraft;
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
        var chargers = manager.createRecipeCatalystLookup(CompressionJeiPlugin.CHARGING).getItemStack().toList();
        if (chargers.stream().noneMatch(s -> s.is(AEBlocks.CHARGER.asItem())))
            throw new AssertionError("Missing native Charger catalyst");
        var charging = manager.createRecipeLookup(CompressionJeiPlugin.CHARGING).get().map(RecipeHolder::id).toList();
        var expected = Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(AERecipeTypes.CHARGER);
        if (expected.isEmpty() || expected.stream().anyMatch(recipe -> !charging.contains(recipe.id())))
            throw new AssertionError("Missing JEI charging recipes, found " + charging);
        var crafting = manager.createRecipeLookup(RecipeTypes.CRAFTING).get().map(RecipeHolder::id).toList();
        for (var tier : Tier.enabled()) {
            if (!crafting.contains(ResourceLocation.fromNamespaceAndPath(Compression.ID, NetworkRegistry.controllerId(tier))))
                throw new AssertionError("Missing controller recipe " + tier);
            for (var color : appeng.api.util.AEColor.values()) for (boolean smart : new boolean[]{true, false}) {
                var id = ResourceLocation.fromNamespaceAndPath(Compression.ID, CableRegistry.id(tier, smart, color));
                if (!crafting.contains(id)) throw new AssertionError("Missing cable recipe " + id);
            }
            for (var machine : Machine.values()) {
                var id = ResourceLocation.fromNamespaceAndPath(Compression.ID, machine.id(tier));
                if (!crafting.contains(id)) throw new AssertionError("Missing JEI crafting recipe " + id);
            }
            if (chargers.stream().noneMatch(s -> s.is(tier.charger().asItem())))
                throw new AssertionError("Missing JEI Charger catalyst for " + tier);
            if (catalysts.stream().noneMatch(s -> s.is(tier.block().asItem()))
                    || !crafting.contains(ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.interfaceId()))
                    || !crafting.contains(ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.providerId()))
                    || !crafting.contains(ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.id())))
                throw new AssertionError("Missing JEI crafting recipe or catalyst for " + tier);
        }
        long count = manager.createRecipeLookup(type).get().count();
        if (count < 15) throw new AssertionError("Missing JEI Inscriber recipes, found " + count);
        com.mojang.logging.LogUtils.getLogger().info(
                "Verified {} JEI crafting recipes, {} Inscriber catalysts, {} Inscriber recipes, {} Charger catalysts, {} charging recipes",
                (4 + Machine.values().length + 2 * appeng.api.util.AEColor.values().length) * Tier.enabled().size(), catalysts.size(), count, chargers.size(), charging.size());
        return true;
    }
}
