package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.client.dance.DanceBinding;
import cc.fox.bcsfurnishings.client.dance.DanceChart;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class DanceParticles {
	private DanceParticles() {
	}

	static Vec3 ringWorldPos(DanceBinding binding, double theta) {
		return ringWorldPos(binding, DanceMotionProfile.ORBIT_RADIUS, theta);
	}

	static Vec3 ringWorldPos(DanceBinding binding, double radius, double theta) {
		Vec3 home = Vec3.atBottomCenterOf(binding.homePos);
		double danceX = binding.jukeboxPos.getX() + 0.5 + DanceMotionProfile.ringX(radius, theta);
		double danceZ = binding.jukeboxPos.getZ() + 0.5 + DanceMotionProfile.ringZ(radius, theta);
		double weight = DanceMotionProfile.clamp01(binding.currWeight);
		return new Vec3(
				DanceMotionProfile.lerp(home.x, danceX, weight),
				home.y,
				DanceMotionProfile.lerp(home.z, danceZ, weight)
		);
	}

	static int eventBar(double currBeat, double offsetInCycle, int beatsPerBar) {
		if (beatsPerBar <= 0) {
			return 0;
		}
		return Math.max(0, (int) Math.floor((currBeat - offsetInCycle) / beatsPerBar));
	}

	static int startSlot(DanceBinding binding, DanceChart chart, int eventBar) {
		return Math.floorMod(binding.homeSlot + chart.cumulativeSlotAtBar(eventBar), 8);
	}

	static void landDust(ClientLevel level, DanceBinding binding, int count, double theta) {
		landDust(level, binding, count, DanceMotionProfile.ORBIT_RADIUS, theta);
	}

	static void landDust(ClientLevel level, DanceBinding binding, int count, double radius, double theta) {
		Vec3 base = ringWorldPos(binding, radius, theta);
		BlockState state = level.getBlockState(binding.homePos);
		long mix = DanceMotionProfile.mix64(binding.jukeboxPos.asLong(), binding.homeSlot);
		int n = Math.max(1, count);
		for (int i = 0; i < n; i++) {
			double ox = (((mix >> (i * 8)) & 0xFF) / 255.0 - 0.5) * 0.18;
			double oz = (((mix >> (i * 8 + 3)) & 0xFF) / 255.0 - 0.5) * 0.18;
			level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state),
					base.x + ox, base.y + 0.02, base.z + oz, ox * 0.2, 0.08, oz * 0.2);
		}
		if (count >= 3) {
			level.addParticle(ParticleTypes.ELECTRIC_SPARK, base.x, base.y + 0.12, base.z, 0.0, 0.01, 0.0);
			level.addParticle(ParticleTypes.FIREWORK, base.x, base.y + 0.08, base.z, 0.0, 0.02, 0.0);
		}
	}

	static void hymnGlow(ClientLevel level, DanceBinding binding, DanceChart chart, double prevBeat, double currBeat) {
		int beatsPerBar = chart.beatsPerBar();
		if (!DanceMotionProfile.crossed(prevBeat, currBeat, 0.0, beatsPerBar)) {
			return;
		}
		int eventBar = eventBar(currBeat, 0.0, beatsPerBar);
		int startSlot = startSlot(binding, chart, eventBar);
		if (!picked(binding, eventBar, 2, 3)) {
			return;
		}
		endRod(level, binding, DanceMotionProfile.ORBIT_RADIUS, DanceMotionProfile.theta(startSlot),
				DanceMotionProfile.GOSPEL_GLOW_Y, DanceMotionProfile.GOSPEL_GLOW_VY);
	}

	static void note(ClientLevel level, DanceBinding binding, long bar, double theta) {
		note(level, binding, bar, DanceMotionProfile.ORBIT_RADIUS, theta);
	}

	static void note(ClientLevel level, DanceBinding binding, long bar, double radius, double theta) {
		long h = DanceMotionProfile.mix64(binding.jukeboxPos.asLong(), bar ^ (long) binding.homeSlot);
		Vec3 base = ringWorldPos(binding, radius, theta);
		double color = ((h >>> 16) & 23L) / 24.0;
		level.addParticle(ParticleTypes.NOTE, base.x, base.y + 0.55, base.z, color, 0.0, 0.0);
	}

	static void noteIfHashed(ClientLevel level, DanceBinding binding, long bar, double theta) {
		noteIfHashed(level, binding, bar, DanceMotionProfile.ORBIT_RADIUS, theta);
	}

	static void noteIfHashed(ClientLevel level, DanceBinding binding, long bar, double radius, double theta) {
		long hash = DanceMotionProfile.mix64(binding.jukeboxPos.asLong(), bar);
		int count = 1 + (int) ((hash >>> 1) & 1L);
		int slotA = Math.floorMod((int) hash, 8);
		int slotB = Math.floorMod((int) (hash >>> 8), 8);
		if (binding.homeSlot != slotA && !(count == 2 && binding.homeSlot == slotB)) {
			return;
		}
		note(level, binding, bar, radius, theta);
	}

	static void endRod(ClientLevel level, DanceBinding binding, double radius, double theta, double yOffset, double vy) {
		Vec3 base = ringWorldPos(binding, radius, theta);
		level.addParticle(ParticleTypes.END_ROD, base.x, base.y + yOffset, base.z, 0.0, vy, 0.0);
	}

	static void heart(ClientLevel level, DanceBinding binding, double radius, double theta, double yOffset) {
		Vec3 base = ringWorldPos(binding, radius, theta);
		level.addParticle(ParticleTypes.HEART, base.x, base.y + yOffset, base.z, 0.0, DanceMotionProfile.HEART_VY, 0.0);
	}

	static void snowflake(ClientLevel level, DanceBinding binding, double radius, double theta, double yOffset, double vy) {
		Vec3 base = ringWorldPos(binding, radius, theta);
		long mix = DanceMotionProfile.mix64(binding.jukeboxPos.asLong(), binding.homeSlot);
		double ox = (((mix) & 0xFF) / 255.0 - 0.5) * DanceMotionProfile.SNOWFLAKE_JITTER;
		double oz = (((mix >> 8) & 0xFF) / 255.0 - 0.5) * DanceMotionProfile.SNOWFLAKE_JITTER;
		level.addParticle(ParticleTypes.SNOWFLAKE, base.x + ox, base.y + yOffset, base.z + oz, 0.0, vy, 0.0);
	}

	static void spark(ClientLevel level, DanceBinding binding, double radius, double theta, double yOffset) {
		Vec3 base = ringWorldPos(binding, radius, theta);
		level.addParticle(ParticleTypes.ELECTRIC_SPARK, base.x, base.y + yOffset, base.z, 0.0, DanceMotionProfile.SPARK_VY, 0.0);
	}

	static void firework(ClientLevel level, DanceBinding binding, double radius, double theta, double yOffset, double vy) {
		Vec3 base = ringWorldPos(binding, radius, theta);
		level.addParticle(ParticleTypes.FIREWORK, base.x, base.y + yOffset, base.z, 0.0, vy, 0.0);
	}

	static boolean picked(DanceBinding binding, long bar, int minCount, int maxCount) {
		long hash = DanceMotionProfile.mix64(binding.jukeboxPos.asLong(), bar);
		int span = Math.max(0, maxCount - minCount);
		int count = minCount + (span == 0 ? 0 : (int) ((hash >>> 1) % (span + 1L)));
		if (binding.homeSlot == Math.floorMod((int) hash, 8)) {
			return true;
		}
		if (count >= 2 && binding.homeSlot == Math.floorMod((int) (hash >>> 8), 8)) {
			return true;
		}
		return count >= 3 && binding.homeSlot == Math.floorMod((int) (hash >>> 16), 8);
	}

	static double hopEnvelope(double t) {
		if (t < DanceMotionProfile.CROUCH_END || t >= DanceMotionProfile.AIR_END) {
			return 0.0;
		}
		double u = (t - DanceMotionProfile.CROUCH_END) / (DanceMotionProfile.AIR_END - DanceMotionProfile.CROUCH_END);
		return 4.0 * u * (1.0 - u);
	}
}
