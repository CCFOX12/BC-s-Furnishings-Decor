package cc.fox.bcsfurnishings.client.jei;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.craft.CraftEnchantments;
import cc.fox.bcsfurnishings.gacha.GachaBlocks;
import cc.fox.bcsfurnishings.gacha.GachaLoot;
import cc.fox.bcsfurnishings.gacha.GachaPool;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

@JeiPlugin
public final class BcsFurnishingsJeiPlugin implements IModPlugin {

	@Override
	public Identifier getPluginUid() {
		return BcsFurnishings.id("jei");
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		registration.addRecipeCategories(new OoCoinLootCategory(registration.getJeiHelpers().getGuiHelper()));
		registration.addRecipeCategories(new GachaPoolCategory(registration.getJeiHelpers().getGuiHelper()));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		registration.addIngredientInfo(
				GachaBlocks.TICKET,
				Component.translatable("jei.bcs_furnishings.lottery_ticket.info")
		);
		registration.addIngredientInfo(
				GachaBlocks.MACHINE_ITEM,
				Component.translatable("jei.bcs_furnishings.gacha_machine.info")
		);
		registration.addIngredientInfo(
				GachaBlocks.CAPSULE_ITEM,
				Component.translatable("jei.bcs_furnishings.gacha_capsule.info")
		);
		registration.addIngredientInfo(
				GachaBlocks.CHRISTMAS_MACHINE_ITEM,
				Component.translatable("jei.bcs_furnishings.christmas_gacha_machine.info")
		);
		registration.addIngredientInfo(
				GachaBlocks.CHRISTMAS_CAPSULE_ITEM,
				Component.translatable("jei.bcs_furnishings.christmas_gacha_capsule.info")
		);
		registration.addIngredientInfo(
				GachaBlocks.CHOICE_GIFT_ITEM,
				Component.translatable("jei.bcs_furnishings.choice_gift.info")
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
		registration.addRecipes(GachaPoolCategory.TYPE, buildPoolRecipes());
		HolderLookup.Provider registries = clientRegistries();
		if (registries != null) {
			registerUniqueRingBookJei(
					registration,
					registries,
					"jei/carpentry_book",
					List.of(
							Items.OAK_PLANKS,
							Items.SPRUCE_PLANKS,
							Items.BIRCH_PLANKS,
							Items.JUNGLE_PLANKS,
							Items.ACACIA_PLANKS,
							Items.DARK_OAK_PLANKS,
							Items.MANGROVE_PLANKS,
							Items.CHERRY_PLANKS
					),
					CraftEnchantments.CARPENTRY,
					"jei.bcs_furnishings.carpentry.info"
			);
			registerUniqueRingBookJei(
					registration,
					registries,
					"jei/masonry_book",
					List.of(
							Items.STONE,
							Items.COBBLESTONE,
							Items.ANDESITE,
							Items.GRANITE,
							Items.DIORITE,
							Items.DEEPSLATE,
							Items.TUFF,
							Items.BLACKSTONE
					),
					CraftEnchantments.MASONRY,
					"jei.bcs_furnishings.masonry.info"
			);
			registerUniqueRingBookJei(
					registration,
					registries,
					"jei/silk_blade_book",
					List.of(
							Items.OAK_SAPLING,
							Items.WHEAT_SEEDS,
							Items.POPPY,
							Items.VINE,
							Items.BAMBOO,
							Items.SUGAR_CANE,
							Items.SWEET_BERRIES,
							Items.BROWN_MUSHROOM
					),
					CraftEnchantments.SILK_BLADE,
					"jei.bcs_furnishings.silk_blade.info"
			);
		}
	}

	public static void registerUniqueRingBookJei(
			IRecipeRegistration registration,
			HolderLookup.Provider registries,
			String recipePath,
			List<Item> sampleRingItems,
			ResourceKey<Enchantment> enchantmentKey,
			String infoLangKey
	) {
		if (sampleRingItems.size() != 8) {
			return;
		}
		ItemStack result;
		try {
			result = CraftEnchantments.book(registries, enchantmentKey);
		} catch (Exception ignored) {
			return;
		}
		if (result.isEmpty()) {
			return;
		}
		Map<Character, Ingredient> keys = new HashMap<>();
		keys.put('S', Ingredient.of(Items.NETHER_STAR));
		for (int i = 0; i < 8; i++) {
			keys.put((char) ('A' + i), Ingredient.of(sampleRingItems.get(i)));
		}
		ShapedRecipePattern pattern = ShapedRecipePattern.of(keys, "ABC", "DSE", "FGH");
		CraftingRecipe recipe = new ShapedRecipe("", CraftingBookCategory.MISC, pattern, result);
		RecipeHolder<CraftingRecipe> holder = new RecipeHolder<>(
				ResourceKey.create(Registries.RECIPE, BcsFurnishings.id(recipePath)),
				recipe
		);
		registration.addRecipes(RecipeTypes.CRAFTING, List.of(holder));
		registration.addItemStackInfo(result, Component.translatable(infoLangKey));
	}

	private static HolderLookup.@Nullable Provider clientRegistries() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level != null) {
			return minecraft.level.registryAccess();
		}
		ClientPacketListener connection = minecraft.getConnection();
		if (connection != null) {
			return connection.registryAccess();
		}
		return null;
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addCraftingStation(OoCoinLootCategory.TYPE, Items.FISHING_ROD, Items.OMINOUS_TRIAL_KEY, Items.BRUSH);
		registration.addCraftingStation(
				GachaPoolCategory.TYPE,
				GachaBlocks.MACHINE_ITEM,
				GachaBlocks.CAPSULE_ITEM,
				GachaBlocks.CHRISTMAS_MACHINE_ITEM,
				GachaBlocks.CHRISTMAS_CAPSULE_ITEM
		);
	}

	private static List<GachaPoolRecipe> buildPoolRecipes() {
		List<GachaPoolRecipe> recipes = new ArrayList<>();
		List<Item> phase1Inputs = List.of(GachaBlocks.MACHINE_ITEM, GachaBlocks.CAPSULE_ITEM);
		GachaPool phase1 = GachaLoot.phase1Pool();
		for (GachaPool.Tier tier : phase1.tiers()) {
			Component title = phase1Title(tier.name());
			if (title == null) {
				continue;
			}
			recipes.addAll(GachaPoolRecipe.pages(
					"jei/gacha_pool/phase1/" + tier.name().toLowerCase(Locale.ROOT),
					phase1Inputs,
					tier.displayItems(),
					title
			));
		}
		GachaPool phase2 = GachaLoot.phase2Pool();
		List<Item> phase2Inputs = List.of(GachaBlocks.CHRISTMAS_MACHINE_ITEM, GachaBlocks.CHRISTMAS_CAPSULE_ITEM);
		if (phase2.isUniform()) {
			int count = phase2.uniformItems().size();
			if (count > 0) {
				String each = String.format(Locale.ROOT, "%.1f", 100.0D / count);
				recipes.addAll(GachaPoolRecipe.pages(
						"jei/gacha_pool/phase2",
						phase2Inputs,
						phase2.uniformItems(),
						Component.translatable("jei.bcs_furnishings.gacha_pool.phase2.uniform", count, each)
				));
			}
		} else {
			for (GachaPool.Tier tier : phase2.tiers()) {
				Component title = phase2Title(tier.name());
				if (title == null) {
					continue;
				}
				recipes.addAll(GachaPoolRecipe.pages(
						"jei/gacha_pool/phase2/" + tier.name().toLowerCase(Locale.ROOT),
						phase2Inputs,
						tier.displayItems(),
						title
				));
			}
		}
		return List.copyOf(recipes);
	}

	private static @Nullable Component phase1Title(String tierName) {
		return switch (tierName) {
			case "LIMITED" -> Component.translatable("jei.bcs_furnishings.gacha_pool.phase1.limited");
			case "SPECIAL" -> Component.translatable("jei.bcs_furnishings.gacha_pool.phase1.special");
			case "REGULAR" -> Component.translatable("jei.bcs_furnishings.gacha_pool.phase1.regular");
			case "JUNK" -> Component.translatable("jei.bcs_furnishings.gacha_pool.phase1.junk");
			default -> null;
		};
	}

	private static @Nullable Component phase2Title(String tierName) {
		return switch (tierName) {
			case "LIMITED" -> Component.translatable("jei.bcs_furnishings.gacha_pool.phase2.limited");
			case "SPECIAL" -> Component.translatable("jei.bcs_furnishings.gacha_pool.phase2.special");
			case "REGULAR" -> Component.translatable("jei.bcs_furnishings.gacha_pool.phase2.regular");
			case "JUNK" -> Component.translatable("jei.bcs_furnishings.gacha_pool.phase2.junk");
			default -> null;
		};
	}
}
