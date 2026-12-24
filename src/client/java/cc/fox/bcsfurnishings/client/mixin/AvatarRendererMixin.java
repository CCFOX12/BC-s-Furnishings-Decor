package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.doll.DollClientData;
import cc.fox.bcsfurnishings.client.fashion.FashionArmorVisibility;
import cc.fox.bcsfurnishings.client.fashion.FashionHeadFeatureRenderer;
import cc.fox.bcsfurnishings.client.fashion.FashionSkinCache;
import cc.fox.bcsfurnishings.client.head.BallClientData;
import cc.fox.bcsfurnishings.fashion.FashionModelItem;
import cc.fox.bcsfurnishings.doll.DollTags;
import cc.fox.bcsfurnishings.fashion.FashionTags;
import cc.fox.bcsfurnishings.head.BallTags;
import io.github.apace100.cosmetic_armor.CosmeticArmor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Player extract: hide vanilla head item when a doll/fashion is in the cosmetic
 * head slot, then fill {@link DollClientData#HEAD_DOLL_STATE} for the head
 * feature. Also applies fashion armor hide / skin overlay (still live while
 * {@code FashionShipping.VISIBLE} is false so leftover stacks render).
 * {@link cc.fox.bcsfurnishings.client.mixin.LivingEntityRendererMixin} runs
 * first via {@code super} and already clears {@code headItem} for dolls.
 */
@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL")
	)
	private void bcsfurnishings$extractHeadDoll(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		Minecraft minecraft = Minecraft.getInstance();
		boolean hideFirstPerson = minecraft.player == entity
				&& minecraft.options.getCameraType().isFirstPerson()
				&& !(minecraft.screen instanceof AbstractContainerScreen<?>);
		state.setData(DollClientData.HIDE_HEAD_DOLL, hideFirstPerson);
		state.setData(DollClientData.HEAD_DOLL_STATE, null);
		state.setData(DollClientData.HEAD_DOLL_TRANSFORM, null);
		state.setData(BallClientData.HEAD_BALL_STATE, null);
		state.setData(BallClientData.SIT_ON_CROWN, Boolean.FALSE);
		state.setData(FashionHeadFeatureRenderer.HEAD_FASHION_MODEL, null);

		ItemStack cosmetic = CosmeticArmor.getCosmeticArmor(entity, EquipmentSlot.HEAD);
		ItemStack helmet = entity.getItemBySlot(EquipmentSlot.HEAD);
		if (cosmetic.is(DollTags.ITEMS)) {
			ItemStackRenderState dollState = new ItemStackRenderState();
			minecraft.getItemModelResolver().updateForLiving(dollState, cosmetic, ItemDisplayContext.HEAD, entity);
			state.setData(DollClientData.HEAD_DOLL_STATE, dollState);
			state.setData(DollClientData.HEAD_DOLL_TRANSFORM, DollClientData.headTransformFor(cosmetic));
			state.headItem.clear();
			state.wornHeadType = null;
		} else if (cosmetic.getItem() instanceof FashionModelItem modelItem) {
			state.setData(FashionHeadFeatureRenderer.HEAD_FASHION_MODEL, modelItem);
			state.headItem.clear();
			state.wornHeadType = null;
		} else if (cosmetic.is(FashionTags.ITEMS)) {
			state.headItem.clear();
			state.wornHeadType = null;
		} else {
			boolean cosmeticBall = cosmetic.is(BallTags.ITEMS);
			ItemStack ball = cosmeticBall ? cosmetic : (helmet.is(BallTags.ITEMS) ? helmet : ItemStack.EMPTY);
			if (!ball.isEmpty()) {
				ItemStackRenderState ballState = new ItemStackRenderState();
				minecraft.getItemModelResolver().updateForLiving(ballState, ball, ItemDisplayContext.HEAD, entity);
				state.setData(BallClientData.HEAD_BALL_STATE, ballState);
				state.setData(BallClientData.SIT_ON_CROWN, cosmeticBall);
				state.headItem.clear();
				state.wornHeadType = null;
			}
		}
		FashionArmorVisibility.apply(entity, state);
		FashionSkinCache.apply(entity, state);
	}
}
