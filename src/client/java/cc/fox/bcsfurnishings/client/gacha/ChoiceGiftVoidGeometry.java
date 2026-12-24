package cc.fox.bcsfurnishings.client.gacha;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Util;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

/**
 * Mini end-portal cube matching {@code AbstractEndPortalRenderer#renderCube}
 * and {@code renderFace} vertex order on 1.21.11.
 * * Vanilla path is POSITION only.
 * * Shader pack path writes {@code NEW_ENTITY} vertices through
 *   {@code entitySolid(END_PORTAL_LOCATION)}.
 */
public final class ChoiceGiftVoidGeometry {
	public static final float EPS = 0.002F;
	private static final float HALF = 2.5F / 16.0F;
	private static final float HEIGHT = 5.0F / 16.0F;
	private static final float CENTER_Y = 2.5F / 16.0F;
	private static final float SHADER_EPS = 0.002F;
	private static final float SHADER_R = 0.45F;
	private static final float SHADER_G = 0.92F;
	private static final float SHADER_B = 1.0F;
	private static final float UV_SCALE = 0.75F;
	private static final float PARALLAX = 0.30F;
	private static final float MIN_X = -HALF + EPS;
	private static final float MAX_X = HALF - EPS;
	private static final float MIN_Y = EPS;
	private static final float MAX_Y = HEIGHT - EPS;
	private static final float MIN_Z = -HALF + EPS;
	private static final float MAX_Z = HALF - EPS;

	private ChoiceGiftVoidGeometry() {
	}

	public static void submit(PoseStack poseStack, OrderedSubmitNodeCollector collector) {
		submit(poseStack, collector, false);
	}

	public static void submit(PoseStack poseStack, OrderedSubmitNodeCollector collector, boolean forceVanilla) {
		if (forceVanilla || !IrisShaderCompat.isShaderPackInUse()) {
			collector.submitCustomGeometry(poseStack, RenderTypes.endPortal(), ChoiceGiftVoidGeometry::renderCube);
			return;
		}
		submitShaderPortal(poseStack, collector);
	}

	private static void submitShaderPortal(PoseStack poseStack, OrderedSubmitNodeCollector collector) {
		collector.submitCustomGeometry(
				poseStack,
				RenderTypes.entitySolid(AbstractEndPortalRenderer.END_PORTAL_LOCATION),
				ChoiceGiftVoidGeometry::renderShaderCube);
	}

	private static void renderCube(PoseStack.Pose pose, VertexConsumer consumer) {
		Matrix4fc matrix = pose.pose();
		// SOUTH +Z (vanilla: 0,1, 0,1, 1,1,1,1)
		face(consumer, matrix, MIN_X, MAX_X, MIN_Y, MAX_Y, MAX_Z, MAX_Z, MAX_Z, MAX_Z);
		// NORTH -Z (vanilla: 0,1, 1,0, 0,0,0,0)
		face(consumer, matrix, MIN_X, MAX_X, MAX_Y, MIN_Y, MIN_Z, MIN_Z, MIN_Z, MIN_Z);
		// EAST +X (vanilla: 1,1, 1,0, 0,1,1,0)
		face(consumer, matrix, MAX_X, MAX_X, MAX_Y, MIN_Y, MIN_Z, MAX_Z, MAX_Z, MIN_Z);
		// WEST -X (vanilla: 0,0, 0,1, 0,1,1,0)
		face(consumer, matrix, MIN_X, MIN_X, MIN_Y, MAX_Y, MIN_Z, MAX_Z, MAX_Z, MIN_Z);
		// DOWN -Y (vanilla: 0,1, down,down, 0,0,1,1)
		face(consumer, matrix, MIN_X, MAX_X, MIN_Y, MIN_Y, MIN_Z, MIN_Z, MAX_Z, MAX_Z);
		// UP +Y (vanilla: 0,1, up,up, 1,1,0,0)
		face(consumer, matrix, MIN_X, MAX_X, MAX_Y, MAX_Y, MAX_Z, MAX_Z, MIN_Z, MIN_Z);
	}

	private static void face(
			VertexConsumer consumer,
			Matrix4fc matrix,
			float x0,
			float x1,
			float y0,
			float y1,
			float z0,
			float z1,
			float z2,
			float z3
	) {
		consumer.addVertex(matrix, x0, y0, z0);
		consumer.addVertex(matrix, x1, y0, z1);
		consumer.addVertex(matrix, x1, y1, z2);
		consumer.addVertex(matrix, x0, y1, z3);
	}

	private static void renderShaderCube(PoseStack.Pose pose, VertexConsumer consumer) {
		float vdx;
		float vdy;
		float vdz;
		Matrix4f inverse = new Matrix4f(pose.pose());
		inverse.invert();
		Vector3f cam = inverse.transformPosition(0.0F, 0.0F, 0.0F, new Vector3f());
		cam.sub(0.0F, CENTER_Y, 0.0F);
		float lenSq = cam.lengthSquared();
		if (!Float.isFinite(lenSq) || lenSq < 1.0e-12F) {
			vdx = 0.0F;
			vdy = 0.0F;
			vdz = 1.0F;
		} else {
			cam.normalize();
			vdx = cam.x;
			vdy = cam.y;
			vdz = cam.z;
		}
		long millis = Util.getMillis();
		float scrollU = (float) (((millis * 0.000017D) % 1.0D + 1.0D) % 1.0D);
		float scrollV = (float) (((millis * 0.000011D) % 1.0D + 1.0D) % 1.0D);
		float minX = -HALF + SHADER_EPS;
		float maxX = HALF - SHADER_EPS;
		float minY = SHADER_EPS;
		float maxY = HEIGHT - SHADER_EPS;
		float minZ = -HALF + SHADER_EPS;
		float maxZ = HALF - SHADER_EPS;
		Matrix4fc matrix = pose.pose();
		// Same winding as {@link #renderCube}.
		shaderFace(
				consumer, pose, matrix,
				minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ,
				1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F,
				scrollU, scrollV, vdx, vdy, vdz);
		shaderFace(
				consumer, pose, matrix,
				minX, maxY, minZ, maxX, maxY, minZ, maxX, minY, minZ, minX, minY, minZ,
				1.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 0.0F, -1.0F,
				scrollU, scrollV, vdx, vdy, vdz);
		shaderFace(
				consumer, pose, matrix,
				maxX, maxY, minZ, maxX, maxY, maxZ, maxX, minY, maxZ, maxX, minY, minZ,
				0.0F, 0.0F, 1.0F, 0.0F, -1.0F, 0.0F, 1.0F, 0.0F, 0.0F,
				scrollU, scrollV, vdx, vdy, vdz);
		shaderFace(
				consumer, pose, matrix,
				minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ,
				0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F, -1.0F, 0.0F, 0.0F,
				scrollU, scrollV, vdx, vdy, vdz);
		shaderFace(
				consumer, pose, matrix,
				minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ,
				1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, -1.0F, 0.0F,
				scrollU, scrollV, vdx, vdy, vdz);
		shaderFace(
				consumer, pose, matrix,
				minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ,
				1.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 1.0F, 0.0F,
				scrollU, scrollV, vdx, vdy, vdz);
	}

	private static void shaderFace(
			VertexConsumer consumer,
			PoseStack.Pose pose,
			Matrix4fc matrix,
			float x0,
			float y0,
			float z0,
			float x1,
			float y1,
			float z1,
			float x2,
			float y2,
			float z2,
			float x3,
			float y3,
			float z3,
			float tx,
			float ty,
			float tz,
			float bx,
			float by,
			float bz,
			float nx,
			float ny,
			float nz,
			float scrollU,
			float scrollV,
			float vdx,
			float vdy,
			float vdz
	) {
		float pu = (vdx * tx + vdy * ty + vdz * tz) * PARALLAX;
		float pv = (vdx * bx + vdy * by + vdz * bz) * PARALLAX;
		shaderVertex(consumer, pose, matrix, x0, y0, z0, 0.0F, 0.0F, nx, ny, nz, scrollU, scrollV, pu, pv);
		shaderVertex(consumer, pose, matrix, x1, y1, z1, 1.0F, 0.0F, nx, ny, nz, scrollU, scrollV, pu, pv);
		shaderVertex(consumer, pose, matrix, x2, y2, z2, 1.0F, 1.0F, nx, ny, nz, scrollU, scrollV, pu, pv);
		shaderVertex(consumer, pose, matrix, x3, y3, z3, 0.0F, 1.0F, nx, ny, nz, scrollU, scrollV, pu, pv);
	}

	private static void shaderVertex(
			VertexConsumer consumer,
			PoseStack.Pose pose,
			Matrix4fc matrix,
			float x,
			float y,
			float z,
			float u,
			float v,
			float nx,
			float ny,
			float nz,
			float scrollU,
			float scrollV,
			float pu,
			float pv
	) {
		consumer.addVertex(matrix, x, y, z)
				.setColor(SHADER_R, SHADER_G, SHADER_B, 1.0F)
				.setUv(u * UV_SCALE + scrollU + pu, v * UV_SCALE + scrollV + pv)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightTexture.FULL_BRIGHT)
				.setNormal(pose, nx, ny, nz);
	}
}
