package cc.fox.bcsfurnishings.notice;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.headgenerator.HeadGeneratorBlocks;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class NoticeBlocks {
	public static EntityType<NoticePaperEntity> ENTITY;
	public static NoticePaperItem ITEM;
	public static RecipeSerializer<NoticePaperCloningRecipe> CLONING;

	private NoticeBlocks() {
	}

	public static void register() {
		NoticeComponents.register();

		ResourceKey<EntityType<?>> entityKey = ResourceKey.create(Registries.ENTITY_TYPE, BcsFurnishings.id("notice_paper"));
		ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, entityKey, EntityType.Builder
				.<NoticePaperEntity>of(NoticePaperEntity::new, MobCategory.MISC)
				.sized(0.75F, 0.875F)
				.eyeHeight(0.0F)
				.clientTrackingRange(10)
				.updateInterval(Integer.MAX_VALUE)
				.noSummon()
				.noLootTable()
				.build(entityKey));

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, BcsFurnishings.id("notice_paper"));
		ITEM = Registry.register(BuiltInRegistries.ITEM, itemKey, new NoticePaperItem(new Item.Properties()
				.setId(itemKey)
				.stacksTo(64)
		));
		CLONING = Registry.register(
				BuiltInRegistries.RECIPE_SERIALIZER,
				BcsFurnishings.id("notice_paper_cloning"),
				new CustomRecipe.Serializer<>(NoticePaperCloningRecipe::new)
		);

		PayloadTypeRegistry.playC2S().register(SealNoticePayload.TYPE, SealNoticePayload.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(SaveNoticeDraftPayload.TYPE, SaveNoticeDraftPayload.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(ReadNoticePayload.TYPE, ReadNoticePayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(OpenNoticeReadPayload.TYPE, OpenNoticeReadPayload.STREAM_CODEC);

		ServerPlayNetworking.registerGlobalReceiver(SealNoticePayload.TYPE, (payload, context) ->
				NoticeWriting.seal(context.player(), payload.offhand(), payload.slot(), payload.title(), payload.body()));
		ServerPlayNetworking.registerGlobalReceiver(SaveNoticeDraftPayload.TYPE, (payload, context) ->
				NoticeWriting.saveDraft(context.player(), payload.offhand(), payload.slot(), payload.title(), payload.body()));
		ServerPlayNetworking.registerGlobalReceiver(ReadNoticePayload.TYPE, (payload, context) -> {
			var player = context.player();
			if (!(player.level().getEntity(payload.entityId()) instanceof NoticePaperEntity entity)) {
				return;
			}
			if (player.distanceToSqr(entity) > 64.0) {
				return;
			}
			entity.addReader(player.getUUID());
		});

		ItemGroupEvents.modifyEntriesEvent(HeadGeneratorBlocks.TAB_KEY).register(entries -> entries.accept(ITEM));
	}
}
