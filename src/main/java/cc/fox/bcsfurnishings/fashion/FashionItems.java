package cc.fox.bcsfurnishings.fashion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.Equippable;

public final class FashionItems {
	private static final List<FashionItem> ITEMS = new ArrayList<>();
	private static final ItemLore COSMETIC_LORE = grayLore("tooltip.bcs_furnishings.fashion_cosmetic");

	private FashionItems() {
	}

	public static void register() {
		FashionAttachments.register();
		PayloadTypeRegistry.playC2S().register(HideArmorPayload.TYPE, HideArmorPayload.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(HideArmorPayload.TYPE, (payload, context) -> {
			if (FashionAttachments.hideArmor(context.player()) == payload.hide()) {
				return;
			}
			context.player().setAttached(FashionAttachments.HIDE_ARMOR, payload.hide());
		});

		for (FashionEntry entry : FashionCatalog.ENTRIES) {
			ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, entry.identifier());
			Item.Properties properties = new Item.Properties()
					.setId(itemKey)
					.stacksTo(64)
					.component(DataComponents.EQUIPPABLE, Equippable.builder(entry.slot())
							.setEquipSound(SoundEvents.ARMOR_EQUIP_GENERIC)
							.setDispensable(false)
							.setSwappable(false)
							.setDamageOnHurt(false)
							.build())
					.component(DataComponents.LORE, COSMETIC_LORE);
			FashionItem item = switch (entry.kind()) {
				case TEXTURE -> new FashionItem(entry, properties);
				case MODEL -> new FashionModelItem(entry, properties);
			};
			Registry.register(BuiltInRegistries.ITEM, itemKey, item);
			ITEMS.add(item);
		}
	}

	public static List<FashionItem> items() {
		return Collections.unmodifiableList(ITEMS);
	}

	private static ItemLore grayLore(String key) {
		List<Component> lines = List.of(Component.translatable(key).withStyle(ChatFormatting.GRAY));
		return new ItemLore(lines, lines);
	}
}
