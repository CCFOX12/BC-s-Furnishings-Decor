package cc.fox.bcsfurnishings.statue;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;

public class PlayerStatueStonecuttingRecipe extends StonecutterRecipe {
	public PlayerStatueStonecuttingRecipe(String group, Ingredient input, ItemStack result) {
		super(group, input, result);
	}

	@Override
	public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
		ItemStack out = super.assemble(input, registries);
		ResolvableProfile profile = input.item().get(DataComponents.PROFILE);
		if (profile != null) {
			out.set(DataComponents.PROFILE, profile);
		}
		out.set(PlayerStatueComponents.DYES, StatueDyes.NONE);
		return out;
	}

	@Override
	public RecipeSerializer<StonecutterRecipe> getSerializer() {
		return PlayerStatueBlocks.STONECUTTING;
	}

	public static class Serializer extends SingleItemRecipe.Serializer<StonecutterRecipe> {
		public Serializer() {
			super(PlayerStatueStonecuttingRecipe::new);
		}
	}
}
