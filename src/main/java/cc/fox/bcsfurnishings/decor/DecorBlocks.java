package cc.fox.bcsfurnishings.decor;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.headgenerator.HeadGeneratorBlocks;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

public final class DecorBlocks {
	public static final int FAIRY_LIGHT_LEVEL = 6;
	public static final int RED_FAIRY_LIGHT_COLOR = 0xFF0000;
	public static final int GREEN_FAIRY_LIGHT_COLOR = 0x5BFF00;
	public static final int YELLOW_FAIRY_LIGHT_COLOR = 0xFFE800;
	public static final int WHITE_FAIRY_LIGHT_COLOR = 0xF5F5F5;

	public static FairyLightBlock RED_FAIRY_LIGHT;
	public static FairyLightBlock GREEN_FAIRY_LIGHT;
	public static FairyLightBlock YELLOW_FAIRY_LIGHT;
	public static FairyLightBlock WHITE_FAIRY_LIGHT;
	public static FairyLightItem RED_FAIRY_LIGHT_ITEM;
	public static FairyLightItem GREEN_FAIRY_LIGHT_ITEM;
	public static FairyLightItem YELLOW_FAIRY_LIGHT_ITEM;
	public static FairyLightItem WHITE_FAIRY_LIGHT_ITEM;
	public static EntityType<FairyLightEntity> FAIRY_LIGHT_ENTITY;

	public static final Map<DisplayStandMaterial, DisplayStandBlock> DISPLAY_STANDS = new EnumMap<>(DisplayStandMaterial.class);
	public static final Map<DisplayStandMaterial, BlockItem> DISPLAY_STAND_ITEMS = new EnumMap<>(DisplayStandMaterial.class);
	public static BlockEntityType<DisplayStandBlockEntity> DISPLAY_STAND_ENTITY;
	public static MenuType<DisplayStandMenu> DISPLAY_STAND_MENU;
	public static EntityType<FenceLeadKnotEntity> FENCE_LEAD_KNOT;

	private DecorBlocks() {
	}

	public static void register() {
		RED_FAIRY_LIGHT = registerFairyLight(FairyLightColor.RED);
		GREEN_FAIRY_LIGHT = registerFairyLight(FairyLightColor.GREEN);
		YELLOW_FAIRY_LIGHT = registerFairyLight(FairyLightColor.YELLOW);
		WHITE_FAIRY_LIGHT = registerFairyLight(FairyLightColor.WHITE);
		RED_FAIRY_LIGHT_ITEM = registerFairyLightItem(FairyLightColor.RED);
		GREEN_FAIRY_LIGHT_ITEM = registerFairyLightItem(FairyLightColor.GREEN);
		YELLOW_FAIRY_LIGHT_ITEM = registerFairyLightItem(FairyLightColor.YELLOW);
		WHITE_FAIRY_LIGHT_ITEM = registerFairyLightItem(FairyLightColor.WHITE);

		ResourceKey<EntityType<?>> fairyLightKey = ResourceKey.create(Registries.ENTITY_TYPE, BcsFurnishings.id("fairy_light"));
		FAIRY_LIGHT_ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, fairyLightKey, EntityType.Builder
				.<FairyLightEntity>of(FairyLightEntity::new, MobCategory.MISC)
				.sized(0.5F, 0.5F)
				.clientTrackingRange(5)
				.updateInterval(Integer.MAX_VALUE)
				.noSummon()
				.noLootTable()
				.build(fairyLightKey));

		DisplayStandBlock[] stands = new DisplayStandBlock[DisplayStandMaterial.values().length];
		int index = 0;
		for (DisplayStandMaterial material : DisplayStandMaterial.values()) {
			DisplayStandBlock block = registerDisplayStand(material);
			DISPLAY_STANDS.put(material, block);
			DISPLAY_STAND_ITEMS.put(material, registerBlockItem(material.blockId(), block));
			stands[index++] = block;
		}
		DISPLAY_STAND_ENTITY = Registry.register(
				BuiltInRegistries.BLOCK_ENTITY_TYPE,
				BcsFurnishings.id("display_stand"),
				FabricBlockEntityTypeBuilder.create(DisplayStandBlockEntity::new, stands).build()
		);
		DISPLAY_STAND_MENU = Registry.register(
				BuiltInRegistries.MENU,
				BcsFurnishings.id("display_stand"),
				new ExtendedScreenHandlerType<>(DisplayStandMenu::new, BlockPos.STREAM_CODEC)
		);

		PayloadTypeRegistry.playC2S().register(DisplayStandConfigC2SPayload.TYPE, DisplayStandConfigC2SPayload.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DisplayStandConfigC2SPayload.TYPE, (payload, context) ->
				applyConfigPacket(context.player(), payload));

		ItemGroupEvents.modifyEntriesEvent(HeadGeneratorBlocks.TAB_KEY).register(entries -> {
			entries.accept(RED_FAIRY_LIGHT_ITEM);
			entries.accept(GREEN_FAIRY_LIGHT_ITEM);
			entries.accept(YELLOW_FAIRY_LIGHT_ITEM);
			entries.accept(WHITE_FAIRY_LIGHT_ITEM);
			for (BlockItem item : DISPLAY_STAND_ITEMS.values()) {
				entries.accept(item);
			}
		});

		ResourceKey<EntityType<?>> entityKey = ResourceKey.create(Registries.ENTITY_TYPE, BcsFurnishings.id("fence_lead_knot"));
		FENCE_LEAD_KNOT = Registry.register(BuiltInRegistries.ENTITY_TYPE, entityKey, EntityType.Builder
				.<FenceLeadKnotEntity>of(FenceLeadKnotEntity::new, MobCategory.MISC)
				.sized(0.375F, 0.5F)
				.eyeHeight(0.0625F)
				.clientTrackingRange(5)
				.updateInterval(Integer.MAX_VALUE)
				.noSummon()
				.noLootTable()
				.build(entityKey));
		FenceLeadManager.register();
	}

	public static FairyLightBlock[] fairyLights() {
		return new FairyLightBlock[] {RED_FAIRY_LIGHT, GREEN_FAIRY_LIGHT, YELLOW_FAIRY_LIGHT, WHITE_FAIRY_LIGHT};
	}

	private static void applyConfigPacket(ServerPlayer player, DisplayStandConfigC2SPayload payload) {
		BlockPos pos = payload.pos();
		if (player.distanceToSqr(pos.getCenter()) > 64.0) {
			return;
		}
		Level level = player.level();
		if (!level.isLoaded(pos)) {
			return;
		}
		if (level.getBlockEntity(pos) instanceof DisplayStandBlockEntity stand) {
			stand.applyConfig(payload.spinSpeed(), payload.heightOffset(), payload.baseYawDeg(), payload.isolated());
		}
	}

	private static FairyLightBlock registerFairyLight(FairyLightColor color) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, BcsFurnishings.id(color.id()));
		return Registry.register(BuiltInRegistries.BLOCK, key, new FairyLightBlock(
				BlockBehaviour.Properties.of()
						.setId(key)
						.mapColor(color.mapColor())
						.sound(SoundType.RESIN)
						.instabreak()
						.lightLevel(state -> FAIRY_LIGHT_LEVEL)
						.noCollision()
						.noOcclusion()
						.pushReaction(PushReaction.DESTROY)
						.isSuffocating((state, getter, pos) -> false)
						.isViewBlocking((state, getter, pos) -> false),
				color
		));
	}

	private static FairyLightItem registerFairyLightItem(FairyLightColor color) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BcsFurnishings.id(color.id()));
		return Registry.register(BuiltInRegistries.ITEM, key, new FairyLightItem(color, new Item.Properties()
				.setId(key)
				.useBlockDescriptionPrefix()
				.stacksTo(64)
		));
	}

	private static DisplayStandBlock registerDisplayStand(DisplayStandMaterial material) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, BcsFurnishings.id(material.blockId()));
		return Registry.register(BuiltInRegistries.BLOCK, key, new DisplayStandBlock(
				BlockBehaviour.Properties.of()
						.setId(key)
						.mapColor(material.mapColor())
						.sound(material.soundType())
						.strength(1.5F)
						.noOcclusion()
						.isSuffocating((state, getter, pos) -> false)
						.isViewBlocking((state, getter, pos) -> false)
		));
	}

	private static BlockItem registerBlockItem(String id, Block block) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BcsFurnishings.id(id));
		return Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(block, new Item.Properties()
				.setId(key)
				.useBlockDescriptionPrefix()
				.stacksTo(64)
		));
	}
}
