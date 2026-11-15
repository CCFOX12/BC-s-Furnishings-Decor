package cc.fox.bcsfurnishings.statue;

/**
 * Bedrock armor-stand poses from {@code animation.armor_stand.*_pose}
 * in Mojang bedrock-samples {@code armor_stand.animation.json}.
 * Index order matches the sneak-cycle / redstone table on the wiki.
 */
public final class PlayerStatuePoses {
	public static final int COUNT = 13;
	public static final int DEFAULT = 0;
	public static final String[] BONES = {
			"Head", "Body", "Left Arm", "Right Arm", "Left Leg", "Right Leg"
	};

	private static final float[][][] TABLE = {
			degrees(0, 0, 0, 0, 0, 0, -10, 0, -10, -15, 0, 10, -1, 0, -1, 1, 0, 1),
			degrees(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0.01F, 0.01F, 0, -0.1F, -0.01F, 0, 0, 0),
			degrees(15, 0, 0, 0, 0, 2, -30, 15, 15, -60, -20, -10, -1, 0, -1, 1, 0, 1),
			degrees(-5, 0, 0, 0, 0, 2, 10, 0, -5, -60, 20, -10, -3, -3, -3, 3, 3, 3),
			degrees(-15, 0, 0, 0, 0, -2, 20, 0, -10, -110, 50, 0, 5, -3, -3, -5, 3, 3),
			degrees(-15, 0, 0, 0, 0, 0, -110, 35, 0, -110, -35, 0, 5, -3, -3, -5, 3, 3),
			degrees(-15, 0, 0, 0, 0, 0, -110, -35, 0, -110, 35, 0, 5, -3, -3, -5, 3, 3),
			degrees(0, 0, 0, 0, 0, 0, 10, 0, -5, -70, -40, 0, -1, 0, -1, 1, 0, 1),
			degrees(16, 20, 0, 0, 0, 0, 4, 8, 237, 246, 0, 89, -14, -18, -16, 8, 20, 4),
			degrees(-10, 0, -5, 0, 0, 0, -105, 0, 0, -100, 0, 0, 7, 0, 0, -46, 0, 0),
			degrees(-5, 18, 0, 0, 22, 0, 8, 0, -114, 0, 84, 111, -111, 55, 0, 0, 23, -13),
			degrees(-10, -20, 0, 0, -18, 0, 0, 0, -112, 8, 90, 111, 0, 0, 13, -119, -42, 0),
			degrees(-4, 67, 0, 0, 8, 0, 16, 32, -8, -99, 63, 0, 0, -75, -8, 4, 63, 8)
	};

	private PlayerStatuePoses() {
	}

	public static int clamp(int pose) {
		return Math.floorMod(pose, COUNT);
	}

	public static int next(int pose) {
		return (clamp(pose) + 1) % COUNT;
	}

	public static float[][] limbs(int pose) {
		return TABLE[clamp(pose)];
	}

	private static float[][] degrees(
			float headX, float headY, float headZ,
			float bodyX, float bodyY, float bodyZ,
			float leftArmX, float leftArmY, float leftArmZ,
			float rightArmX, float rightArmY, float rightArmZ,
			float leftLegX, float leftLegY, float leftLegZ,
			float rightLegX, float rightLegY, float rightLegZ
	) {
		return new float[][] {
				{headX, headY, headZ},
				{bodyX, bodyY, bodyZ},
				{leftArmX, leftArmY, leftArmZ},
				{rightArmX, rightArmY, rightArmZ},
				{leftLegX, leftLegY, leftLegZ},
				{rightLegX, rightLegY, rightLegZ}
		};
	}
}
