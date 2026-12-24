package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.trim.ExtraTrimKey;
import cc.fox.bcsfurnishings.trim.StackedTrims;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Extra trim layers live in {@link StackedTrims#EXTRA_TRIMS}. Vanilla only
 * submits {@code DataComponents.TRIM}. Wrap the TRIM {@code order()} call
 * (ordinal 2 of 3 in the 11-arg {@code renderLayers}) and submit extras
 * first so the top layer still draws last.
 */
@Mixin(EquipmentLayerRenderer.class)
public class EquipmentLayerRendererMixin {
	@Unique
	private TextureAtlas bcsfurnishings$armorTrimsAtlas;
	@Unique
	private Function<ExtraTrimKey, TextureAtlasSprite> bcsfurnishings$extraTrimSpriteLookup;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void bcsfurnishings$captureAtlas(EquipmentAssetManager assets, TextureAtlas atlas, CallbackInfo ci) {
		this.bcsfurnishings$armorTrimsAtlas = atlas;
		this.bcsfurnishings$extraTrimSpriteLookup = Util.memoize(key ->
				atlas.getSprite(key.trim().layerAssetId(key.layerType().trimAssetPrefix(), key.equipmentAsset()))
		);
	}

	@WrapOperation(
			method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;order(I)Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;",
					ordinal = 2
			)
	)
	private <S> OrderedSubmitNodeCollector bcsfurnishings$submitExtraTrims(
			SubmitNodeCollector collector,
			int order,
			Operation<OrderedSubmitNodeCollector> original,
			@Local(argsOnly = true) EquipmentClientInfo.LayerType layerType,
			@Local(argsOnly = true) ResourceKey<EquipmentAsset> equipmentAsset,
			@Local(argsOnly = true) Model<? super S> model,
			@Local(argsOnly = true) S renderState,
			@Local(argsOnly = true) ItemStack stack,
			@Local(argsOnly = true) PoseStack poseStack,
			@Local(argsOnly = true, ordinal = 0) int packedLight,
			@Local(argsOnly = true, ordinal = 1) int outlineColor
	) {
		List<ArmorTrim> extras = stack.get(StackedTrims.EXTRA_TRIMS);
		if (extras == null
				|| extras.isEmpty()
				|| this.bcsfurnishings$armorTrimsAtlas == null
				|| this.bcsfurnishings$extraTrimSpriteLookup == null) {
			return original.call(collector, order);
		}
		int nextOrder = order;
		int layerIdx = 0;
		for (int i = 0; i < extras.size(); i++) {
			ArmorTrim extra = extras.get(i);
			if (extra == null) {
				continue;
			}
			int layerLight = StackedTrims.isLayerGlowing(stack, layerIdx++)
					? LightTexture.FULL_BRIGHT
					: packedLight;
			TextureAtlasSprite sprite = this.bcsfurnishings$extraTrimSpriteLookup.apply(
					new ExtraTrimKey(extra, layerType, equipmentAsset)
			);
			RenderType renderType = Sheets.armorTrimsSheet(extra.pattern().value().decal());
			original.call(collector, nextOrder++).submitModel(
					model,
					renderState,
					poseStack,
					renderType,
					layerLight,
					OverlayTexture.NO_OVERLAY,
					-1,
					sprite,
					outlineColor,
					null
			);
		}
		return original.call(collector, nextOrder);
	}

	@WrapOperation(
			method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
					ordinal = 2
			)
	)
	private <S> void bcsfurnishings$glowTopTrim(
			OrderedSubmitNodeCollector collector,
			Model<? super S> model,
			S renderState,
			PoseStack poseStack,
			RenderType renderType,
			int packedLight,
			int overlay,
			int color,
			TextureAtlasSprite sprite,
			int outlineColor,
			ModelFeatureRenderer.CrumblingOverlay crumbling,
			Operation<Void> original,
			@Local(argsOnly = true) ItemStack stack
	) {
		int light = StackedTrims.isTopGlowing(stack) ? LightTexture.FULL_BRIGHT : packedLight;
		original.call(
				collector,
				model,
				renderState,
				poseStack,
				renderType,
				light,
				overlay,
				color,
				sprite,
				outlineColor,
				crumbling
		);
	}
}
