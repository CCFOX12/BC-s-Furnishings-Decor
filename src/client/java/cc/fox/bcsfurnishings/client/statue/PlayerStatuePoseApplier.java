package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.statue.PlayerStatuePoses;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.base.BoneSnapshots;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

public final class PlayerStatuePoseApplier {
	private PlayerStatuePoseApplier() {
	}

	public static <R extends GeoRenderState> void attach(RenderPassInfo<R> info) {
		int pose = info.getOrDefaultGeckolibData(PlayerStatueGeoModel.POSE, PlayerStatuePoses.DEFAULT);
		info.addBoneUpdater((pass, snapshots) -> apply(snapshots, pose));
	}

	public static void apply(BoneSnapshots snapshots, int pose) {
		float[][] limbs = PlayerStatuePoses.limbs(pose);
		String[] bones = PlayerStatuePoses.BONES;
		for (int i = 0; i < bones.length; i++) {
			float[] degrees = limbs[i];
			snapshots.ifPresent(bones[i], snapshot -> snapshot.setRotation(
					-degrees[0] * Mth.DEG_TO_RAD,
					-degrees[1] * Mth.DEG_TO_RAD,
					degrees[2] * Mth.DEG_TO_RAD
			));
		}
	}

	public static int poseOf(AvatarRenderState state) {
		return state instanceof PlayerStatueRenderState.StatueHumanoidState statue ? statue.pose : 0;
	}

	public static void applyJava(HumanoidModel<?> model, int pose) {
		float[][] limbs = PlayerStatuePoses.limbs(pose);
		applyPart(model.head, limbs[0]);
		applyPart(model.body, limbs[1]);
		applyPart(model.leftArm, limbs[2]);
		applyPart(model.rightArm, limbs[3]);
		applyPart(model.leftLeg, limbs[4]);
		applyPart(model.rightLeg, limbs[5]);
		float bodyX = model.body.xRot;
		float bodyY = model.body.yRot;
		float bodyZ = model.body.zRot;
		if (bodyX != 0.0F || bodyY != 0.0F || bodyZ != 0.0F) {
			setHipAnchored(model.body, 0.0F, -12.0F, 0.0F, bodyX, bodyY, bodyZ);
			setHipAnchored(model.head, 0.0F, -12.0F, 0.0F, bodyX, bodyY, bodyZ);
			setHipAnchored(model.leftArm, 5.0F, -10.0F, 0.0F, bodyX, bodyY, bodyZ);
			setHipAnchored(model.rightArm, -5.0F, -10.0F, 0.0F, bodyX, bodyY, bodyZ);
		}
	}

	private static void applyPart(ModelPart part, float[] degrees) {
		part.xRot = degrees[0] * Mth.DEG_TO_RAD;
		part.yRot = degrees[1] * Mth.DEG_TO_RAD;
		part.zRot = degrees[2] * Mth.DEG_TO_RAD;
	}

	/**
	 * Rotate {@code (lx, ly, lz)} by the same X→Y→Z order as
	 * {@code ModelPart#translateAndRotate} ({@code Quaternionf#rotationZYX}),
	 * then place the part at hip {@code (0, 12, 0) + rotated}.
	 */
	private static void setHipAnchored(
			ModelPart part,
			float lx,
			float ly,
			float lz,
			float bodyX,
			float bodyY,
			float bodyZ
	) {
		float sinX = Mth.sin(bodyX);
		float cosX = Mth.cos(bodyX);
		float y1 = ly * cosX - lz * sinX;
		float z1 = ly * sinX + lz * cosX;
		float sinY = Mth.sin(bodyY);
		float cosY = Mth.cos(bodyY);
		float x2 = lx * cosY + z1 * sinY;
		float z2 = -lx * sinY + z1 * cosY;
		float sinZ = Mth.sin(bodyZ);
		float cosZ = Mth.cos(bodyZ);
		float x3 = x2 * cosZ - y1 * sinZ;
		float y3 = x2 * sinZ + y1 * cosZ;
		part.setPos(x3, 12.0F + y3, z2);
	}
}
