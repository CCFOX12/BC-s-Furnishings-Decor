package cc.fox.bcsfurnishings.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;

/**
 * Copies {@link DataComponents#PROFILE} from the input onto the statue. Default
 * Steve/Alex (no profile) is only allowed for {@code #bcs_furnishings:monster_heads}
 * and for statue-to-statue arm swaps. Balls and blank player heads must not
 * produce a nameless statue.
 * <p>
 * 1.21.11 {@code StonecutterMenu} lists recipes with
 * {@code SelectableRecipe.SingleInputSet.selectByInput} → {@code Ingredient.test}
 * only; it does not call {@link #matches}. {@code setupResultSlot} then
 * {@link #assemble}s. {@code StonecutterMenuMixin} re-filters listed statue
 * recipes through {@link #matches} so a blank {@code minecraft:player_head}
 * never appears as a default Steve/Alex option.
 */
public class PlayerStatueStonecuttingRecipe extends StonecutterRecipe {
	public static final TagKey<Item> MONSTER_HEADS = TagKey.create(Registries.ITEM, BcsFurnishings.id("monster_heads"));

	public PlayerStatueStonecuttingRecipe(String group, Ingredient input, ItemStack result) {
		super(group, input, result);
	}

	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		return super.matches(input, level) && acceptsInput(input.item());
	}

	@Override
	public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
		ItemStack in = input.item();
		if (!acceptsInput(in)) {
			return ItemStack.EMPTY;
		}
		ItemStack out = super.assemble(input, registries);
		out.remove(DataComponents.ITEM_NAME);
		ResolvableProfile profile = in.get(DataComponents.PROFILE);
		if (profile != null) {
			out.set(DataComponents.PROFILE, profile);
		}
		if (PlayerStatueBlocks.isStatue(in)) {
			out.set(PlayerStatueComponents.DYES, in.getOrDefault(PlayerStatueComponents.DYES, StatueDyes.NONE));
			out.set(PlayerStatueComponents.POSE, in.getOrDefault(PlayerStatueComponents.POSE, PlayerStatuePoses.DEFAULT));
			out.set(PlayerStatueComponents.GLOWING, in.getOrDefault(PlayerStatueComponents.GLOWING, false));
			Component customName = in.get(DataComponents.CUSTOM_NAME);
			if (customName != null) {
				out.set(DataComponents.CUSTOM_NAME, customName);
			}
		} else {
			out.set(PlayerStatueComponents.DYES, StatueDyes.NONE);
			out.set(PlayerStatueComponents.POSE, PlayerStatuePoses.DEFAULT);
			out.set(PlayerStatueComponents.GLOWING, false);
		}
		return out;
	}

	@Override
	public RecipeSerializer<StonecutterRecipe> getSerializer() {
		return PlayerStatueBlocks.STONECUTTING;
	}

	/**
	 * Monster heads and already-placed statues may lack {@code PROFILE}.
	 * Every other matching input (named player heads, ball series) must carry
	 * a non-blank profile name so assemble never invents Steve/Alex.
	 */
	public static boolean acceptsInput(ItemStack in) {
		if (in.isEmpty()) {
			return false;
		}
		if (PlayerStatueBlocks.isStatue(in) || in.is(MONSTER_HEADS)) {
			return true;
		}
		return hasNamedProfile(in);
	}

	private static boolean hasNamedProfile(ItemStack stack) {
		ResolvableProfile profile = stack.get(DataComponents.PROFILE);
		return profile != null && profile.name().filter(name -> !name.isBlank()).isPresent();
	}

	public static class Serializer extends SingleItemRecipe.Serializer<StonecutterRecipe> {
		public Serializer() {
			super(PlayerStatueStonecuttingRecipe::new);
		}
	}
}
