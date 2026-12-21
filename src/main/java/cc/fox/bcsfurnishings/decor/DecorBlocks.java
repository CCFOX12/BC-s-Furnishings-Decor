package cc.fox.bcsfurnishings.decor;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.headgenerator.HeadGeneratorBlocks;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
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
	public static BlockItem RED_FAIRY_LIGHT_ITEM;
	public static BlockItem GREEN_FAIRY_LIGHT_ITEM;
	public static BlockItem YELLOW_FAIRY_LIGHT_ITEM;
	public static BlockItem WHITE_FAIRY_LIGHT_ITEM;

	public static final Map<DisplayStandMaterial, DisplayStandBlock> DISPLAY_STANDS = new EnumMap<>(DisplayStandMaterial.class);
	public static final Map<DisplayStandMaterial, BlockItem> DISPLAY_STAND_ITEMS = new EnumMap<>(DisplayStandMaterial.class);
	public static BlockEntityType<DisplayStandBlockEntity> DISPLAY_STAND_ENTITY;

	private DecorBlocks() {
	}

	public static void register() {
		RED_FAIRY_LIGHT = registerFairyLight("red_fairy_light", MapColor.COLOR_RED);
		GREEN_FAIRY_LIGHT = registerFairyLight("green_fairy_light", MapColor.COLOR_GREEN);
		YELLOW_FAIRY_LIGHT = registerFairyLight("yellow_fairy_light", MapColor.COLOR_YELLOW);
		WHITE_FAIRY_LIGHT = registerFairyLight("white_fairy_light", MapColor.SNOW);
		RED_FAIRY_LIGHT_ITEM = registerBlockItem("red_fairy_light", RED_FAIRY_LIGHT);
		GREEN_FAIRY_LIGHT_ITEM = registerBlockItem("green_fairy_light", GREEN_FAIRY_LIGHT);
		YELLOW_FAIRY_LIGHT_ITEM = registerBlockItem("yellow_fairy_light", YELLOW_FAIRY_LIGHT);
		WHITE_FAIRY_LIGHT_ITEM = registerBlockItem("white_fairy_light", WHITE_FAIRY_LIGHT);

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
			stand.applyConfig(payload.spinSpeed(), payload.heightOffset(), payload.baseYawDeg());
		}
	}

	private static FairyLightBlock registerFairyLight(String id, MapColor mapColor) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, BcsFurnishings.id(id));
		return Registry.register(BuiltInRegistries.BLOCK, key, new FairyLightBlock(
				BlockBehaviour.Properties.of()
						.setId(key)
						.mapColor(mapColor)
						.sound(SoundType.RESIN)
						.instabreak()
						.lightLevel(state -> FAIRY_LIGHT_LEVEL)
						.noCollision()
						.noOcclusion()
						.pushReaction(PushReaction.DESTROY)
						.isSuffocating((state, getter, pos) -> false)
						.isViewBlocking((state, getter, pos) -> false)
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
