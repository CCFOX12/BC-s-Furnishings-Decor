package cc.fox.bcsfurnishings.head;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.doll.BallDollCatalog;
import cc.fox.bcsfurnishings.doll.DollBlockItem;
import cc.fox.bcsfurnishings.doll.DollBlocks;
import cc.fox.bcsfurnishings.doll.DollEntry;
import cc.fox.bcsfurnishings.fashion.FashionItem;
import cc.fox.bcsfurnishings.fashion.FashionItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class BallHeads {
	public static final ResourceKey<CreativeModeTab> TAB_KEY = ResourceKey.create(
			Registries.CREATIVE_MODE_TAB, BcsFurnishings.id("dolls_phase_2"));
	public static BlockEntityType<BallHeadBlockEntity> BLOCK_ENTITY;
	private static final List<BallHeadItem> ITEMS = new ArrayList<>();
	private static final List<BallHeadBlock> BLOCKS = new ArrayList<>();

	private BallHeads() {
	}

	public static void register() {
		List<Block> registeredBlocks = new ArrayList<>();
		Equippable equippable = Equippable.builder(EquipmentSlot.HEAD)
				.setDispensable(false)
				.setSwappable(false)
				.setDamageOnHurt(false)
				.build();
		for (DollEntry entry : BallDollCatalog.ENTRIES) {
			ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, entry.identifier());
			BallHeadBlock block = Registry.register(BuiltInRegistries.BLOCK, blockKey, new BallHeadBlock(
					BlockBehaviour.Properties.of()
							.setId(blockKey)
							.mapColor(MapColor.STONE)
							.sound(SoundType.STONE)
							.strength(1.0F)
							.noOcclusion()
							.pushReaction(PushReaction.DESTROY)
							.isSuffocating((state, getter, pos) -> false)
							.isViewBlocking((state, getter, pos) -> false)
			));
			ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, entry.identifier());
			BallHeadItem item = Registry.register(BuiltInRegistries.ITEM, itemKey, new BallHeadItem(block, new Item.Properties()
					.setId(itemKey)
					.useBlockDescriptionPrefix()
					.stacksTo(64)
					.component(DataComponents.PROFILE, ResolvableProfile.createUnresolved(entry.folder()))
					.component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.PROFILE, true))
					.component(DataComponents.EQUIPPABLE, equippable)
					.component(DataComponents.LORE, grayLore("tooltip.bcs_furnishings.ball_head"))));
			BLOCKS.add(block);
			ITEMS.add(item);
			registeredBlocks.add(block);
		}

		BLOCK_ENTITY = Registry.register(
				BuiltInRegistries.BLOCK_ENTITY_TYPE,
				BcsFurnishings.id("ball_head"),
				FabricBlockEntityTypeBuilder.create(BallHeadBlockEntity::new, registeredBlocks.toArray(Block[]::new)).build()
		);

		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY, FabricItemGroup.builder()
				.title(Component.translatable("itemGroup.bcs_furnishings.dolls_phase_2"))
				.icon(() -> new ItemStack(ITEMS.getFirst()))
				.displayItems((parameters, output) -> {
					for (BallHeadItem item : ITEMS) {
						output.accept(item);
					}
					for (DollBlockItem item : DollBlocks.phase2Items()) {
						output.accept(item);
					}
					for (FashionItem item : FashionItems.items()) {
						output.accept(item);
					}
				})
				.build());
	}

	public static List<BallHeadItem> items() {
		return Collections.unmodifiableList(ITEMS);
	}

	public static List<BallHeadBlock> blocks() {
		return Collections.unmodifiableList(BLOCKS);
	}

	public static Set<String> playerNames() {
		Set<String> names = new LinkedHashSet<>();
		for (DollEntry entry : BallDollCatalog.ENTRIES) {
			names.add(entry.folder());
		}
		return Collections.unmodifiableSet(names);
	}

	private static ItemLore grayLore(String key) {
		List<Component> lines = List.of(Component.translatable(key).withStyle(ChatFormatting.GRAY));
		return new ItemLore(lines, lines);
	}
}
