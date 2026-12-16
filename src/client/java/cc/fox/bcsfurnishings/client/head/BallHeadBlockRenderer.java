package cc.fox.bcsfurnishings.client.head;

import cc.fox.bcsfurnishings.client.dance.DanceManager;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import cc.fox.bcsfurnishings.head.BallHeadBlock;
import cc.fox.bcsfurnishings.head.BallHeadBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

/**
 * Geo rest face is the Head cube north UV at z=-4, i.e. Minecraft -Z. {@code orbitYaw =
 * atan2(ox, oz)} then faces the jukebox (FACE_YAW_OFFSET = 0). GeckoLib 5.4.5
 * {@code preRenderPass} only translates (0.5, 0, 0.5); native {@code ROTATION} is
 * {@code adjustRenderPose} → {@code tryRotateByBlockstate}. Dancing skips that rotate
 * entirely when {@link DancePose} is on the render state. Dance pass: translate,
 * YP orbit, ZP roll+lean, XP pitch (negative bows toward -Z / jukebox), YP spin, scale.
 */
public class BallHeadBlockRenderer<R extends BlockEntityRenderState & GeoRenderState> extends GeoBlockRenderer<BallHeadBlockEntity, R> {
	public BallHeadBlockRenderer() {
		super(new BallHeadBlockGeoModel());
	}

	@Override
	protected Direction getBlockStateDirection(BallHeadBlockEntity blockEntity) {
		BlockState state = blockEntity.getBlockState();
		if (state.hasProperty(BallHeadBlock.FACING)) {
			Direction face = state.getValue(BallHeadBlock.FACING);
			if (face.getAxis().isHorizontal()) {
				return face;
			}
		}
		return Direction.NORTH;
	}

	@Override
	public void extractRenderState(BallHeadBlockEntity blockEntity, R renderState, float partialTick, Vec3 cameraPos,
			ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
		super.extractRenderState(blockEntity, renderState, partialTick, cameraPos, crumblingOverlay);
		float nativeYawRad = 0.0F;
		BlockState state = blockEntity.getBlockState();
		if (state.hasProperty(BallHeadBlock.ROTATION)) {
			nativeYawRad = (float) Math.toRadians(-RotationSegment.convertToDegrees(state.getValue(BallHeadBlock.ROTATION)));
		}
		ClientLevel level = Minecraft.getInstance().level;
		DancePose pose = DanceManager.solveFor(blockEntity.getBlockPos(), partialTick, nativeYawRad);
		if (pose == null) {
			renderState.getDataMap().remove(DanceManager.DANCE_POSE);
			return;
		}
		renderState.addGeckolibData(DanceManager.DANCE_POSE, pose);
		if (level != null) {
			renderState.lightCoords = LevelRenderer.getLightColor(
					level, BlockPos.containing(pose.visualX(), pose.visualY() + DanceMotionProfile.LIGHT_SAMPLE_Y, pose.visualZ()));
		}
	}

	@Override
	protected void tryRotateByBlockstate(RenderPassInfo<R> renderPassInfo, PoseStack poseStack) {
		if (renderPassInfo.getOrDefaultGeckolibData(DanceManager.DANCE_POSE, null) != null) {
			return;
		}
		BlockState state = renderPassInfo.getOrDefaultGeckolibData(DataTickets.BLOCKSTATE, null);
		if (state == null || !state.hasProperty(BallHeadBlock.FACING) || !state.hasProperty(BallHeadBlock.ROTATION)) {
			super.tryRotateByBlockstate(renderPassInfo, poseStack);
			return;
		}
		Direction face = state.getValue(BallHeadBlock.FACING);
		int rotation = state.getValue(BallHeadBlock.ROTATION);
		if (face.getAxis().isVertical()) {
			if (face == Direction.DOWN) {
				poseStack.translate(0.0, 0.5, 0.0);
			}
			poseStack.mulPose(Axis.YP.rotationDegrees(-RotationSegment.convertToDegrees(rotation)));
			return;
		}
		poseStack.translate(-face.getStepX() * 0.25, 0.25, -face.getStepZ() * 0.25);
		super.tryRotateByBlockstate(renderPassInfo, poseStack);
	}

	@Override
	public void preRenderPass(RenderPassInfo<R> renderPassInfo, SubmitNodeCollector renderTasks) {
		super.preRenderPass(renderPassInfo, renderTasks);
		DancePose pose = renderPassInfo.getOrDefaultGeckolibData(DanceManager.DANCE_POSE, null);
		if (pose == null) {
			return;
		}
		PoseStack poseStack = renderPassInfo.poseStack();
		poseStack.translate(pose.dx(), pose.dy(), pose.dz());
		poseStack.mulPose(Axis.YP.rotation(pose.orbitYawRad()));
		poseStack.mulPose(Axis.ZP.rotation(pose.rollRad() + pose.tangentLeanRad()));
		// Geo rest face is -Z. Negative pitchRad bows toward the jukebox.
		poseStack.mulPose(Axis.XP.rotation(pose.pitchRad()));
		poseStack.mulPose(Axis.YP.rotation(pose.spinYawRad()));
		poseStack.scale(pose.scaleX(), pose.scaleY(), pose.scaleZ());
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return DanceManager.hasAnyActiveBinding();
	}
}
