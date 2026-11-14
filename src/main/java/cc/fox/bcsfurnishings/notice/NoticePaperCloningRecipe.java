package cc.fox.bcsfurnishings.notice;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class NoticePaperCloningRecipe extends CustomRecipe {
	public NoticePaperCloningRecipe(CraftingBookCategory category) {
		super(category);
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return inspect(input) != null;
	}

	@Override
	public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
		Match match = inspect(input);
		if (match == null) {
			return ItemStack.EMPTY;
		}
		ItemStack result = match.source.copyWithCount(match.blanks);
		NoticeContent.applySealed(result, match.content.nextGeneration());
		return result;
	}

	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
		NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if (NoticeContent.isSealed(stack)) {
				remaining.set(i, stack.copyWithCount(1));
			}
		}
		return remaining;
	}

	@Override
	public RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return NoticeBlocks.CLONING;
	}

	private static Match inspect(CraftingInput input) {
		ItemStack source = ItemStack.EMPTY;
		int blanks = 0;
		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if (stack.isEmpty()) {
				continue;
			}
			if (!stack.is(NoticeBlocks.ITEM)) {
				return null;
			}
			NoticeContent content = NoticeContent.of(stack);
			if (content != null && content.sealed()) {
				if (!source.isEmpty() || !content.canClone()) {
					return null;
				}
				source = stack;
			} else if (NoticeContent.isBlank(stack)) {
				blanks++;
			} else {
				return null;
			}
		}
		if (source.isEmpty() || blanks < 1) {
			return null;
		}
		NoticeContent content = NoticeContent.of(source);
		if (content == null) {
			return null;
		}
		return new Match(source, content, blanks);
	}

	private record Match(ItemStack source, NoticeContent content, int blanks) {
	}
}
