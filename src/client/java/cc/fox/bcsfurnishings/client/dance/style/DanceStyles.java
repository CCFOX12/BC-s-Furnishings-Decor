package cc.fox.bcsfurnishings.client.dance.style;

import cc.fox.bcsfurnishings.BcsFurnishings;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class DanceStyles {
	public static final String CAMPFIRE_RING = "campfire_ring";
	public static final String CAMPFIRE_RING_CCW = "campfire_ring_ccw";
	public static final String GENTLE_SWAY = "gentle_sway";
	public static final String LIGHT_BOUNCE = "light_bounce";
	public static final String FAREWELL_RING = "farewell_ring";
	public static final String FAREWELL_RING_CCW = "farewell_ring_ccw";
	public static final String GOSPEL_HYMN = "gospel_hymn";
	public static final String RADIAL_BREATHE = "radial_breathe";
	public static final String CHOIR_ANTIPHONAL = "choir_antiphonal";
	public static final String CHOIR_WAVE = "choir_wave";
	public static final String JINGLE_WAVE = "jingle_wave";
	public static final String FESTIVE_GROOVE = "festive_groove";
	public static final String PAIR_SWAP = "pair_swap";
	public static final String STAR_BOUNCE = "star_bounce";

	private static final Map<String, DanceStyle> BY_ID = Map.ofEntries(
			Map.entry(CAMPFIRE_RING, new CampfireRingStyle(1)),
			Map.entry(CAMPFIRE_RING_CCW, new CampfireRingStyle(-1)),
			Map.entry(GENTLE_SWAY, new GentleSwayStyle()),
			Map.entry(LIGHT_BOUNCE, new LightBounceStyle()),
			Map.entry(FAREWELL_RING, new FarewellRingStyle(1)),
			Map.entry(FAREWELL_RING_CCW, new FarewellRingStyle(-1)),
			Map.entry(GOSPEL_HYMN, new GospelHymnStyle()),
			Map.entry(RADIAL_BREATHE, new RadialBreatheStyle()),
			Map.entry(CHOIR_ANTIPHONAL, new ChoirAntiphonalStyle()),
			Map.entry(CHOIR_WAVE, new ChoirWaveStyle()),
			Map.entry(JINGLE_WAVE, new JingleWaveStyle()),
			Map.entry(FESTIVE_GROOVE, new FestiveGrooveStyle()),
			Map.entry(PAIR_SWAP, new PairSwapStyle()),
			Map.entry(STAR_BOUNCE, new StarBounceStyle())
	);
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();
	private static volatile boolean bootstrapped;

	private DanceStyles() {
	}

	public static void bootstrap() {
		bootstrapped = true;
	}

	public static DanceStyle get(String id) {
		if (!bootstrapped) {
			bootstrap();
		}
		if (id != null) {
			DanceStyle style = BY_ID.get(id);
			if (style != null) {
				return style;
			}
			if (WARNED.add(id)) {
				BcsFurnishings.LOGGER.warn("Unknown dance style '{}', falling back to {}", id, CAMPFIRE_RING);
			}
		}
		return BY_ID.get(CAMPFIRE_RING);
	}
}
