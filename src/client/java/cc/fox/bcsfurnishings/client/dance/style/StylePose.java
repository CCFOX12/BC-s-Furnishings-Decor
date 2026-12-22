package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DancePose;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;

final class StylePose {
	private StylePose() {
	}

	static void fillAtTheta(
			DanceSolveContext ctx,
			DancePose out,
			double theta,
			double hopY,
			double sy,
			double spin,
			double roll,
			double lean,
			double pitch
	) {
		fillAtPolar(ctx, out, DanceMotionProfile.ORBIT_RADIUS, theta, hopY, sy, spin, roll, lean, pitch);
	}

	/**
	 * Single write-out for every style. Callers must not touch {@code out} afterwards.
	 * hopY is clamped to {@code >= 0}. Geo rest face is -Z; negative pitch bows forward.
	 */
	static void fillAtPolar(
			DanceSolveContext ctx,
			DancePose out,
			double radius,
			double theta,
			double hopY,
			double sy,
			double spin,
			double roll,
			double lean,
			double pitch
	) {
		fillAtPolarFacing(ctx, out, radius, theta, 0.0, hopY, sy, spin, roll, lean, pitch);
	}

	static void fillAtPolarFacing(
			DanceSolveContext ctx,
			DancePose out,
			double radius,
			double theta,
			double facingYawOffset,
			double hopY,
			double sy,
			double spin,
			double roll,
			double lean,
			double pitch
	) {
		hopY = Math.max(0.0, hopY);
		double centerX = ctx.jukeboxPos.getX() + 0.5;
		double centerZ = ctx.jukeboxPos.getZ() + 0.5;
		double homeX = ctx.homePos.getX() + 0.5;
		double homeY = ctx.homePos.getY();
		double homeZ = ctx.homePos.getZ() + 0.5;
		double ringX = DanceMotionProfile.ringX(radius, theta);
		double ringZ = DanceMotionProfile.ringZ(radius, theta);
		double danceX = centerX + ringX;
		double danceZ = centerZ + ringZ;
		float weight = ctx.danceWeight;
		out.dx = DanceMotionProfile.lerp(0.0, danceX - homeX, weight);
		out.dy = hopY * weight;
		out.dz = DanceMotionProfile.lerp(0.0, danceZ - homeZ, weight);
		out.visualX = homeX + out.dx;
		out.visualY = homeY + out.dy;
		out.visualZ = homeZ + out.dz;
		double orbitToward = Math.atan2(ringX, ringZ) + facingYawOffset;
		out.orbitYawRad = (float) DanceMotionProfile.lerpAngle(ctx.nativeYaw, orbitToward, weight);
		out.spinYawRad = (float) (spin * weight);
		out.rollRad = (float) (roll * weight);
		out.tangentLeanRad = (float) (lean * weight);
		out.pitchRad = (float) (pitch * weight);
		sy = DanceMotionProfile.lerp(1.0, sy, weight);
		applyScale(out, sy);
	}

	private static void applyScale(DancePose out, double sy) {
		sy = Math.max(DanceMotionProfile.SCALE_Y_MIN, Math.min(DanceMotionProfile.SCALE_Y_MAX, sy));
		out.scaleY = (float) sy;
		float xz = (float) (1.0 / Math.sqrt(sy));
		out.scaleX = xz;
		out.scaleZ = xz;
	}
}
