package cc.fox.bcsfurnishings.client.jei;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.gacha.GachaBlocks;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

@JeiPlugin
public final class BcsFurnishingsJeiPlugin implements IModPlugin {
	@Override
	public Identifier getPluginUid() {
		return BcsFurnishings.id("jei");
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		registration.addRecipeCategories(new OoCoinLootCategory(registration.getJeiHelpers().getGuiHelper()));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		registration.addIngredientInfo(
				GachaBlocks.TICKET,
				Component.translatable("jei.bcs_furnishings.lottery_ticket.info")
		);
		registration.addRecipes(OoCoinLootCategory.TYPE, List.of(
				new OoCoinLootRecipe(
						BcsFurnishings.id("jei/oo_coin_loot/fishing"),
						List.of(Items.FISHING_ROD),
						Component.translatable("jei.bcs_furnishings.oo_coin_loot.fishing")
				),
				new OoCoinLootRecipe(
						BcsFurnishings.id("jei/oo_coin_loot/vault"),
						List.of(Items.OMINOUS_TRIAL_KEY, Items.VAULT),
						Component.translatable("jei.bcs_furnishings.oo_coin_loot.vault")
				),
				new OoCoinLootRecipe(
						BcsFurnishings.id("jei/oo_coin_loot/archaeology"),
						List.of(Items.BRUSH, Items.SUSPICIOUS_SAND, Items.SUSPICIOUS_GRAVEL),
						Component.translatable("jei.bcs_furnishings.oo_coin_loot.archaeology")
				)
		));
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addCraftingStation(OoCoinLootCategory.TYPE, Items.FISHING_ROD, Items.OMINOUS_TRIAL_KEY, Items.BRUSH);
	}
}
