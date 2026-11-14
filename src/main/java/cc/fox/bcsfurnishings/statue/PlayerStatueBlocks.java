package cc.fox.bcsfurnishings.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.headgenerator.HeadGeneratorBlocks;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class PlayerStatueBlocks {
	public static PlayerStatueBlock BLOCK;
	public static PlayerStatueBlockItem ITEM;
	public static BlockEntityType<PlayerStatueBlockEntity> BLOCK_ENTITY;
	public static RecipeSerializer<StonecutterRecipe> STONECUTTING;

	private PlayerStatueBlocks() {
	}

	public static void register() {
		PlayerStatueComponents.register();

		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, BcsFurnishings.id("player_statue"));
		BLOCK = Registry.register(BuiltInRegistries.BLOCK, blockKey, new PlayerStatueBlock(
				BlockBehaviour.Properties.of()
						.setId(blockKey)
						.mapColor(MapColor.STONE)
						.sound(SoundType.STONE)
						.strength(1.5F)
						.noOcclusion()
						.pushReaction(PushReaction.BLOCK)
						.isSuffocating((state, getter, pos) -> false)
						.isViewBlocking((state, getter, pos) -> false)
		));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, BcsFurnishings.id("player_statue"));
		ITEM = Registry.register(BuiltInRegistries.ITEM, itemKey, new PlayerStatueBlockItem(BLOCK, new Item.Properties()
				.setId(itemKey)
				.useBlockDescriptionPrefix()
				.stacksTo(1)
				.component(PlayerStatueComponents.DYES, StatueDyes.NONE)
				.component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.PROFILE, true))
		));
		BLOCK_ENTITY = Registry.register(
				BuiltInRegistries.BLOCK_ENTITY_TYPE,
				BcsFurnishings.id("player_statue"),
				FabricBlockEntityTypeBuilder.create(PlayerStatueBlockEntity::new, BLOCK).build()
		);
		STONECUTTING = Registry.register(
				BuiltInRegistries.RECIPE_SERIALIZER,
				BcsFurnishings.id("player_statue_stonecutting"),
				new PlayerStatueStonecuttingRecipe.Serializer()
		);

		ItemGroupEvents.modifyEntriesEvent(HeadGeneratorBlocks.TAB_KEY).register(entries -> entries.accept(ITEM));
	}
}
