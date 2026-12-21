package cc.fox.bcsfurnishings.client.dance;

import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

public final class ChristmasFireflyParticle extends SingleQuadParticle {
	private final float blinkPhase;
	private final float blinkFreq;

	private ChristmasFireflyParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
			TextureAtlasSprite sprite) {
		super(level, x, y, z, xd, yd, zd, sprite);
		this.friction = DanceMotionProfile.AMBIENT_FRICTION;
		this.gravity = 0.0F;
		this.hasPhysics = false;
		this.speedUpWhenYMotionIsBlocked = true;
		this.quadSize = DanceMotionProfile.AMBIENT_QUAD_MIN
				+ this.random.nextFloat() * (DanceMotionProfile.AMBIENT_QUAD_MAX - DanceMotionProfile.AMBIENT_QUAD_MIN);
		this.blinkPhase = this.random.nextFloat() * ((float) Math.PI * 2.0F);
		float periodSec = DanceMotionProfile.AMBIENT_BLINK_SEC_MIN
				+ this.random.nextFloat() * (DanceMotionProfile.AMBIENT_BLINK_SEC_MAX - DanceMotionProfile.AMBIENT_BLINK_SEC_MIN);
		this.blinkFreq = (float) ((Math.PI * 2.0) / (periodSec * 20.0));
		setAlpha(0.0F);
	}

	@Override
	public Layer getLayer() {
		return Layer.TRANSLUCENT;
	}

	@Override
	public int getLightColor(float partialTick) {
		return LightTexture.FULL_BRIGHT;
	}

	@Override
	public void tick() {
		super.tick();
		BlockPos pos = BlockPos.containing(this.x, this.y, this.z);
		BlockState state = this.level.getBlockState(pos);
		if (state.isCollisionShapeFullBlock(this.level, pos) || !state.getFluidState().isEmpty()) {
			remove();
			return;
		}
		float progress = Mth.clamp(this.age / (float) this.lifetime, 0.0F, 1.0F);
		float fade = fadeEnvelope(progress, DanceMotionProfile.AMBIENT_FADE_OUT, DanceMotionProfile.AMBIENT_FADE_IN);
		float pulse = DanceMotionProfile.AMBIENT_BLINK_BASE + DanceMotionProfile.AMBIENT_BLINK_SPAN
				* (0.5F + 0.5F * (float) Math.sin(this.age * this.blinkFreq + this.blinkPhase));
		setAlpha(fade * pulse);
		if (this.random.nextFloat() > DanceMotionProfile.AMBIENT_WANDER_CHANCE || this.age == 1) {
			setParticleSpeed(wander(), wander(), wander());
		}
	}

	private double wander() {
		return DanceMotionProfile.AMBIENT_WANDER_MIN + DanceMotionProfile.AMBIENT_WANDER_SPAN * this.random.nextFloat();
	}

	private static float fadeEnvelope(float progress, float fadeOut, float fadeIn) {
		if (progress >= 1.0F - fadeOut) {
			return (1.0F - progress) / fadeOut;
		}
		if (progress <= fadeIn) {
			return progress / fadeIn;
		}
		return 1.0F;
	}

	public static final class Provider implements ParticleProvider<ColorParticleOption> {
		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(ColorParticleOption option, ClientLevel level, double x, double y, double z,
				double xd, double yd, double zd, RandomSource random) {
			ChristmasFireflyParticle particle = new ChristmasFireflyParticle(level, x, y, z, xd, yd, zd, sprites.get(random));
			particle.setColor(option.getRed(), option.getGreen(), option.getBlue());
			particle.setLifetime(random.nextIntBetweenInclusive(
					DanceMotionProfile.AMBIENT_LIFE_MIN, DanceMotionProfile.AMBIENT_LIFE_MAX));
			return particle;
		}
	}
}
