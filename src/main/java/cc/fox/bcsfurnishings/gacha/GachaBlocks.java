package cc.fox.bcsfurnishings.gacha;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.headgenerator.HeadGeneratorBlocks;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

public final class GachaBlocks {
	public static GachaMachineBlock MACHINE;
	public static GachaMachineBlockItem MACHINE_ITEM;
	public static BlockEntityType<GachaMachineBlockEntity> MACHINE_ENTITY;
	public static GachaCapsuleBlock CAPSULE;
	public static GachaCapsuleItem CAPSULE_ITEM;
	public static LotteryTicketItem TICKET;

	private GachaBlocks() {
	}

	public static void register() {
		ResourceKey<Block> machineBlockKey = ResourceKey.create(Registries.BLOCK, BcsFurnishings.id("gacha_machine"));
		MACHINE = Registry.register(BuiltInRegistries.BLOCK, machineBlockKey, new GachaMachineBlock(
				BlockBehaviour.Properties.of()
						.setId(machineBlockKey)
						.mapColor(MapColor.METAL)
						.sound(SoundType.METAL)
						.strength(3.5F)
						.requiresCorrectToolForDrops()
						.noOcclusion()
						.pushReaction(PushReaction.BLOCK)
						.isSuffocating((state, getter, pos) -> false)
						.isViewBlocking((state, getter, pos) -> false)
		));
		ResourceKey<Item> machineItemKey = ResourceKey.create(Registries.ITEM, BcsFurnishings.id("gacha_machine"));
		MACHINE_ITEM = Registry.register(BuiltInRegistries.ITEM, machineItemKey, new GachaMachineBlockItem(
				MACHINE,
				new Item.Properties()
						.setId(machineItemKey)
						.useBlockDescriptionPrefix()
						.stacksTo(64)
						.component(DataComponents.LORE, grayLore("tooltip.bcs_furnishings.gacha_machine"))
		));
		MACHINE_ENTITY = Registry.register(
				BuiltInRegistries.BLOCK_ENTITY_TYPE,
				BcsFurnishings.id("gacha_machine"),
				FabricBlockEntityTypeBuilder.create(GachaMachineBlockEntity::new, MACHINE).build()
		);

		ResourceKey<Block> capsuleBlockKey = ResourceKey.create(Registries.BLOCK, BcsFurnishings.id("gacha_capsule"));
		CAPSULE = Registry.register(BuiltInRegistries.BLOCK, capsuleBlockKey, new GachaCapsuleBlock(
				BlockBehaviour.Properties.of()
						.setId(capsuleBlockKey)
						.mapColor(state -> state.getValue(GachaCapsuleBlock.COLOR).mapColor())
						.sound(SoundType.GLASS)
						.strength(0.3F)
						.noOcclusion()
						.noLootTable()
						.pushReaction(PushReaction.DESTROY)
						.isSuffocating((state, getter, pos) -> false)
						.isViewBlocking((state, getter, pos) -> false)
		));
		ResourceKey<Item> capsuleItemKey = ResourceKey.create(Registries.ITEM, BcsFurnishings.id("gacha_capsule"));
		CAPSULE_ITEM = Registry.register(BuiltInRegistries.ITEM, capsuleItemKey, new GachaCapsuleItem(
				CAPSULE,
				new Item.Properties()
						.setId(capsuleItemKey)
						.useBlockDescriptionPrefix()
						.stacksTo(64)
						.component(DataComponents.BLOCK_STATE, colorState(GachaCapsuleColor.YELLOW))
						.component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.BLOCK_STATE, true))
						.component(DataComponents.LORE, grayLore("tooltip.bcs_furnishings.gacha_capsule"))
		));

		ResourceKey<Item> ticketKey = ResourceKey.create(Registries.ITEM, BcsFurnishings.id("lottery_ticket"));
		TICKET = Registry.register(BuiltInRegistries.ITEM, ticketKey, new LotteryTicketItem(new Item.Properties()
				.setId(ticketKey)
				.stacksTo(64)
				.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
				.component(DataComponents.LORE, grayLore("tooltip.bcs_furnishings.lottery_ticket"))
		));

		ItemGroupEvents.modifyEntriesEvent(HeadGeneratorBlocks.TAB_KEY).register(entries -> {
			entries.accept(MACHINE_ITEM);
			entries.accept(TICKET);
			for (GachaCapsuleColor color : GachaCapsuleColor.values()) {
				entries.accept(capsuleStack(color));
			}
		});

		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			if (!source.isBuiltin()) {
				return;
			}
			float chance = ticketChance(key);
			if (chance <= 0.0F) {
				return;
			}
			tableBuilder.withPool(LootPool.lootPool()
					.setRolls(ConstantValue.exactly(1.0F))
					.when(LootItemRandomChanceCondition.randomChance(chance))
					.add(LootItem.lootTableItem(TICKET)));
		});

		GachaLoot.buildPools();
	}

	public static ItemStack capsuleStack(GachaCapsuleColor color) {
		ItemStack stack = new ItemStack(CAPSULE_ITEM);
		stack.set(DataComponents.BLOCK_STATE, colorState(color));
		return stack;
	}

	private static BlockItemStateProperties colorState(GachaCapsuleColor color) {
		return BlockItemStateProperties.EMPTY.with(GachaCapsuleBlock.COLOR, color);
	}

	private static float ticketChance(ResourceKey<?> key) {
		if (BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS.equals(key)) {
			return 0.25F;
		}
		if (BuiltInLootTables.FISHING_TREASURE.equals(key)) {
			return 1.0F / 6.0F;
		}
		if (BuiltInLootTables.DESERT_PYRAMID_ARCHAEOLOGY.equals(key)
				|| BuiltInLootTables.DESERT_WELL_ARCHAEOLOGY.equals(key)
				|| BuiltInLootTables.OCEAN_RUIN_COLD_ARCHAEOLOGY.equals(key)
				|| BuiltInLootTables.OCEAN_RUIN_WARM_ARCHAEOLOGY.equals(key)
				|| BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_RARE.equals(key)) {
			return 1.0F / 12.0F;
		}
		return 0.0F;
	}

	private static ItemLore grayLore(String key) {
		List<Component> lines = List.of(Component.translatable(key).withStyle(ChatFormatting.GRAY));
		return new ItemLore(lines, lines);
	}
}
