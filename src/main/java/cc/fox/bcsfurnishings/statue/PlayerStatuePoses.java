package cc.fox.bcsfurnishings.statue;

/**
 * Indices 0–12 are Bedrock armor-stand poses from
 * {@code animation.armor_stand.*_pose}. 13–23 are extra display poses.
 * Java PlayerModel uses the same degree→radian mapping as
 * {@code ArmorStandArmorModel#setupAnim} (no axis negation).
 */
public final class PlayerStatuePoses {
	public static final int COUNT = 24;
	public static final int DEFAULT = 0;
	public static final String[] BONES = {
			"Head", "Body", "Left Arm", "Right Arm", "Left Leg", "Right Leg"
	};
	private static final String[] IDS = {
			"default", "none", "solemn", "athena", "brandish", "honor",
			"entertainment", "salute", "riposte", "zombie", "cancan_a", "cancan_b", "hero",
			"guard", "victory", "slash", "archery", "dual_wield", "point",
			"crossed", "bow", "wave", "cheer", "sprint"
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
			degrees(-4, 67, 0, 0, 8, 0, 16, 32, -8, -99, 63, 0, 0, -75, -8, 4, 63, 8),
			degrees(4, 12, 0, 4, 10, 0, -66, 20, -10, -44, -8, 18, -14, 0, -5, 16, 0, 5),
			degrees(-14, -8, 0, -4, 0, 0, -14, 0, -16, -160, 0, -16, -6, 0, -4, 6, 0, 4),
			degrees(6, -10, 0, 12, -12, 0, 26, 0, -18, -125, -14, -18, -28, 0, -4, 24, 0, 4),
			degrees(0, -14, 0, 0, -18, 0, -88, -14, -6, -88, -22, 8, -10, 0, -5, 12, 0, 5),
			degrees(4, 0, 0, 8, 0, 0, -40, -14, -22, -40, 14, 22, -10, 0, -8, 10, 0, 8),
			degrees(-2, 0, 0, 4, 6, 0, 14, 0, -14, -90, 0, 6, -12, 0, -4, 12, 0, 4),
			degrees(10, 0, 0, 4, 0, 0, -62, 20, -18, -52, -20, 18, -2, 0, -3, 2, 0, 3),
			degrees(30, 0, 0, 26, 0, 0, 14, 0, -12, 14, 0, 12, 0, 0, -3, 0, 0, 3),
			degrees(-4, -8, -8, 0, -4, 0, -8, 0, -12, -148, 0, -24, -4, 0, -3, 6, 0, 3),
			degrees(-16, 0, 0, -6, 0, 0, -152, 0, 26, -152, 0, -26, -6, 0, -6, 6, 0, 6),
			degrees(8, 0, 0, 14, 0, 0, 40, 0, -10, -46, 0, 10, -34, 0, -3, 32, 0, 3)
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

	public static String poseNameKey(int pose) {
		return "pose.bcs_furnishings.player_statue." + IDS[clamp(pose)];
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
