package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.statue.PlayerStatuePoses;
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
}
