package cc.fox.bcsfurnishings.statue;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.doll.DollTags;
import cc.fox.bcsfurnishings.fashion.FashionCatalog;
import cc.fox.bcsfurnishings.fashion.FashionEntry;
import cc.fox.bcsfurnishings.fashion.FashionKind;
import cc.fox.bcsfurnishings.head.BallTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.equipment.Equippable;
import org.jspecify.annotations.Nullable;

public final class PlayerStatueEquipmentRules {
	public static final TagKey<Item> STATUE_HAND_ITEMS = TagKey.create(Registries.ITEM, BcsFurnishings.id("statue_hand_items"));

	private PlayerStatueEquipmentRules() {
	}

	public static boolean isBlockedDecor(ItemStack stack) {
		return stack.is(DollTags.ITEMS)
				|| stack.is(BallTags.ITEMS)
				|| PlayerStatueBlocks.isStatue(stack);
	}

	public static @Nullable EquipmentSlot resolveArmorSlot(ItemStack stack) {
		if (stack.isEmpty() || isBlockedDecor(stack)) {
			return null;
		}
		FashionEntry fashion = FashionCatalog.of(stack);
		if (fashion != null && (fashion.kind() == FashionKind.TEXTURE || fashion.kind() == FashionKind.MODEL)) {
			return switch (fashion.slot()) {
				case HEAD, CHEST, LEGS, FEET -> fashion.slot();
				default -> null;
			};
		}
		if (stack.is(Items.CARVED_PUMPKIN) || stack.is(ItemTags.SKULLS)) {
			return EquipmentSlot.HEAD;
		}
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		if (equippable == null || !equippable.slot().isArmor() || equippable.assetId().isEmpty() || stack.has(DataComponents.GLIDER)) {
			return null;
		}
		return switch (equippable.slot()) {
			case HEAD, CHEST, LEGS, FEET -> equippable.slot();
			default -> null;
		};
	}

	public static boolean canHoldInHand(ItemStack stack) {
		if (stack.isEmpty() || isBlockedDecor(stack) || resolveArmorSlot(stack) != null) {
			return false;
		}
		Item item = stack.getItem();
		if (item instanceof DyeItem
				|| stack.is(Items.WATER_BUCKET)
				|| stack.is(Items.GLOW_INK_SAC)
				|| stack.is(Items.NAME_TAG)) {
			return false;
		}
		if (stack.has(DataComponents.WEAPON)
				|| stack.has(DataComponents.TOOL)
				|| stack.has(DataComponents.PIERCING_WEAPON)
				|| stack.has(DataComponents.KINETIC_WEAPON)) {
			return true;
		}
		if (stack.is(ItemTags.SWORDS)
				|| stack.is(ItemTags.AXES)
				|| stack.is(ItemTags.PICKAXES)
				|| stack.is(ItemTags.SHOVELS)
				|| stack.is(ItemTags.HOES)
				|| stack.is(ItemTags.SPEARS)
				|| stack.is(ItemTags.WEAPON_ENCHANTABLE)
				|| stack.is(ItemTags.MELEE_WEAPON_ENCHANTABLE)
				|| stack.is(ItemTags.BOW_ENCHANTABLE)
				|| stack.is(ItemTags.CROSSBOW_ENCHANTABLE)
				|| stack.is(ItemTags.TRIDENT_ENCHANTABLE)
				|| stack.is(ItemTags.MACE_ENCHANTABLE)
				|| stack.is(ItemTags.FISHING_ENCHANTABLE)
				|| stack.is(STATUE_HAND_ITEMS)) {
			return true;
		}
		return item instanceof ShieldItem
				|| item instanceof ProjectileWeaponItem
				|| item instanceof FishingRodItem
				|| item instanceof SpyglassItem
				|| item instanceof BrushItem
				|| item instanceof ShearsItem
				|| item instanceof FlintAndSteelItem
				|| item instanceof MaceItem
				|| item instanceof TridentItem
				|| stack.is(Items.TOTEM_OF_UNDYING)
				|| stack.is(Items.COMPASS)
				|| stack.is(Items.RECOVERY_COMPASS)
				|| stack.is(Items.CLOCK)
				|| stack.is(Items.GOAT_HORN)
				|| stack.is(Items.CARROT_ON_A_STICK)
				|| stack.is(Items.WARPED_FUNGUS_ON_A_STICK)
				|| stack.is(Items.LEAD)
				|| stack.is(Items.BUCKET)
				|| stack.is(Items.LAVA_BUCKET)
				|| stack.is(Items.MILK_BUCKET)
				|| stack.is(Items.POWDER_SNOW_BUCKET)
				|| stack.is(Items.WRITABLE_BOOK)
				|| stack.is(Items.WRITTEN_BOOK)
				|| stack.is(Items.FIREWORK_ROCKET)
				|| stack.is(Items.TORCH)
				|| stack.is(Items.SOUL_TORCH)
				|| stack.is(Items.REDSTONE_TORCH)
				|| stack.is(Items.LANTERN)
				|| stack.is(Items.SOUL_LANTERN)
				|| stack.is(Items.BONE_MEAL)
				|| stack.is(Items.WIND_CHARGE)
				|| stack.is(Items.ENDER_PEARL)
				|| stack.is(Items.ENDER_EYE)
				|| stack.is(Items.FIRE_CHARGE);
	}
}
