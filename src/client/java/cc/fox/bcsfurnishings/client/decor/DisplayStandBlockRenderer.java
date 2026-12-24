package cc.fox.bcsfurnishings.client.decor;

import cc.fox.bcsfurnishings.decor.DisplayStandBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class DisplayStandBlockRenderer implements BlockEntityRenderer<DisplayStandBlockEntity, DisplayStandRenderState> {
	private static final double STAND_TOP_Y = 0.125;
	private static final double STAND_CLEARANCE = 0.08;
	private static final double FALLBACK_BASE_Y = 0.28;
	private static final float MAX_DEG_PER_TICK = 12.0F;
	private final ItemModelResolver itemModelResolver;

	public DisplayStandBlockRenderer(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	@Override
	public DisplayStandRenderState createRenderState() {
		return new DisplayStandRenderState();
	}

	@Override
	public void extractRenderState(
			DisplayStandBlockEntity blockEntity,
			DisplayStandRenderState state,
			float partialTick,
			Vec3 cameraPos,
			ModelFeatureRenderer.CrumblingOverlay crumblingOverlay
	) {
		BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPos, crumblingOverlay);
		state.item.clear();
		ItemStack stack = blockEntity.getItem();
		if (!stack.isEmpty()) {
			this.itemModelResolver.updateForTopItem(
					state.item,
					stack,
					ItemDisplayContext.GROUND,
					blockEntity.getLevel(),
					null,
					(int) blockEntity.getBlockPos().asLong()
			);
		}
		state.itemY = (float) (autoBaseY(state) + blockEntity.getHeightOffset());
		state.yRot = itemYaw(blockEntity, partialTick);
	}

	private static double autoBaseY(DisplayStandRenderState state) {
		if (state.item.isEmpty()) {
			return FALLBACK_BASE_Y;
		}
		AABB aabb = state.item.getModelBoundingBox();
		if (aabb.getYsize() > 1.0E-5 && Double.isFinite(aabb.minY)) {
			return STAND_TOP_Y + STAND_CLEARANCE - aabb.minY;
		}
		return FALLBACK_BASE_Y;
	}

	private static float itemYaw(DisplayStandBlockEntity blockEntity, float partialTick) {
		int spinSpeed = blockEntity.getSpinSpeed();
		int baseYawDeg = blockEntity.getBaseYawDeg();
		if (spinSpeed <= 0) {
			return baseYawDeg;
		}
		long gameTime = blockEntity.getLevel() == null ? 0L : blockEntity.getLevel().getGameTime();
		float degPerTick = (spinSpeed / 100.0F) * MAX_DEG_PER_TICK;
		return Mth.positiveModulo(baseYawDeg + (gameTime + partialTick) * degPerTick, 360.0F);
	}

	@Override
	public void submit(
			DisplayStandRenderState state,
			PoseStack poseStack,
			SubmitNodeCollector collector,
			CameraRenderState camera
	) {
		if (state.item.isEmpty()) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.5F, state.itemY, 0.5F);
		poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot));
		state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}

	@Override
	public int getViewDistance() {
		return 40;
	}
}
