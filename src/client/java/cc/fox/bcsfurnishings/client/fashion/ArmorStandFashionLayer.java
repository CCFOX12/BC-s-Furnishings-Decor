package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.fashion.FashionCatalog;
import cc.fox.bcsfurnishings.fashion.FashionEntry;
import cc.fox.bcsfurnishings.fashion.FashionKind;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.armorstand.ArmorStandArmorModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class ArmorStandFashionLayer extends RenderLayer<ArmorStandRenderState, ArmorStandArmorModel> {
	public static final RenderStateDataKey<Identifier> ARMOR_STAND_FASHION_TEXTURE =
			RenderStateDataKey.create(() -> "bcs_furnishings:armor_stand_fashion");
	private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
	};
	private final ArmorStandFashionModel fashionModel;

	public ArmorStandFashionLayer(
			RenderLayerParent<ArmorStandRenderState, ArmorStandArmorModel> parent,
			EntityModelSet models
	) {
		super(parent);
		this.fashionModel = new ArmorStandFashionModel(models.bakeLayer(ModelLayers.PLAYER));
	}

	public static void extract(ArmorStand entity, ArmorStandRenderState state) {
		state.setData(ARMOR_STAND_FASHION_TEXTURE, null);
		ItemStack[] pieces = new ItemStack[SLOTS.length];
		int count = 0;
		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack stack = entity.getItemBySlot(SLOTS[i]);
			FashionEntry entry = FashionCatalog.of(stack);
			if (entry != null && entry.kind() == FashionKind.TEXTURE) {
				pieces[i] = stack;
				count++;
			} else {
				pieces[i] = ItemStack.EMPTY;
			}
		}
		if (count == 0) {
			return;
		}
		state.setData(ARMOR_STAND_FASHION_TEXTURE, FashionSkinCache.clothingTexture(pieces, false));
	}

	@Override
	public void submit(
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			ArmorStandRenderState state,
			float yRot,
			float xRot
	) {
		@Nullable Identifier texture = state.getData(ARMOR_STAND_FASHION_TEXTURE);
		if (texture == null) {
			return;
		}
		poseStack.pushPose();
		if (state.isSmall) {
			poseStack.translate(0.0F, 0.75F, 0.0F);
			poseStack.scale(0.5F, 0.5F, 0.5F);
		}
		collector.submitModel(
				this.fashionModel,
				state,
				poseStack,
				RenderTypes.entityTranslucent(texture),
				packedLight,
				LivingEntityRenderer.getOverlayCoords(state, 0.0F),
				state.outlineColor,
				null
		);
		poseStack.popPose();
	}
}
