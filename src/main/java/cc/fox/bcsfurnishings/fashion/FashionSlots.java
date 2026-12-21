package cc.fox.bcsfurnishings.fashion;

import dev.emi.trinkets.api.TrinketInventory;
import dev.emi.trinkets.api.TrinketsApi;
import java.util.Map;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

public final class FashionSlots {
	private static final EquipmentSlot[] MIX_SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};

	private FashionSlots() {
	}

	public static TrinketInventory cosmetic(LivingEntity entity, EquipmentSlot slot) {
		return TrinketsApi.getTrinketComponent(entity)
				.map(component -> {
					Map<String, TrinketInventory> group = component.getInventory().get(slot.getName());
					if (group == null) {
						return null;
					}
					TrinketInventory cosmetic = group.get("cosmetic");
					if (cosmetic == null || cosmetic.getContainerSize() < 1) {
						return null;
					}
					return cosmetic;
				})
				.orElse(null);
	}

	public static boolean hasFullSet(LivingEntity entity) {
		TrinketInventory chest = cosmetic(entity, EquipmentSlot.CHEST);
		return chest != null && FashionCatalog.isFullSet(chest.getItem(0));
	}

	public static boolean canWearWithCurrentSet(LivingEntity entity, FashionEntry entry) {
		if (entry.fullSet() || entry.slot() == EquipmentSlot.CHEST) {
			return true;
		}
		return !hasFullSet(entity);
	}

	public static void ejectMixFashion(Player player) {
		for (EquipmentSlot slot : MIX_SLOTS) {
			TrinketInventory inventory = cosmetic(player, slot);
			if (inventory == null) {
				continue;
			}
			ItemStack worn = inventory.getItem(0);
			if (worn.isEmpty() || !worn.is(FashionTags.ITEMS)) {
				continue;
			}
			inventory.setItem(0, ItemStack.EMPTY);
			inventory.markUpdate();
			player.getInventory().placeItemBackInInventory(worn);
		}
	}

	public static InteractionResult equipToCosmetic(
			Level level,
			Player player,
			InteractionHand hand,
			EquipmentSlot slot,
			boolean fullSet,
			boolean checkSetRule,
			@Nullable FashionEntry fashionEntry,
			SoundEvent equipSound
	) {
		ItemStack held = player.getItemInHand(hand);
		TrinketInventory cosmetic = cosmetic(player, slot);
		if (cosmetic == null || held.isEmpty()) {
			return InteractionResult.FAIL;
		}
		if (EnchantmentHelper.has(held, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) {
			playFail(level, player);
			return InteractionResult.FAIL;
		}
		if (checkSetRule && fashionEntry != null && !canWearWithCurrentSet(player, fashionEntry)) {
			playFail(level, player);
			return InteractionResult.FAIL;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		ItemStack equipped = cosmetic.getItem(0).copy();
		ItemStack toWear = player.hasInfiniteMaterials() ? held.copyWithCount(1) : held.split(1);
		cosmetic.setItem(0, toWear);
		cosmetic.markUpdate();
		if (fullSet) {
			ejectMixFashion(player);
		}

		ItemStack resultInHand;
		if (!equipped.isEmpty()) {
			if (held.isEmpty()) {
				resultInHand = equipped;
			} else {
				player.getInventory().placeItemBackInInventory(equipped);
				resultInHand = held;
			}
		} else {
			resultInHand = held.isEmpty() ? ItemStack.EMPTY : held;
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), equipSound, SoundSource.PLAYERS, 1.0F, 1.0F);
		return InteractionResult.SUCCESS.heldItemTransformedTo(resultInHand);
	}

	private static void playFail(Level level, Player player) {
		if (level.isClientSide()) {
			return;
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0F, 1.0F);
	}
}
