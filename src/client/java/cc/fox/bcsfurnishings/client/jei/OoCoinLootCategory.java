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

public final class OoCoinLootCategory extends AbstractRecipeCategory<OoCoinLootRecipe> {
	public static final IRecipeType<OoCoinLootRecipe> TYPE =
			IRecipeType.create(BcsFurnishings.id("oo_coin_loot"), OoCoinLootRecipe.class);

	private static final int WIDTH = 140;
	private static final int HEIGHT = 52;

	private final IGuiHelper guiHelper;

	public OoCoinLootCategory(IGuiHelper guiHelper) {
		super(
				TYPE,
				Component.translatable("jei.bcs_furnishings.oo_coin_loot"),
				guiHelper.createDrawableItemLike(GachaBlocks.TICKET),
				WIDTH,
				HEIGHT
		);
		this.guiHelper = guiHelper;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, OoCoinLootRecipe recipe, IFocusGroup focuses) {
		IRecipeSlotBuilder input = builder.addInputSlot(8, 8).setStandardSlotBackground();
		for (Item item : recipe.inputs()) {
			input.add(item);
		}
		builder.addOutputSlot(64, 8)
				.add(GachaBlocks.TICKET)
				.setStandardSlotBackground();
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, OoCoinLootRecipe recipe, IFocusGroup focuses) {
		builder.addDrawableWidget(this.guiHelper.getRecipeArrow()).setPosition(32, 9);
		builder.addText(recipe.chance(), WIDTH - 4, 20).setPosition(2, 32);
	}

	@Override
	public @Nullable Identifier getIdentifier(OoCoinLootRecipe recipe) {
		return recipe.id();
	}
}
