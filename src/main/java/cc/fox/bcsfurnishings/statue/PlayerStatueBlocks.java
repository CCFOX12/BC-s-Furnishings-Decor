package cc.fox.bcsfurnishings.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.decor.DecorBlocks;
import cc.fox.bcsfurnishings.headgenerator.HeadGeneratorBlocks;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
	public static PlayerStatueBlock SLIM;
	public static PlayerStatueBlockItem ITEM;
	public static PlayerStatueBlockItem SLIM_ITEM;
	public static BlockEntityType<PlayerStatueBlockEntity> BLOCK_ENTITY;
	public static MenuType<PlayerStatueMenu> MENU_TYPE;
	public static RecipeSerializer<StonecutterRecipe> STONECUTTING;

	private PlayerStatueBlocks() {
	}

	public static void register() {
		PlayerStatueComponents.register();

		BLOCK = registerBlock("player_statue");
		SLIM = registerBlock("player_statue_slim");
		ITEM = registerItem("player_statue", BLOCK);
		SLIM_ITEM = registerItem("player_statue_slim", SLIM);
		BLOCK_ENTITY = Registry.register(
				BuiltInRegistries.BLOCK_ENTITY_TYPE,
				BcsFurnishings.id("player_statue"),
				FabricBlockEntityTypeBuilder.create(PlayerStatueBlockEntity::new, BLOCK, SLIM).build()
		);
		MENU_TYPE = Registry.register(
				BuiltInRegistries.MENU,
				BcsFurnishings.id("player_statue"),
				new ExtendedScreenHandlerType<>(PlayerStatueMenu::new, BlockPos.STREAM_CODEC)
		);
		STONECUTTING = Registry.register(
				BuiltInRegistries.RECIPE_SERIALIZER,
				BcsFurnishings.id("player_statue_stonecutting"),
				new PlayerStatueStonecuttingRecipe.Serializer()
		);

		ItemGroupEvents.modifyEntriesEvent(HeadGeneratorBlocks.TAB_KEY).register(entries -> {
			entries.accept(ITEM);
			entries.accept(SLIM_ITEM);
		});
	}

	public static boolean isStatue(ItemStack stack) {
		return stack.getItem() instanceof PlayerStatueBlockItem;
	}

	public static boolean isSlim(Block block) {
		return block == SLIM;
	}

	private static PlayerStatueBlock registerBlock(String path) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, BcsFurnishings.id(path));
		return Registry.register(BuiltInRegistries.BLOCK, blockKey, new PlayerStatueBlock(
				BlockBehaviour.Properties.of()
						.setId(blockKey)
						.mapColor(MapColor.STONE)
						.sound(SoundType.STONE)
						.strength(1.5F)
						.noOcclusion()
						.lightLevel(state -> state.getValue(PlayerStatueBlock.LIT) ? DecorBlocks.FAIRY_LIGHT_LEVEL : 0)
						.pushReaction(PushReaction.BLOCK)
						.isSuffocating((state, getter, pos) -> false)
						.isViewBlocking((state, getter, pos) -> false)
		));
	}

	private static PlayerStatueBlockItem registerItem(String path, PlayerStatueBlock block) {
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, BcsFurnishings.id(path));
		return Registry.register(BuiltInRegistries.ITEM, itemKey, new PlayerStatueBlockItem(block, new Item.Properties()
				.setId(itemKey)
				.useBlockDescriptionPrefix()
				.stacksTo(1)
				.component(PlayerStatueComponents.DYES, StatueDyes.NONE)
				.component(PlayerStatueComponents.POSE, PlayerStatuePoses.DEFAULT)
				.component(PlayerStatueComponents.GLOWING, false)
				.component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.PROFILE, true))
		));
	}
}
