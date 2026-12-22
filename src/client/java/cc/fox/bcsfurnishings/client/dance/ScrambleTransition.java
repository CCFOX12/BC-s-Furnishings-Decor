package cc.fox.bcsfurnishings.client.dance;

import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.BlockState;

final class ScrambleTransition {
	private static final DancePose TARGET = new DancePose();
	private static final DancePose PARTICLE = new DancePose();
	private static final double MIN_RADIUS = 0.95;
	private static final double RUN_OVERSHOOT = 0.45;

	private ScrambleTransition() {
	}

	private record Traits(double delay, double arrive, double dodgeAmp, int steps, double spinSign) {
		double startRun(boolean entering) {
			return this.delay + (entering ? 0.10 : 0.08);
		}
	}

	static void solveIn(DanceBinding binding, DanceChart chart, double progress01, float nativeYawRad, DancePose out) {
		DancePoseSolver.solveReadyPose(binding, chart, nativeYawRad, TARGET);
		double centerX = binding.jukeboxPos.getX() + 0.5;
		double centerZ = binding.jukeboxPos.getZ() + 0.5;
		double startX;
		double startZ;
		float startYaw;
		if (binding.hasCustomEnterStart) {
			startX = binding.enterStartX;
			startZ = binding.enterStartZ;
			startYaw = binding.enterStartYaw;
		} else {
			startX = binding.homePos.getX() + 0.5 - centerX;
			startZ = binding.homePos.getZ() + 0.5 - centerZ;
			startYaw = nativeYawRad;
		}
		double endX = TARGET.visualX - centerX;
		double endZ = TARGET.visualZ - centerZ;
		double u = DanceMotionProfile.clamp01(progress01);
		if (u >= 1.0 - 1e-6) {
			out.copyFrom(TARGET);
			return;
		}
		solvePath(binding, startX, startZ, startYaw, endX, endZ, TARGET.orbitYawRad, u, true, nativeYawRad, out);
	}

	static void solveOut(DanceBinding binding, double progress01, float nativeYawRad, DancePose out) {
		double centerX = binding.jukeboxPos.getX() + 0.5;
		double centerZ = binding.jukeboxPos.getZ() + 0.5;
		double endX = binding.homePos.getX() + 0.5 - centerX;
		double endZ = binding.homePos.getZ() + 0.5 - centerZ;
		double u = DanceMotionProfile.clamp01(progress01);
		if (u >= 1.0 - 1e-6) {
			fillRel(binding, endX, endZ, 0.0, 1.0, nativeYawRad, 0.0F, 0.0F, 0.0F, out);
			out.dx = 0.0;
			out.dy = 0.0;
			out.dz = 0.0;
			out.visualX = binding.homePos.getX() + 0.5;
			out.visualY = binding.homePos.getY();
			out.visualZ = binding.homePos.getZ() + 0.5;
			out.orbitYawRad = nativeYawRad;
			out.spinYawRad = 0.0F;
			out.rollRad = 0.0F;
			out.tangentLeanRad = 0.0F;
			out.pitchRad = 0.0F;
			applyScale(out, 1.0);
			return;
		}
		solvePath(
				binding,
				binding.exitStartX,
				binding.exitStartZ,
				binding.exitStartYaw,
				endX,
				endZ,
				nativeYawRad,
				u,
				false,
				nativeYawRad,
				out
		);
	}

	static void tickParticles(ClientLevel level, DanceBinding binding, double prevFrac, double currFrac, boolean entering) {
		if (level == null || binding.jukeboxPos == null || binding.chart == null) {
			return;
		}
		Traits traits = traits(binding);
		double startRun = traits.startRun(entering);
		double arrive = traits.arrive;
		if (currFrac < startRun && prevFrac < startRun) {
			return;
		}
		float nativeYaw = DanceManager.nativeYawRad(level, binding.homePos);
		double runSpan = arrive - startRun;
		if (runSpan > 1e-4 && currFrac > startRun && prevFrac < arrive) {
			double prevRunU = DanceMotionProfile.clamp01((prevFrac - startRun) / runSpan);
			double currRunU = DanceMotionProfile.clamp01((currFrac - startRun) / runSpan);
			double prevPhase = prevRunU * traits.steps;
			double currPhase = currRunU * traits.steps;
			if (DanceMotionProfile.crossed(prevPhase, currPhase, DanceMotionProfile.AIR_END, 1.0)) {
				solveAt(binding, currFrac, entering, nativeYaw, PARTICLE);
				emitBlockDust(level, binding, PARTICLE.visualX, PARTICLE.visualY, PARTICLE.visualZ, 1);
			}
		}
		if (prevFrac < arrive && currFrac >= arrive) {
			solveAt(binding, arrive, entering, nativeYaw, PARTICLE);
			emitBlockDust(level, binding, PARTICLE.visualX, PARTICLE.visualY, PARTICLE.visualZ, 2);
			level.addParticle(
					ParticleTypes.CLOUD,
					PARTICLE.visualX,
					PARTICLE.visualY + 0.05,
					PARTICLE.visualZ,
					0.0,
					0.01,
					0.0
			);
		}
	}

	private static void solveAt(DanceBinding binding, double frac, boolean entering, float nativeYaw, DancePose out) {
		if (entering) {
			solveIn(binding, binding.chart, frac, nativeYaw, out);
		} else {
			solveOut(binding, frac, nativeYaw, out);
		}
	}

	private static void solvePath(
			DanceBinding binding,
			double startX,
			double startZ,
			float startYaw,
			double endX,
			double endZ,
			float endYaw,
			double u,
			boolean entering,
			float nativeYawRad,
			DancePose out
	) {
		Traits traits = traits(binding);
		double r0 = Math.hypot(startX, startZ);
		double r1 = Math.hypot(endX, endZ);
		double theta0 = r0 < 1e-4 ? 0.0 : Math.atan2(startX, -startZ);
		double theta1 = r1 < 1e-4 ? theta0 : Math.atan2(endX, -endZ);
		if (r0 < MIN_RADIUS) {
			r0 = MIN_RADIUS;
		}
		if (r1 < MIN_RADIUS) {
			r1 = MIN_RADIUS;
		}
		double dTheta = DanceMotionProfile.wrapPi(theta1 - theta0);
		double startRun = traits.startRun(entering);
		double arrive = Math.max(startRun + 0.08, traits.arrive);
		double hopScale = binding.stayball ? DanceMotionProfile.STAYBALL_HOP_SCALE : DanceMotionProfile.BALL_HOP_SCALE;
		double squash = binding.stayball ? DanceMotionProfile.STAYBALL_SQUASH_SCALE : DanceMotionProfile.BALL_SQUASH_SCALE;
		double damping = binding.stayball ? DanceMotionProfile.STAYBALL_LANDING_DAMPING : DanceMotionProfile.BALL_LANDING_DAMPING;
		float lookYaw = facingAlong(r0, theta0, r1, dTheta, traits.dodgeAmp, 0.0);

		if (u < startRun) {
			double hopY = 0.0;
			double sy = 1.0;
			float orbitYaw = startYaw;
			float spin = 0.0F;
			if (u < traits.delay) {
				fillRel(binding, startX, startZ, 0.0, 1.0, startYaw, 0.0F, 0.0F, 0.0F, out);
				return;
			}
			double p = DanceMotionProfile.clamp01((u - traits.delay) / Math.max(1e-4, startRun - traits.delay));
			hopY = 0.14 * Math.sin(Math.PI * p);
			sy = 1.0 + 0.08 * Math.sin(Math.PI * p);
			orbitYaw = (float) DanceMotionProfile.lerpAngle(startYaw, lookYaw, p);
			spin = (float) (traits.spinSign * Math.toRadians(18.0) * Math.sin(Math.PI * 2.0 * p));
			fillRel(binding, startX, startZ, hopY, sy, orbitYaw, spin, 0.0F, 0.0F, out);
			return;
		}

		if (u < arrive) {
			double runSpan = Math.max(1e-4, arrive - startRun);
			double runU = DanceMotionProfile.clamp01((u - startRun) / runSpan);
			double[] xz = sampleRun(r0, theta0, r1, dTheta, traits.dodgeAmp, runU);
			float runYaw = facingAlong(r0, theta0, r1, dTheta, traits.dodgeAmp, runU);
			if (runU > 0.85) {
				runYaw = (float) DanceMotionProfile.lerpAngle(runYaw, endYaw, (runU - 0.85) / 0.15);
			}
			double stepPhase = runU * traits.steps;
			double st = stepPhase - Math.floor(stepPhase);
			int stepIdx = (int) Math.floor(stepPhase);
			double runFade = Math.min(1.0, Math.min(runU / 0.12, (1.0 - runU) / 0.15));
			double hopY = DanceMotionProfile.hopY(st, 0.13 * hopScale) * runFade;
			double sy = DanceMotionProfile.lerp(1.0, DanceMotionProfile.hopSy(st, (stepIdx & 1) == 0, squash, damping), runFade);
			double side = (stepIdx & 1) == 0 ? 1.0 : -1.0;
			double roll = side * Math.toRadians(16.0) * hopEnvelope(st) * runFade;
			double pitch = runU > 0.86
					? Math.toRadians(9.0) * Math.sin(Math.PI * (runU - 0.86) / 0.14)
					: -Math.toRadians(13.0) * runFade;
			double spin = side * Math.toRadians(14.0) * Math.sin(Math.PI * st) * runFade;
			fillRel(binding, xz[0], xz[1], hopY, sy, runYaw, (float) spin, (float) roll, (float) pitch, out);
			return;
		}

		double settleU = DanceMotionProfile.clamp01((u - arrive) / Math.max(1e-4, 1.0 - arrive));
		double[] end = polarToRel(r1, theta1);
		float startSettleYaw = facingAlong(r0, theta0, r1, dTheta, traits.dodgeAmp, 1.0);
		startSettleYaw = (float) DanceMotionProfile.lerpAngle(startSettleYaw, endYaw, 1.0);
		float orbitYaw = (float) DanceMotionProfile.lerpAngle(startSettleYaw, endYaw, settleU);
		double sy = 1.0 + 0.06 * Math.sin(Math.PI * settleU);
		double pitch = Math.toRadians(4.0) * Math.sin(Math.PI * settleU);
		if (settleU >= 1.0 - 1e-6) {
			if (entering) {
				out.copyFrom(TARGET);
			} else {
				fillRel(binding, end[0], end[1], 0.0, 1.0, nativeYawRad, 0.0F, 0.0F, 0.0F, out);
			}
			return;
		}
		fillRel(binding, end[0], end[1], 0.0, sy, orbitYaw, 0.0F, 0.0F, (float) pitch, out);
	}

	private static Traits traits(DanceBinding binding) {
		long jukebox = binding.jukeboxPos != null ? binding.jukeboxPos.asLong() : 0L;
		long seed = DanceMotionProfile.mix64(jukebox, binding.homeSlot);
		double uDelay = unit16(seed, 0);
		double uArrive = unit16(seed, 16);
		double uDodge = unit16(seed, 32);
		int steps = 5 + (int) ((seed >>> 48) % 3L);
		double spinSign = ((seed >>> 8) & 1L) == 0L ? 1.0 : -1.0;
		int row = Math.floorMod(binding.homeSlot, 8) / 2;
		boolean slow = binding.stayball || row >= 3;
		double delay;
		if (row == 0 && !binding.stayball) {
			delay = 0.03 * uDelay;
		} else if (slow) {
			delay = 0.08 + 0.06 * uDelay;
		} else {
			delay = 0.03 + 0.05 * uDelay;
		}
		double arrive = slow ? 0.84 + 0.07 * uArrive : 0.76 + 0.10 * uArrive;
		arrive = Math.min(0.91, Math.max(0.76, arrive));
		double dodgeAmp = -0.14 + 0.40 * uDodge;
		return new Traits(delay, arrive, dodgeAmp, steps, spinSign);
	}

	private static double unit16(long seed, int shift) {
		return ((seed >>> shift) & 0xFFFFL) / 65535.0;
	}

	private static double[] sampleRun(double r0, double theta0, double r1, double dTheta, double dodgeAmp, double runU) {
		runU = DanceMotionProfile.clamp01(runU);
		double moveU = DanceMotionProfile.easeOutBack(runU, RUN_OVERSHOOT);
		double r = Math.max(MIN_RADIUS, DanceMotionProfile.lerp(r0, r1, DanceMotionProfile.smoothstep(runU))
				+ dodgeAmp * Math.sin(Math.PI * runU));
		double theta = theta0 + dTheta * moveU;
		return polarToRel(r, theta);
	}

	private static float facingAlong(double r0, double theta0, double r1, double dTheta, double dodgeAmp, double runU) {
		double[] a = sampleRun(r0, theta0, r1, dTheta, dodgeAmp, runU);
		double[] b = sampleRun(r0, theta0, r1, dTheta, dodgeAmp, runU + 0.01);
		double vx = b[0] - a[0];
		double vz = b[1] - a[1];
		if (vx * vx + vz * vz < 1e-8) {
			return (float) Math.atan2(-(r1 * Math.sin(theta0 + dTheta) - r0 * Math.sin(theta0)),
					-((-r1 * Math.cos(theta0 + dTheta)) - (-r0 * Math.cos(theta0))));
		}
		return (float) Math.atan2(-vx, -vz);
	}

	private static double[] polarToRel(double r, double theta) {
		return new double[] {
				DanceMotionProfile.ringX(r, theta),
				DanceMotionProfile.ringZ(r, theta)
		};
	}

	private static void fillRel(
			DanceBinding binding,
			double relX,
			double relZ,
			double hopY,
			double sy,
			float orbitYaw,
			float spin,
			float roll,
			float pitch,
			DancePose out
	) {
		hopY = Math.max(0.0, hopY);
		double centerX = binding.jukeboxPos.getX() + 0.5;
		double centerZ = binding.jukeboxPos.getZ() + 0.5;
		double homeX = binding.homePos.getX() + 0.5;
		double homeY = binding.homePos.getY();
		double homeZ = binding.homePos.getZ() + 0.5;
		out.dx = (centerX + relX) - homeX;
		out.dz = (centerZ + relZ) - homeZ;
		out.dy = hopY;
		out.visualX = centerX + relX;
		out.visualY = homeY + hopY;
		out.visualZ = centerZ + relZ;
		out.orbitYawRad = orbitYaw;
		out.spinYawRad = spin;
		out.rollRad = roll;
		out.tangentLeanRad = 0.0F;
		out.pitchRad = pitch;
		applyScale(out, sy);
	}

	private static void applyScale(DancePose out, double sy) {
		sy = Math.max(DanceMotionProfile.SCALE_Y_MIN, Math.min(DanceMotionProfile.SCALE_Y_MAX, sy));
		out.scaleY = (float) sy;
		float xz = (float) (1.0 / Math.sqrt(sy));
		out.scaleX = xz;
		out.scaleZ = xz;
	}

	private static double hopEnvelope(double t) {
		if (t < DanceMotionProfile.CROUCH_END || t >= DanceMotionProfile.AIR_END) {
			return 0.0;
		}
		double u = (t - DanceMotionProfile.CROUCH_END) / (DanceMotionProfile.AIR_END - DanceMotionProfile.CROUCH_END);
		return 4.0 * u * (1.0 - u);
	}

	private static void emitBlockDust(ClientLevel level, DanceBinding binding, double x, double y, double z, int count) {
		BlockState state = level.getBlockState(binding.homePos);
		long mix = DanceMotionProfile.mix64(binding.jukeboxPos.asLong(), binding.homeSlot);
		int n = Math.max(1, count);
		for (int i = 0; i < n; i++) {
			double ox = (((mix >> (i * 8)) & 0xFF) / 255.0 - 0.5) * 0.18;
			double oz = (((mix >> (i * 8 + 3)) & 0xFF) / 255.0 - 0.5) * 0.18;
			level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state),
					x + ox, y + 0.02, z + oz, ox * 0.2, 0.08, oz * 0.2);
		}
	}
}
