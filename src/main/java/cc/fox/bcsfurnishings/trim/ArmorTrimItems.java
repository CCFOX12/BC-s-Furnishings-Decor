package cc.fox.bcsfurnishings.trim;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.headgenerator.HeadGeneratorBlocks;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class ArmorTrimItems {
	public static SmithingTemplateItem TRIM_REMOVAL_TEMPLATE;
	public static RecipeSerializer<TrimRemovalRecipe> TRIM_REMOVAL_SERIALIZER;
	public static RecipeSerializer<TrimGlowRecipe> TRIM_GLOW_SERIALIZER;

	private ArmorTrimItems() {
	}

	public static void register() {
		StackedTrims.register();

		ResourceKey<Item> itemKey = ResourceKey.create(
				Registries.ITEM, BcsFurnishings.id("trim_removal_smithing_template"));
		TRIM_REMOVAL_TEMPLATE = Registry.register(BuiltInRegistries.ITEM, itemKey, new SmithingTemplateItem(
				Component.translatable("item.bcs_furnishings.smithing_template.trim_removal.applies_to")
						.withStyle(ChatFormatting.BLUE),
				Component.translatable("item.bcs_furnishings.smithing_template.trim_removal.ingredients")
						.withStyle(ChatFormatting.BLUE),
				Component.translatable("item.bcs_furnishings.smithing_template.trim_removal.base_slot_description"),
				Component.translatable("item.bcs_furnishings.smithing_template.trim_removal.additions_slot_description"),
				List.of(
						Identifier.withDefaultNamespace("container/slot/helmet"),
						Identifier.withDefaultNamespace("container/slot/chestplate"),
						Identifier.withDefaultNamespace("container/slot/leggings"),
						Identifier.withDefaultNamespace("container/slot/boots")
				),
				List.of(BcsFurnishings.id("container/slot/obsidian")),
				new Item.Properties()
						.setId(itemKey)
						.rarity(Rarity.UNCOMMON)
		));

		TRIM_REMOVAL_SERIALIZER = Registry.register(
				BuiltInRegistries.RECIPE_SERIALIZER,
				BcsFurnishings.id("trim_removal"),
				new TrimRemovalRecipe.Serializer()
		);
		TRIM_GLOW_SERIALIZER = Registry.register(
				BuiltInRegistries.RECIPE_SERIALIZER,
				BcsFurnishings.id("trim_glow"),
				new TrimGlowRecipe.Serializer()
		);

		ItemGroupEvents.modifyEntriesEvent(HeadGeneratorBlocks.TAB_KEY)
				.register(entries -> entries.accept(TRIM_REMOVAL_TEMPLATE));
	}
}
