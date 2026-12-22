package cc.fox.bcsfurnishings.client.head;

import cc.fox.bcsfurnishings.client.dance.DanceManager;
import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import cc.fox.bcsfurnishings.head.BallHeadBlock;
import cc.fox.bcsfurnishings.head.BallHeadBlockEntity;
import cc.fox.bcsfurnishings.head.BallHeadMultiblock;
import cc.fox.bcsfurnishings.head.GiantBallRole;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.constant.dataticket.DataTicket;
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
 * MASTER giant: scale {@link BallHeadMultiblock#GIANT_SCALE} in {@code preRenderPass}
 * after the 0.5 translate, then Y-only rotate in {@code tryRotateByBlockstate}.
 */
public class BallHeadBlockRenderer<R extends BlockEntityRenderState & GeoRenderState> extends GeoBlockRenderer<BallHeadBlockEntity, R> {
	private static final DataTicket<Float> GIANT_BOUNCE_SY = DataTicket.create("bcs_giant_bounce_sy", Float.class);
	private static final DataTicket<Identifier> GIANT_TEXTURE = DataTicket.create("bcs_giant_texture", Identifier.class);
	private static final DataTicket<Integer> GIANT_ROTATION = DataTicket.create("bcs_giant_rotation", Integer.class);
	private static final int[][] MASTER_LIGHT_OFFSETS = {
			{0, 0, 0},
			{0, 1, 0},
			{0, 2, 0},
			{0, 3, 0},
			{1, 1, 0},
			{-1, 1, 0},
			{0, 1, 1},
			{0, 1, -1}
	};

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
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public boolean shouldRender(BallHeadBlockEntity blockEntity, Vec3 cameraPos) {
		BlockState state = blockEntity.getBlockState();
		if (state.hasProperty(BallHeadBlock.GIANT_ROLE) && state.getValue(BallHeadBlock.GIANT_ROLE) == GiantBallRole.PART) {
			return false;
		}
		return super.shouldRender(blockEntity, cameraPos);
	}

	@Override
	public void extractRenderState(BallHeadBlockEntity blockEntity, R renderState, float partialTick, Vec3 cameraPos,
			ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
		super.extractRenderState(blockEntity, renderState, partialTick, cameraPos, crumblingOverlay);
		BlockState state = blockEntity.getBlockState();
		if (state.hasProperty(BallHeadBlock.GIANT_ROLE)) {
			GiantBallRole role = state.getValue(BallHeadBlock.GIANT_ROLE);
			if (role == GiantBallRole.PART) {
				renderState.getDataMap().remove(DanceManager.DANCE_POSE);
				return;
			}
			if (role == GiantBallRole.MASTER) {
				renderState.getDataMap().remove(DanceManager.DANCE_POSE);
				ClientLevel level = Minecraft.getInstance().level;
				if (level != null) {
					renderState.lightCoords = sampleMasterLight(level, blockEntity.getBlockPos());
				}
				renderState.addGeckolibData(GIANT_BOUNCE_SY, blockEntity.sampleBounceScaleY(System.nanoTime()));
				Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
				renderState.addGeckolibData(GIANT_TEXTURE, Identifier.fromNamespaceAndPath(
						blockId.getNamespace(), "textures/block/" + blockId.getPath() + ".png"));
				if (state.hasProperty(BallHeadBlock.ROTATION)) {
					renderState.addGeckolibData(GIANT_ROTATION, state.getValue(BallHeadBlock.ROTATION));
				}
				return;
			}
		}
		float nativeYawRad = 0.0F;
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
		BlockState state = renderPassInfo.getOrDefaultGeckolibData(DataTickets.BLOCKSTATE, null);
		if (state != null && state.hasProperty(BallHeadBlock.GIANT_ROLE)
				&& state.getValue(BallHeadBlock.GIANT_ROLE) == GiantBallRole.MASTER) {
			float bounceSy = renderPassInfo.getOrDefaultGeckolibData(GIANT_BOUNCE_SY, 1.0F);
			float bounceSxz = (float) (1.0 / Math.sqrt(Math.max(bounceSy, 0.001F)));
			float s = BallHeadMultiblock.GIANT_SCALE;
			renderPassInfo.poseStack().scale(s * bounceSxz, s * bounceSy, s * bounceSxz);
			return;
		}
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
	public void submit(R renderState, PoseStack poseStack, SubmitNodeCollector renderTasks, CameraRenderState cameraRenderState) {
		BlockState state = renderState.getOrDefaultGeckolibData(DataTickets.BLOCKSTATE, (BlockState) null);
		if (state != null && state.hasProperty(BallHeadBlock.GIANT_ROLE)) {
			GiantBallRole role = state.getValue(BallHeadBlock.GIANT_ROLE);
			if (role == GiantBallRole.PART) {
				return;
			}
			if (role == GiantBallRole.MASTER) {
				Identifier textureId = renderState.getOrDefaultGeckolibData(GIANT_TEXTURE, (Identifier) null);
				GiantBall3DMeshCache.GiantBall3DMesh mesh = textureId == null ? null : GiantBall3DMeshCache.get(textureId);
				if (mesh != null && textureId != null) {
					int rotation = renderState.getOrDefaultGeckolibData(GIANT_ROTATION, 0);
					float bounceSy = renderState.getOrDefaultGeckolibData(GIANT_BOUNCE_SY, 1.0F);
					float bounceSxz = (float) (1.0 / Math.sqrt(Math.max(bounceSy, 0.001F)));
					float s = BallHeadMultiblock.GIANT_SCALE;
					poseStack.pushPose();
					poseStack.translate(0.5, 0.0, 0.5);
					poseStack.mulPose(Axis.YP.rotationDegrees(-RotationSegment.convertToDegrees(rotation)));
					poseStack.scale(s * bounceSxz, s * bounceSy, s * bounceSxz);
					int light = renderState.lightCoords;
					renderTasks.submitCustomGeometry(poseStack, RenderTypes.entityCutoutNoCull(textureId),
							(pose, consumer) -> mesh.submit(pose, consumer, light, mesh.opaqueQuads()));
					if (!mesh.translucentQuads().isEmpty()) {
						renderTasks.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(textureId),
								(pose, consumer) -> mesh.submit(pose, consumer, light, mesh.translucentQuads()));
					}
					poseStack.popPose();
					return;
				}
			}
		}
		super.submit(renderState, poseStack, renderTasks, cameraRenderState);
	}

	private static int sampleMasterLight(ClientLevel level, BlockPos masterPos) {
		int maxBlock = 0;
		int maxSky = 0;
		for (int[] offset : MASTER_LIGHT_OFFSETS) {
			int packed = LevelRenderer.getLightColor(level, masterPos.offset(offset[0], offset[1], offset[2]));
			maxBlock = Math.max(maxBlock, LightTexture.block(packed));
			maxSky = Math.max(maxSky, LightTexture.sky(packed));
		}
		return LightTexture.pack(maxBlock, maxSky);
	}
}
