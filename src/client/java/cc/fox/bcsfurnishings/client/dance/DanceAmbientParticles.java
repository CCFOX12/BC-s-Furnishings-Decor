package cc.fox.bcsfurnishings.client.dance;

import cc.fox.bcsfurnishings.dance.BcsFurnishingsParticles;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

public final class DanceAmbientParticles {
	private DanceAmbientParticles() {
	}

	public static void tick(Minecraft client, ClientLevel level, BlockPos jukeboxPos, int minHomeY, int maxHomeY) {
		Player player = client.player;
		if (player == null || jukeboxPos.distToCenterSqr(player.position())
				> DanceMotionProfile.AMBIENT_MAX_DIST * DanceMotionProfile.AMBIENT_MAX_DIST) {
			return;
		}
		ParticleStatus status = client.options.particles().get();
		int attempts;
		if (status == ParticleStatus.MINIMAL) {
			return;
		}
		if (status == ParticleStatus.DECREASED) {
			attempts = DanceMotionProfile.AMBIENT_SPAWN_DECREASED;
		} else {
			attempts = DanceMotionProfile.AMBIENT_SPAWN_ALL;
		}
		RandomSource random = level.random;
		double yMin = minHomeY + DanceMotionProfile.AMBIENT_Y_MIN;
		double yMax = maxHomeY + DanceMotionProfile.AMBIENT_Y_MAX;
		double ySpan = Math.max(0.01, yMax - yMin);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int i = 0; i < attempts; i++) {
			double radius = DanceMotionProfile.AMBIENT_RADIUS * Math.sqrt(random.nextDouble());
			double theta = random.nextDouble() * Math.PI * 2.0;
			double x = jukeboxPos.getX() + 0.5 + radius * Math.cos(theta);
			double z = jukeboxPos.getZ() + 0.5 + radius * Math.sin(theta);
			double y = yMin + random.nextDouble() * ySpan;
			cursor.set(x, y, z);
			BlockState state = level.getBlockState(cursor);
			if (state.isCollisionShapeFullBlock(level, cursor) || !state.getFluidState().isEmpty()) {
				continue;
			}
			int color = DanceMotionProfile.AMBIENT_COLORS[random.nextInt(DanceMotionProfile.AMBIENT_COLORS.length)];
			double vx = (random.nextDouble() - 0.5) * 0.02;
			double vy = 0.004 + random.nextDouble() * 0.012;
			double vz = (random.nextDouble() - 0.5) * 0.02;
			level.addParticle(ColorParticleOption.create(BcsFurnishingsParticles.CHRISTMAS_FIREFLY, color),
					x, y, z, vx, vy, vz);
		}
	}
}
