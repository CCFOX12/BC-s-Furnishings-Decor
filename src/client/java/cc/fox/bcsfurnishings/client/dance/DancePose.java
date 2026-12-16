package cc.fox.bcsfurnishings.client.dance;

import cc.fox.bcsfurnishings.dance.DanceMotionProfile;

public final class DancePose {
	public double dx;
	public double dy;
	public double dz;
	public float orbitYawRad;
	public float spinYawRad;
	public float rollRad;
	public float tangentLeanRad;
	public float pitchRad;
	public float scaleX = 1.0F;
	public float scaleY = 1.0F;
	public float scaleZ = 1.0F;
	public double visualX;
	public double visualY;
	public double visualZ;

	public double dx() {
		return dx;
	}

	public double dy() {
		return dy;
	}

	public double dz() {
		return dz;
	}

	public float orbitYawRad() {
		return orbitYawRad;
	}

	public float spinYawRad() {
		return spinYawRad;
	}

	public float rollRad() {
		return rollRad;
	}

	public float tangentLeanRad() {
		return tangentLeanRad;
	}

	public float pitchRad() {
		return pitchRad;
	}

	public float scaleX() {
		return scaleX;
	}

	public float scaleY() {
		return scaleY;
	}

	public float scaleZ() {
		return scaleZ;
	}

	public double visualX() {
		return visualX;
	}

	public double visualY() {
		return visualY;
	}

	public double visualZ() {
		return visualZ;
	}

	void copyFrom(DancePose other) {
		dx = other.dx;
		dy = other.dy;
		dz = other.dz;
		orbitYawRad = other.orbitYawRad;
		spinYawRad = other.spinYawRad;
		rollRad = other.rollRad;
		tangentLeanRad = other.tangentLeanRad;
		pitchRad = other.pitchRad;
		scaleX = other.scaleX;
		scaleY = other.scaleY;
		scaleZ = other.scaleZ;
		visualX = other.visualX;
		visualY = other.visualY;
		visualZ = other.visualZ;
	}

	static void blend(DancePose from, DancePose to, double alpha, DancePose out) {
		out.dx = DanceMotionProfile.lerp(from.dx, to.dx, alpha);
		out.dy = DanceMotionProfile.lerp(from.dy, to.dy, alpha);
		out.dz = DanceMotionProfile.lerp(from.dz, to.dz, alpha);
		out.orbitYawRad = (float) DanceMotionProfile.lerpAngle(from.orbitYawRad, to.orbitYawRad, alpha);
		out.spinYawRad = (float) DanceMotionProfile.lerpAngle(from.spinYawRad, to.spinYawRad, alpha);
		out.rollRad = (float) DanceMotionProfile.lerp(from.rollRad, to.rollRad, alpha);
		out.tangentLeanRad = (float) DanceMotionProfile.lerp(from.tangentLeanRad, to.tangentLeanRad, alpha);
		out.pitchRad = (float) DanceMotionProfile.lerp(from.pitchRad, to.pitchRad, alpha);
		out.scaleX = (float) DanceMotionProfile.lerp(from.scaleX, to.scaleX, alpha);
		out.scaleY = (float) DanceMotionProfile.lerp(from.scaleY, to.scaleY, alpha);
		out.scaleZ = (float) DanceMotionProfile.lerp(from.scaleZ, to.scaleZ, alpha);
		out.visualX = DanceMotionProfile.lerp(from.visualX, to.visualX, alpha);
		out.visualY = DanceMotionProfile.lerp(from.visualY, to.visualY, alpha);
		out.visualZ = DanceMotionProfile.lerp(from.visualZ, to.visualZ, alpha);
	}
}
