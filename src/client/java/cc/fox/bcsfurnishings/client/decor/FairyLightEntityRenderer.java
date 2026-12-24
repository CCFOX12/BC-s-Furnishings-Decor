package cc.fox.bcsfurnishings.client.decor;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.decor.FairyLightEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

public class FairyLightEntityRenderer extends EntityRenderer<FairyLightEntity, FairyLightRenderState> {
	private static final Identifier TEXTURE =
			Identifier.fromNamespaceAndPath(BcsFurnishings.MOD_ID, "textures/item/fairy_light_lit.png");
	private static final float INSET = 0.015F;
	private static final float EDGE = 0.002F;
	private static final float MIN = -0.5F + EDGE;
	private static final float MAX = 0.5F - EDGE;
	private static final float NEAR = -0.5F + INSET;
	private static final float FAR = 0.5F - INSET;

	private record SheetSnapshot(Direction facing, float r, float g, float b, float alpha) {
	}

	public FairyLightEntityRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 0.0F;
	}

	@Override
	public FairyLightRenderState createRenderState() {
		return new FairyLightRenderState();
	}

	@Override
	public void extractRenderState(FairyLightEntity entity, FairyLightRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		BlockPos attachPos = entity.getAttachPos();
		Direction facing = entity.getFacing();
		state.attachPos = attachPos;
		state.facing = facing;
		double time = entity.level().getGameTime() + partialTick;
		long seed = attachPos.asLong() * 31L + facing.ordinal();
		double phase = (Math.floorMod(seed * 2654435761L, 65536L) / 65536.0) * (Math.PI * 2.0);
		double period = 48.0 + Math.floorMod(seed, 5) * 6.0;
		float wave = 0.5F + 0.5F * (float) Math.sin((time * (Math.PI * 2.0) / period) + phase);
		float brightness = 0.40F + 0.60F * wave;
		int rgb = entity.getColor().rgb();
		state.r = ((rgb >> 16) & 0xFF) / 255.0F * brightness;
		state.g = ((rgb >> 8) & 0xFF) / 255.0F * brightness;
		state.b = (rgb & 0xFF) / 255.0F * brightness;
		state.alpha = 0.30F + 0.70F * wave;
	}

	@Override
	public void submit(FairyLightRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
			CameraRenderState camera) {
		SheetSnapshot sheet = new SheetSnapshot(state.facing, state.r, state.g, state.b, state.alpha);
		collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TEXTURE), (pose, consumer) ->
				emitSheet(pose, consumer, sheet));
		super.submit(state, poseStack, collector, camera);
	}

	private static void emitSheet(PoseStack.Pose pose, VertexConsumer consumer, SheetSnapshot sheet) {
		switch (sheet.facing) {
			case SOUTH -> emitDoubleQuad(pose, consumer, sheet,
					MIN, MIN, NEAR, MAX, MIN, NEAR, MAX, MAX, NEAR, MIN, MAX, NEAR,
					0.0F, 0.0F, 1.0F);
			case NORTH -> emitDoubleQuad(pose, consumer, sheet,
					MAX, MIN, FAR, MIN, MIN, FAR, MIN, MAX, FAR, MAX, MAX, FAR,
					0.0F, 0.0F, -1.0F);
			case EAST -> emitDoubleQuad(pose, consumer, sheet,
					NEAR, MIN, MAX, NEAR, MIN, MIN, NEAR, MAX, MIN, NEAR, MAX, MAX,
					1.0F, 0.0F, 0.0F);
			case WEST -> emitDoubleQuad(pose, consumer, sheet,
					FAR, MIN, MIN, FAR, MIN, MAX, FAR, MAX, MAX, FAR, MAX, MIN,
					-1.0F, 0.0F, 0.0F);
			case UP -> emitDoubleQuad(pose, consumer, sheet,
					MIN, NEAR, MAX, MAX, NEAR, MAX, MAX, NEAR, MIN, MIN, NEAR, MIN,
					0.0F, 1.0F, 0.0F);
			case DOWN -> emitDoubleQuad(pose, consumer, sheet,
					MIN, FAR, MIN, MAX, FAR, MIN, MAX, FAR, MAX, MIN, FAR, MAX,
					0.0F, -1.0F, 0.0F);
		}
	}

	private static void emitDoubleQuad(
			PoseStack.Pose pose,
			VertexConsumer consumer,
			SheetSnapshot sheet,
			float x0, float y0, float z0,
			float x1, float y1, float z1,
			float x2, float y2, float z2,
			float x3, float y3, float z3,
			float nx, float ny, float nz
	) {
		putVertex(pose, consumer, sheet, x0, y0, z0, 0.0F, 1.0F, nx, ny, nz);
		putVertex(pose, consumer, sheet, x1, y1, z1, 1.0F, 1.0F, nx, ny, nz);
		putVertex(pose, consumer, sheet, x2, y2, z2, 1.0F, 0.0F, nx, ny, nz);
		putVertex(pose, consumer, sheet, x3, y3, z3, 0.0F, 0.0F, nx, ny, nz);
		putVertex(pose, consumer, sheet, x0, y0, z0, 0.0F, 1.0F, -nx, -ny, -nz);
		putVertex(pose, consumer, sheet, x3, y3, z3, 0.0F, 0.0F, -nx, -ny, -nz);
		putVertex(pose, consumer, sheet, x2, y2, z2, 1.0F, 0.0F, -nx, -ny, -nz);
		putVertex(pose, consumer, sheet, x1, y1, z1, 1.0F, 1.0F, -nx, -ny, -nz);
	}

	private static void putVertex(
			PoseStack.Pose pose,
			VertexConsumer consumer,
			SheetSnapshot sheet,
			float x,
			float y,
			float z,
			float u,
			float v,
			float nx,
			float ny,
			float nz
	) {
		consumer.addVertex(pose, x, y, z)
				.setColor(sheet.r(), sheet.g(), sheet.b(), sheet.alpha())
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightTexture.FULL_BRIGHT)
				.setNormal(pose, nx, ny, nz);
	}
}
