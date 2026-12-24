package cc.fox.bcsfurnishings.client.jei;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.gacha.GachaBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

public final class GachaPoolCategory extends AbstractRecipeCategory<GachaPoolRecipe> {
	public static final IRecipeType<GachaPoolRecipe> TYPE =
			IRecipeType.create(BcsFurnishings.id("gacha_pool"), GachaPoolRecipe.class);

	private static final int WIDTH = 178;
	private static final int HEIGHT = 128;
	private static final int GRID_X = 8;
	private static final int GRID_Y = 48;
	private static final int SLOT = 18;

	public GachaPoolCategory(IGuiHelper guiHelper) {
		super(
				TYPE,
				Component.translatable("jei.bcs_furnishings.gacha_pool"),
				guiHelper.createDrawableItemLike(GachaBlocks.MACHINE_ITEM),
				WIDTH,
				HEIGHT
		);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, GachaPoolRecipe recipe, IFocusGroup focuses) {
		IRecipeSlotBuilder input = builder.addInputSlot(8, 8).setStandardSlotBackground();
		for (Item item : recipe.inputs()) {
			input.add(item);
		}
		int index = 0;
		for (Item item : recipe.outputs()) {
			int column = index % 9;
			int row = index / 9;
			builder.addOutputSlot(GRID_X + column * SLOT, GRID_Y + row * SLOT)
					.add(item)
					.setStandardSlotBackground();
			index++;
		}
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, GachaPoolRecipe recipe, IFocusGroup focuses) {
		builder.addText(recipe.description(), WIDTH - 4, 18).setPosition(2, 28);
	}

	@Override
	public @Nullable Identifier getIdentifier(GachaPoolRecipe recipe) {
		return recipe.id();
	}
}
