package cc.fox.bcsfurnishings.dance;

/**
 * Shared motion kernel and style constants. Song BPM / offset live on DanceChart JSON.
 * Geo rest face is Head north UV at z=-4 (Minecraft -Z). {@code orbitYaw = atan2(ox, oz)}
 * faces the jukebox. Native ROTATION is {@code tryRotateByBlockstate}, not preRenderPass.
 */
public final class DanceMotionProfile {
	public static final double ORBIT_RADIUS = 1.25;
	public static final double TRANSITION_TICKS = 6.0;
	public static final double SONG_END_PADDING_SEC = 1.0;
	public static final double SECTION_BLEND_BEATS = 0.5;

	public static final double CROUCH_END = 0.14;
	public static final double AIR_END = 0.82;
	public static final double AIR_PEAK_U = 0.12;
	/** One landing cushion as a fraction of hop height. y=0 on land used to look like a scale twitch. */
	public static final double LAND_BOUNCE = 0.14;
	public static final double LAND_SQUASH = 0.22;

	public static final double HOP_HEIGHT_1 = 0.32;
	public static final double HOP_HEIGHT_2 = 0.38;
	public static final double MOVE_HOP_HEIGHT = 0.50;

	public static final double TILT_ROLL_DEG = 14.0;
	public static final double MOVE_PITCH_DEG = 12.0;
	public static final double SPIN_OVERSHOOT = 1.2;
	public static final double INDIVIDUAL_JITTER = 0.08;

	public static final double BALL_HOP_SCALE = 1.00;
	public static final double BALL_SQUASH_SCALE = 1.00;
	public static final double BALL_LANDING_DAMPING = 4.5;
	public static final double STAYBALL_HOP_SCALE = 0.85;
	public static final double STAYBALL_SQUASH_SCALE = 1.22;
	public static final double STAYBALL_LANDING_DAMPING = 3.4;

	public static final float SCALE_Y_MIN = 0.70F;
	public static final float SCALE_Y_MAX = 1.35F;

	public static final double SWAY_ROLL_DEG = 8.0;
	public static final double SWAY_BREATH = 0.045;
	public static final double SWAY_ENERGY_BASE = 0.35;
	public static final double SWAY_ENERGY_SPAN = 0.65;

	public static final double LIGHT_BOUNCE_HOP_SCALE = 0.60;
	public static final double LIGHT_BOUNCE_TILT_DEG = 8.0;

	public static final double CAMPFIRE_ENERGY_BASE = 0.75;
	public static final double CAMPFIRE_ENERGY_SPAN = 0.25;

	public static final double LIGHT_SAMPLE_Y = 0.25;
	public static final double BOUNCE_ENERGY_BASE = 0.45;
	public static final double BOUNCE_ENERGY_SPAN = 0.55;

	public static final double FAREWELL_BOUNCE_SCALE = 0.65;
	public static final double FAREWELL_MOVE_SCALE = 0.75;
	public static final double FAREWELL_TILT_DEG = 8.0;

	public static final double GOSPEL_SWAY_DEG = 9.0;
	public static final double GOSPEL_NOD_DEG = 9.0;
	public static final double GOSPEL_BREATH = 0.05;
	public static final double GOSPEL_LIFT = 0.025;
	public static final double GOSPEL_GLOW_Y = 0.62;
	public static final double GOSPEL_GLOW_VY = 0.015;

	public static final double RADIAL_AMP = 0.24;
	public static final double RADIAL_HOP_SCALE = 0.50;
	public static final double RADIAL_NOD_DEG = 6.0;
	public static final double RADIAL_TILT_DEG = 8.0;

	public static final double CHOIR_LIFT = 0.075;
	public static final double CHOIR_BREATH = 0.06;
	public static final double CHOIR_NOD_DEG = 8.0;
	public static final double CHOIR_SWAY_DEG = 7.0;

	public static final double WAVE_LIFT = 0.14;
	public static final double WAVE_BREATH = 0.08;
	public static final double WAVE_PITCH_DEG = 7.0;
	public static final double WAVE_CREST = 0.45;
	public static final double WAVE_GLOW_Y = 0.65;
	public static final double WAVE_GLOW_VY = 0.015;

	public static final double JINGLE_WAVE_ENERGY_BASE = 0.65;
	public static final double JINGLE_WAVE_ENERGY_SPAN = 0.35;
	public static final double JINGLE_WAVE_CREST = 0.52;
	public static final double JINGLE_WAVE_HOP = 0.28;
	public static final double JINGLE_WAVE_ROLL_DEG = 14.0;
	public static final double JINGLE_WAVE_PITCH_DEG = 6.0;
	public static final double JINGLE_WAVE_IDLE_ROLL_DEG = 4.0;
	public static final double JINGLE_WAVE_GLOW_Y = 0.60;
	public static final double JINGLE_WAVE_GLOW_VY = 0.025;
	public static final double JINGLE_WAVE_GLOW_PHASE = 0.45;

	public static final double GROOVE_STRONG_HOP = 0.24;
	public static final double GROOVE_WEAK_HOP = 0.14;
	public static final double GROOVE_SWAY_DEG = 16.0;
	public static final double GROOVE_NOD_DEG = 6.0;
	public static final double GROOVE_RADIAL_AMP = 0.08;

	public static final double PAIR_SWAP_IDLE_HOP_SCALE = 0.55;
	public static final double PAIR_SWAP_HOP_SCALE = 0.72;
	public static final double PAIR_SWAP_OUTER_ARC = 0.22;
	public static final double PAIR_SWAP_INNER_ARC = 0.18;
	public static final double PAIR_SWAP_TILT_DEG = 10.0;
	public static final double PAIR_SWAP_LEAN_DEG = 10.0;

	public static final double STAR_RADIAL_AMP = 0.18;
	public static final double STAR_ACTIVE_HOP = 0.34;
	public static final double STAR_IDLE_HOP = 0.08;
	public static final double STAR_TILT_DEG = 13.0;
	public static final double STAR_IDLE_TILT_SCALE = 0.4;
	public static final double STAR_NOD_DEG = 7.0;

	public static final double HEART_VY = 0.02;
	public static final double SPARK_VY = 0.02;
	public static final double SNOWFLAKE_JITTER = 0.06;

	public static final double POP_SHIMMY_BACK_HOP = 0.30;
	public static final double POP_SHIMMY_DOWN_HOP = 0.12;
	public static final double POP_SHIMMY_SPIN_DEG = 34.0;
	public static final double POP_SHIMMY_ROLL_DEG = 14.0;
	public static final double POP_SHIMMY_PITCH_DEG = 5.0;
	public static final double POP_SHIMMY_IN_AMP = 0.08;
	public static final double POP_SHIMMY_DOWN_ROLL_DEG = 7.0;
	public static final double POP_SHIMMY_OUT_AMP = 0.04;
	public static final double POP_SHIMMY_HEART_Y = 0.62;

	public static final double SLEIGH_STRONG_HOP = 0.20;
	public static final double SLEIGH_WEAK_HOP = 0.12;
	public static final double SLEIGH_ROLL_DEG = 10.0;
	public static final double SLEIGH_LEAN_DEG = 7.0;
	public static final double SLEIGH_SPIN_DEG = 12.0;
	public static final double SLEIGH_PITCH_DEG = 5.0;
	public static final double SLEIGH_STRONG_RADIAL = 0.04;
	public static final double SLEIGH_WEAK_RADIAL = -0.03;
	public static final double SLEIGH_FIREWORK_Y = 0.36;
	public static final double SLEIGH_FIREWORK_VY = 0.02;

	public static final double CELTIC_GLIDE_RADIAL = 0.08;
	public static final double CELTIC_HOLD_RADIAL = 0.07;
	public static final double CELTIC_GLIDE_HOP_0 = 0.09;
	public static final double CELTIC_GLIDE_HOP_WEAK = 0.03;
	public static final double CELTIC_GLIDE_SY_0 = 0.05;
	public static final double CELTIC_GLIDE_SY_WEAK = 0.025;
	public static final double CELTIC_ROLL_DEG = 7.0;
	public static final double CELTIC_SPIN_DEG = 10.0;
	public static final double CELTIC_LEAN_DEG = 4.0;
	public static final double CELTIC_GLIDE_PITCH_DEG = 4.0;
	public static final double CELTIC_HOLD_HOP = 0.06;
	public static final double CELTIC_HOLD_SY = 0.04;
	public static final double CELTIC_HOLD_PITCH_DEG = 6.0;
	public static final double CELTIC_SNOW_Y = 0.46;
	public static final double CELTIC_SNOW_VY = -0.012;
	public static final double CELTIC_GLOW_Y = 0.44;
	public static final double CELTIC_GLOW_VY = 0.014;

	public static final double AURORA_RADIAL_AMP = 0.18;
	public static final double AURORA_STRONG_HOP = 0.15;
	public static final double AURORA_PASSIVE_HOP = 0.04;
	public static final double AURORA_WEAK_HOP = 0.04;
	public static final double AURORA_ACTIVE_SY = 0.06;
	public static final double AURORA_PASSIVE_SY = 0.03;
	public static final double AURORA_WEAK_SY = 0.03;
	public static final double AURORA_ACTIVE_PITCH_DEG = 7.0;
	public static final double AURORA_PASSIVE_PITCH_DEG = 5.0;
	public static final double AURORA_ROLL_DEG = 6.0;
	public static final double AURORA_WEAK_ROLL_DEG = 5.0;
	public static final double AURORA_SNOW_Y = 0.52;
	public static final double AURORA_SNOW_VY = -0.014;
	public static final double AURORA_GLOW_Y = 0.45;
	public static final double AURORA_GLOW_VY = 0.015;

	public static final double RETRO_SNARE_HOP = 0.22;
	public static final double RETRO_KICK_HOP = 0.07;
	public static final double RETRO_STEP_DEG = 15.0;
	public static final double RETRO_LEAN_DEG = 11.0;
	public static final double RETRO_SPIN_DEG = 14.0;
	public static final double RETRO_NOD_DEG = 7.0;
	public static final double RETRO_RADIAL_AMP = 0.09;
	public static final double RETRO_SPARK_Y = 0.52;

	public static final double DISCO_PULSE_SNARE_HOP = 0.15;
	public static final double DISCO_PULSE_KICK_HOP = 0.09;
	public static final double DISCO_PULSE_SNARE_ROLL_DEG = 14.0;
	public static final double DISCO_PULSE_KICK_ROLL_DEG = 9.0;
	public static final double DISCO_PULSE_SNARE_SPIN_DEG = 22.0;
	public static final double DISCO_PULSE_KICK_SPIN_DEG = 12.0;
	public static final double DISCO_PULSE_SNARE_PITCH_DEG = 7.0;
	public static final double DISCO_PULSE_KICK_PITCH_DEG = 5.0;
	public static final double DISCO_PULSE_STEP_DEG = 5.0;
	public static final double DISCO_PULSE_SNARE_RADIAL = -0.06;
	public static final double DISCO_PULSE_KICK_RADIAL = 0.04;
	public static final double DISCO_PULSE_SPARK_Y = 0.48;

	public static final double DISCO_HUSTLE_IN1 = 0.14;
	public static final double DISCO_HUSTLE_IN2 = 0.24;
	public static final double DISCO_HUSTLE_OUT_MID = 0.17;
	public static final double DISCO_HUSTLE_HOP_1 = 0.13;
	public static final double DISCO_HUSTLE_HOP_2 = 0.16;
	public static final double DISCO_HUSTLE_HOP_3 = 0.19;
	public static final double DISCO_HUSTLE_HOP_4 = 0.15;
	public static final double DISCO_HUSTLE_ROLL_1_DEG = 11.0;
	public static final double DISCO_HUSTLE_ROLL_2_DEG = 13.0;
	public static final double DISCO_HUSTLE_ROLL_4_DEG = 10.0;
	public static final double DISCO_HUSTLE_PITCH_1_DEG = 5.0;
	public static final double DISCO_HUSTLE_PITCH_2_DEG = 4.0;
	public static final double DISCO_HUSTLE_PITCH_3_DEG = 6.0;
	public static final double DISCO_HUSTLE_PITCH_4_DEG = 6.0;
	public static final double DISCO_HUSTLE_TWIST_DEG = 18.0;
	public static final double DISCO_HUSTLE_SPARK_Y = 0.50;
	public static final double DISCO_HUSTLE_FIREWORK_Y = 0.42;
	public static final double DISCO_HUSTLE_FIREWORK_VY = 0.02;

	public static final double HEARTBREAK_OUT_U = 0.22;
	public static final double HEARTBREAK_HOLD_END = 0.76;
	public static final double HEARTBREAK_OUT_HOP = 0.22;
	public static final double HEARTBREAK_RETURN_HOP = 0.26;
	public static final double HEARTBREAK_OUT_RADIAL = 0.22;
	public static final double HEARTBREAK_SWAY_BREATH = 0.045;
	public static final double HEARTBREAK_ROLL_DEG = 10.0;
	public static final double HEARTBREAK_HOLD_PITCH_DEG = 7.0;
	public static final double HEARTBREAK_RETURN_PITCH_DEG = 6.0;
	public static final double HEARTBREAK_HEART_Y = 0.65;

	public static final double PARADE_INNER_RADIUS = 1.45;
	public static final double PARADE_OUTER_RADIUS = 2.35;
	public static final double PARADE_ROW_GAP_RAD = Math.toRadians(40.0);
	public static final double PARADE_FACING_CW = Math.PI / 2.0;
	public static final double PARADE_REST_BREATH = 0.025;
	public static final double PARADE_SWAY_HOP = 0.035;
	public static final double PARADE_SWAY_SY = 0.04;
	public static final double PARADE_SWAY_ROLL_DEG = 13.0;
	public static final double PARADE_SWAY_SPIN_DEG = 9.0;
	public static final double PARADE_SWAY_PITCH_DEG = 3.5;
	public static final double PARADE_STRUT_LANE_SPIN_DEG = 8.0;

	public static final double PARADE_FANFARE_HOP = 0.16;
	public static final double PARADE_FANFARE_ROLL_DEG = 11.0;
	public static final double PARADE_FANFARE_PITCH_DEG = 6.0;
	public static final double PARADE_FANFARE_SALUTE_SY = 0.04;
	public static final double PARADE_FANFARE_SALUTE_PITCH_DEG = 4.0;
	public static final double PARADE_FANFARE_FIREWORK_Y = 0.45;
	public static final double PARADE_FANFARE_FIREWORK_VY = 0.02;
	public static final double PARADE_FANFARE_SPARK_Y = 0.50;

	public static final double PARADE_MARCH_STRONG_HOP = 0.13;
	public static final double PARADE_MARCH_WEAK_HOP = 0.08;
	public static final double PARADE_MARCH_ROLL_DEG = 12.0;
	public static final double PARADE_MARCH_STRONG_PITCH_DEG = 5.5;
	public static final double PARADE_MARCH_WEAK_PITCH_DEG = 3.0;
	public static final double PARADE_MARCH_SPIN_DEG = 9.0;

	public static final double PARADE_STRUT_STRONG_HOP = 0.19;
	public static final double PARADE_STRUT_WEAK_HOP = 0.12;
	public static final double PARADE_STRUT_RADIUS_AMP = 0.08;
	public static final double PARADE_STRUT_ROLL_DEG = 15.0;
	public static final double PARADE_STRUT_SPIN_DEG = 14.0;
	public static final double PARADE_STRUT_STRONG_PITCH_DEG = 6.5;
	public static final double PARADE_STRUT_WEAK_PITCH_DEG = 4.0;
	public static final double PARADE_STRUT_SPARK_Y = 0.48;

	public static final double PARADE_STOP_HOP_0 = 0.19;
	public static final double PARADE_STOP_HOP_1 = 0.15;
	public static final double PARADE_STOP_ROLL_DEG = 12.0;
	public static final double PARADE_STOP_PITCH_DEG = 7.0;
	public static final double PARADE_STOP_SPIN_DEG = 10.0;
	public static final double PARADE_STOP_SALUTE_SY = 0.045;
	public static final double PARADE_STOP_SALUTE_PITCH_DEG = 6.0;
	public static final double PARADE_STOP_GLANCE_DEG = 18.0;

	public static final double PARADE_BANJO_OUTER_OUT = 0.22;
	public static final double PARADE_BANJO_INNER_IN = 0.18;
	public static final double PARADE_BANJO_STRONG_HOP = 0.17;
	public static final double PARADE_BANJO_WEAK_HOP = 0.11;
	public static final double PARADE_BANJO_ROLL_DEG = 20.0;
	public static final double PARADE_BANJO_TURN_DEG = 22.0;
	public static final double PARADE_BANJO_STRUM_SPIN_DEG = 17.0;
	public static final double PARADE_BANJO_PITCH_DEG = 9.0;
	public static final double PARADE_BANJO_COMPANION_HOP = 0.025;
	public static final double PARADE_BANJO_COMPANION_SY = 0.035;
	public static final double PARADE_BANJO_COMPANION_ROLL_DEG = 11.0;
	public static final double PARADE_BANJO_COMPANION_SPIN_DEG = 8.0;
	public static final double PARADE_BANJO_COMPANION_PITCH_DEG = 3.0;

	public static final double PARADE_FINALE_STRONG_HOP = 0.21;
	public static final double PARADE_FINALE_WEAK_HOP = 0.14;
	public static final double PARADE_FINALE_OUTER_RADIAL = 0.09;
	public static final double PARADE_FINALE_INNER_RADIAL = 0.05;
	public static final double PARADE_FINALE_TWIRL_PITCH_DEG = 6.0;
	public static final double PARADE_FINALE_FIREWORK_Y = 0.48;
	public static final double PARADE_FINALE_FIREWORK_VY = 0.025;
	public static final double PARADE_FINALE_SPARK_Y = 0.50;

	/** Slot 0 = north, clockwise. Claim homes only, not orbit radius. */
	public static final int[] HOME_DX = {0, 1, 1, 1, 0, -1, -1, -1};
	public static final int[] HOME_DZ = {-1, -1, 0, 1, 1, 1, 0, -1};
	/** Same Y, flush-buried +1, grass-covered +2, then hanging/below -1. */
	public static final int[] HOME_DY = {0, 1, 2, -1};

	public static final double AMBIENT_RADIUS = 10.0;
	public static final double AMBIENT_MAX_DIST = 48.0;
	public static final double AMBIENT_Y_MIN = 0.2;
	public static final double AMBIENT_Y_MAX = 2.5;
	public static final int AMBIENT_SPAWN_ALL = 2;
	public static final int AMBIENT_SPAWN_DECREASED = 1;
	public static final int AMBIENT_LIFE_MIN = 40;
	public static final int AMBIENT_LIFE_MAX = 80;
	public static final float AMBIENT_FRICTION = 0.96F;
	public static final float AMBIENT_QUAD_MIN = 0.06F;
	public static final float AMBIENT_QUAD_MAX = 0.11F;
	public static final float AMBIENT_BLINK_SEC_MIN = 1.4F;
	public static final float AMBIENT_BLINK_SEC_MAX = 2.4F;
	public static final float AMBIENT_BLINK_BASE = 0.30F;
	public static final float AMBIENT_BLINK_SPAN = 0.70F;
	public static final float AMBIENT_FADE_OUT = 0.3F;
	public static final float AMBIENT_FADE_IN = 0.5F;
	public static final float AMBIENT_WANDER_MIN = -0.05F;
	public static final float AMBIENT_WANDER_SPAN = 0.1F;
	public static final float AMBIENT_WANDER_CHANCE = 0.95F;
	/** ARGB, opaque. RGB-only values would spawn invisible. */
	public static final int[] AMBIENT_COLORS = {0xFFE23030, 0xFF2F9B48, 0xFFF0C43A};

	private DanceMotionProfile() {
	}

	public static double theta(int slot) {
		return slot * (Math.PI / 4.0);
	}

	public static double ringX(double theta) {
		return ringX(ORBIT_RADIUS, theta);
	}

	public static double ringX(double radius, double theta) {
		return radius * Math.sin(theta);
	}

	public static double ringZ(double theta) {
		return ringZ(ORBIT_RADIUS, theta);
	}

	public static double ringZ(double radius, double theta) {
		return -radius * Math.cos(theta);
	}

	public static double bounceEnergy(double energy) {
		return BOUNCE_ENERGY_BASE + BOUNCE_ENERGY_SPAN * clamp01(energy);
	}

	public static double swayEnergy(double energy) {
		return SWAY_ENERGY_BASE + SWAY_ENERGY_SPAN * clamp01(energy);
	}

	public static int hopBeats(int beatsPerBar) {
		return Math.max(1, beatsPerBar - 2);
	}

	public static double moveLandOffset(int hopBeats) {
		return hopBeats + 2.0 * AIR_END;
	}

	public static double easeInOutCubic(double t) {
		t = clamp01(t);
		if (t < 0.5) {
			return 4.0 * t * t * t;
		}
		double u = -2.0 * t + 2.0;
		return 1.0 - (u * u * u) / 2.0;
	}

	public static double easeOutBack(double w, double s) {
		w = clamp01(w);
		double wm1 = w - 1.0;
		return 1.0 + (s + 1.0) * wm1 * wm1 * wm1 + s * wm1 * wm1;
	}

	public static double smoothstep(double t) {
		t = clamp01(t);
		return t * t * (3.0 - 2.0 * t);
	}

	public static double clamp01(double t) {
		if (t < 0.0) {
			return 0.0;
		}
		if (t > 1.0) {
			return 1.0;
		}
		return t;
	}

	public static double lerp(double a, double b, double t) {
		return a + (b - a) * t;
	}

	public static double lerpAngle(double from, double to, double t) {
		double diff = wrapPi(to - from);
		return from + diff * t;
	}

	public static double wrapPi(double angle) {
		double twoPi = Math.PI * 2.0;
		angle = (angle + Math.PI) % twoPi;
		if (angle < 0.0) {
			angle += twoPi;
		}
		return angle - Math.PI;
	}

	public static double hopY(double t, double height) {
		if (t < CROUCH_END) {
			return 0.0;
		}
		if (t < AIR_END) {
			double u = (t - CROUCH_END) / (AIR_END - CROUCH_END);
			return height * 4.0 * u * (1.0 - u);
		}
		double v = clamp01((t - AIR_END) / (1.0 - AIR_END));
		return height * LAND_BOUNCE * Math.sin(Math.PI * v);
	}

	public static double hopSy(double t, boolean firstHop, double squash, double damping) {
		double crouch = 1.0 - (firstHop ? 0.16 : 0.08) * squash;
		double peak = 1.0 + 0.22 * squash;
		if (t < CROUCH_END) {
			double a = smoothstep(t / CROUCH_END);
			return lerp(1.0, crouch, a);
		}
		if (t < AIR_END) {
			double u = (t - CROUCH_END) / (AIR_END - CROUCH_END);
			if (u < AIR_PEAK_U) {
				double a = smoothstep(u / AIR_PEAK_U);
				return lerp(crouch, peak, a);
			}
			double a = smoothstep((u - AIR_PEAK_U) / (1.0 - AIR_PEAK_U));
			return lerp(peak, 1.0, a);
		}
		double v = clamp01((t - AIR_END) / (1.0 - AIR_END));
		return 1.0 - (LAND_SQUASH * squash) * Math.exp(-damping * v) * Math.sin(Math.PI * v);
	}

	public static double hashJitter(long jukeboxLong, int homeSlot, int homeY) {
		long x = jukeboxLong ^ ((long) homeSlot + 1L) * 0x9E3779B97F4A7C15L;
		x ^= (long) homeY * 0xC2B2AE3D27D4EB4FL;
		x ^= x >>> 33;
		x *= 0xff51afd7ed558ccdL;
		x ^= x >>> 33;
		x *= 0xc4ceb9fe1a85ec53L;
		x ^= x >>> 33;
		double unit = (x >>> 11) * (1.0 / (1L << 53));
		return (unit * 2.0 - 1.0) * INDIVIDUAL_JITTER;
	}

	public static long mix64(long a, long b) {
		long x = a ^ (b * 0x9E3779B97F4A7C15L);
		x ^= x >>> 33;
		x *= 0xff51afd7ed558ccdL;
		x ^= x >>> 33;
		return x;
	}

	public static boolean crossed(double prev, double curr, double offsetInCycle, double cycle) {
		if (curr < prev || cycle <= 0.0) {
			return false;
		}
		long k0 = (long) Math.floor((prev - offsetInCycle) / cycle);
		long k1 = (long) Math.floor((curr - offsetInCycle) / cycle);
		return k1 > k0;
	}
}
