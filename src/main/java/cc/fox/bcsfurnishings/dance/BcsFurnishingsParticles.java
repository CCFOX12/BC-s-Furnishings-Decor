package cc.fox.bcsfurnishings.dance;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class BcsFurnishingsParticles {
	public static final ParticleType<ColorParticleOption> CHRISTMAS_FIREFLY = FabricParticleTypes.complex(
			false, ColorParticleOption::codec, ColorParticleOption::streamCodec);

	private BcsFurnishingsParticles() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, BcsFurnishings.id("christmas_firefly"), CHRISTMAS_FIREFLY);
	}
}
