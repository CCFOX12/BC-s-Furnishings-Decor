package cc.fox.bcsfurnishings.client.decor;

import cc.fox.bcsfurnishings.client.decor.FenceLeadRenderState.RopeSegment;
import cc.fox.bcsfurnishings.decor.FenceLeadKnotEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.leash.LeashKnotModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class FenceLeadKnotRenderer extends EntityRenderer<FenceLeadKnotEntity, FenceLeadRenderState> {
	private static final Identifier KNOT_LOCATION = Identifier.withDefaultNamespace("textures/entity/lead_knot.png");
	private static final int ROPE_STEPS = 24;
	private static final float ROPE_HALF_WIDTH = 0.025F;
	private static final float ROPE_WIDTH = 0.05F;
	private static final int ROPE_ORDER = 100;

	private final LeashKnotModel model;

	public FenceLeadKnotRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.model = new LeashKnotModel(context.bakeLayer(ModelLayers.LEASH_KNOT));
	}

	@Override
	protected AABB getBoundingBoxForCulling(FenceLeadKnotEntity entity) {
		AABB box = entity.getStaticCullingBox();
		int[] holders = entity.getSyncedHolderIds();
		if (holders.length > 0) {
			for (int holderId : holders) {
				Entity holder = entity.level().getEntity(holderId);
				if (holder != null) {
					box = box.minmax(holder.getBoundingBox());
				}
			}
		}
		return box;
	}

	@Override
	public FenceLeadRenderState createRenderState() {
		return new FenceLeadRenderState();
	}

	@Override
	public void extractRenderState(FenceLeadKnotEntity entity, FenceLeadRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.ropes.clear();
		state.renderKnotModel = !entity.hasCachedVanillaKnot();

		BlockPos startBlockPos = entity.getPos();
		double startX = startBlockPos.getX() + 0.5;
		double startY = startBlockPos.getY() + FenceLeadKnotEntity.OFFSET_Y + FenceLeadKnotEntity.ROPE_ATTACH_OFFSET_Y;
		double startZ = startBlockPos.getZ() + 0.5;
		int startBlockLight = this.getBlockLightLevel(entity, startBlockPos);
		int startSkyLight = entity.level().getBrightness(LightLayer.SKY, startBlockPos);
		long selfKey = startBlockPos.asLong();

		for (BlockPos otherPos : entity.getSyncedLinks()) {
			if (selfKey >= otherPos.asLong()) {
				continue;
			}
			float dx = (float) (otherPos.getX() + 0.5 - startX);
			float dy = (float) (otherPos.getY() + FenceLeadKnotEntity.OFFSET_Y + FenceLeadKnotEntity.ROPE_ATTACH_OFFSET_Y - startY);
			float dz = (float) (otherPos.getZ() + 0.5 - startZ);
			float horizDist = Mth.sqrt(dx * dx + dz * dz);
			float sag = Mth.clamp(horizDist * 0.06F, 0.0F, 0.45F);
			int endBlockLight = entity.level().getBrightness(LightLayer.BLOCK, otherPos);
			int endSkyLight = entity.level().getBrightness(LightLayer.SKY, otherPos);
			state.ropes.add(new RopeSegment(dx, dy, dz, sag, startBlockLight, endBlockLight, startSkyLight, endSkyLight));
		}

		for (int holderId : entity.getSyncedHolderIds()) {
			Entity holder = entity.level().getEntity(holderId);
			if (holder == null || holder.isRemoved()) {
				continue;
			}
			Vec3 end = holder.getRopeHoldPosition(partialTick);
			float dx = (float) (end.x - startX);
			float dy = (float) (end.y - startY);
			float dz = (float) (end.z - startZ);
			float horizDist = Mth.sqrt(dx * dx + dz * dz);
			float sag = Mth.clamp(horizDist * 0.04F, 0.0F, 0.35F);
			BlockPos holderBlockPos = BlockPos.containing(holder.getEyePosition(partialTick));
			int endBlockLight = entity.level().getBrightness(LightLayer.BLOCK, holderBlockPos);
			int endSkyLight = entity.level().getBrightness(LightLayer.SKY, holderBlockPos);
			state.ropes.add(new RopeSegment(dx, dy, dz, sag, startBlockLight, endBlockLight, startSkyLight, endSkyLight));
		}
	}

	@Override
	public void submit(FenceLeadRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.renderKnotModel) {
			poseStack.pushPose();
			poseStack.scale(-1.0F, -1.0F, 1.0F);
			collector.submitModel(
					this.model,
					state,
					poseStack,
					this.model.renderType(KNOT_LOCATION),
					state.lightCoords,
					OverlayTexture.NO_OVERLAY,
					state.outlineColor,
					null
			);
			poseStack.popPose();
		}
		if (!state.ropes.isEmpty()) {
			poseStack.pushPose();
			poseStack.translate(0.0F, (float) FenceLeadKnotEntity.ROPE_ATTACH_OFFSET_Y, 0.0F);
			for (RopeSegment rope : state.ropes) {
				collector.order(ROPE_ORDER).submitCustomGeometry(
						poseStack,
						RenderTypes.leash(),
						(pose, consumer) -> renderRope(pose.pose(), consumer, rope));
			}
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
	}

	private static void renderRope(Matrix4f matrix, VertexConsumer consumer, RopeSegment rope) {
		float horizSq = rope.dx() * rope.dx() + rope.dz() * rope.dz();
		float sideX;
		float sideZ;
		if (horizSq > 1.0E-6F) {
			float inv = Mth.invSqrt(horizSq) * ROPE_HALF_WIDTH;
			sideX = rope.dz() * inv;
			sideZ = rope.dx() * inv;
		} else {
			sideX = ROPE_HALF_WIDTH;
			sideZ = 0.0F;
		}
		int startLight = LightTexture.pack(rope.startBlockLight(), rope.startSkyLight());
		consumer.addVertex(matrix, -sideX, ROPE_WIDTH, sideZ)
				.setColor(0.5F * 0.7F, 0.4F * 0.7F, 0.3F * 0.7F, 1.0F)
				.setLight(startLight);
		for (int step = 0; step <= ROPE_STEPS; step++) {
			addRopeVertexPair(matrix, consumer, ROPE_WIDTH, sideX, sideZ, step, false, rope);
		}
		for (int step = ROPE_STEPS; step >= 0; step--) {
			addRopeVertexPair(matrix, consumer, 0.0F, sideX, sideZ, step, true, rope);
		}
		consumer.addVertex(matrix, sideX, ROPE_WIDTH, -sideZ)
				.setColor(0.5F, 0.4F, 0.3F, 1.0F)
				.setLight(startLight);
	}

	private static void addRopeVertexPair(
			Matrix4f matrix,
			VertexConsumer consumer,
			float yOffset,
			float sideX,
			float sideZ,
			int step,
			boolean secondPass,
			RopeSegment rope
	) {
		float t = step / (float) ROPE_STEPS;
		float x = rope.dx() * t;
		float y = rope.dy() * t - 4.0F * rope.sag() * t * (1.0F - t);
		float z = rope.dz() * t;
		float shade = step % 2 == (secondPass ? 1 : 0) ? 0.7F : 1.0F;
		int light = LightTexture.pack(
				(int) Mth.lerp(t, rope.startBlockLight(), rope.endBlockLight()),
				(int) Mth.lerp(t, rope.startSkyLight(), rope.endSkyLight()));
		consumer.addVertex(matrix, x - sideX, y + yOffset, z + sideZ)
				.setColor(0.5F * shade, 0.4F * shade, 0.3F * shade, 1.0F)
				.setLight(light);
		consumer.addVertex(matrix, x + sideX, y + ROPE_WIDTH - yOffset, z - sideZ)
				.setColor(0.5F * shade, 0.4F * shade, 0.3F * shade, 1.0F)
				.setLight(light);
	}
}
