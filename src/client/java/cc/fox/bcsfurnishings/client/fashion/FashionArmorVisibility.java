package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.doll.DollTags;
import cc.fox.bcsfurnishings.fashion.FashionAttachments;
import cc.fox.bcsfurnishings.fashion.FashionTags;
import cc.fox.bcsfurnishings.head.BallTags;
import io.github.apace100.cosmetic_armor.CosmeticArmor;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class FashionArmorVisibility {
	public static final RenderStateDataKey<Boolean> HIDE = RenderStateDataKey.create(() -> "bcs_furnishings:hide_armor");

	private FashionArmorVisibility() {
	}

	public static void apply(LivingEntity entity, HumanoidRenderState state) {
		boolean hide = FashionAttachments.hideArmor(entity);
		state.setData(HIDE, hide);
		if (hide) {
			state.headEquipment = ItemStack.EMPTY;
			state.chestEquipment = ItemStack.EMPTY;
			state.legsEquipment = ItemStack.EMPTY;
			state.feetEquipment = ItemStack.EMPTY;
			return;
		}
		state.headEquipment = visibleArmor(entity, EquipmentSlot.HEAD, state.headEquipment);
		state.chestEquipment = visibleArmor(entity, EquipmentSlot.CHEST, state.chestEquipment);
		state.legsEquipment = visibleArmor(entity, EquipmentSlot.LEGS, state.legsEquipment);
		state.feetEquipment = visibleArmor(entity, EquipmentSlot.FEET, state.feetEquipment);
	}

	private static ItemStack visibleArmor(LivingEntity entity, EquipmentSlot slot, ItemStack current) {
		ItemStack real = entity.getItemBySlot(slot);
		if (real.isEmpty()) {
			return current;
		}
		ItemStack cosmetic = CosmeticArmor.getCosmeticArmor(entity, slot);
		if (cosmetic.is(FashionTags.ITEMS) || cosmetic.is(DollTags.ITEMS) || cosmetic.is(BallTags.ITEMS)) {
			return real;
		}
		return current;
	}
}
