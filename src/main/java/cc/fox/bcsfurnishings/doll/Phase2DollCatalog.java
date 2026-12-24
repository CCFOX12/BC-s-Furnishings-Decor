package cc.fox.bcsfurnishings.doll;

import java.util.List;
import java.util.Map;

/** Phase-2 dolls and placeable items. Creative tab 玩偶二期. Not in phase-1 gacha. */
public final class Phase2DollCatalog {
	public static final int JADE_TITLE_MAX = 22;
	public static final int JADE_DETAIL_MAX = 36;

	public static final List<DollEntry> ENTRIES = List.of(
		entry("Bit_Rush_7", "Bit_Rush_7_xd"),
		entry("CHENLIN06", "CHENLIN06_xd"),
		entry("chenmoamoa", "chenmoamoa_xd"),
		entry("chohiv", "chohiv_sit"),
		entry("chongqin2108", "chongqin2108_sit"),
		entry("Hvayie", "Hvayie_sit"),
		entry("jing_lan10086", "jing_lan10086_xd"),
		entry("MUMUXI123", "MUMUXI123_sit"),
		entry("Sleeping_Cloud_1", "Sleeping_Cloud_1_xd"),
		entry("Tianhongshu", "Tianhongshu_sit"),
		entry("Bit_Rush_7_Grace060824_banana23333_chenmoamoa_Elevenyears11", "Bit_Rush_7_Grace060824_banana23333_chenmoamoa_Elevenyears11_xd"),
		entry("Kuluservski_Youoii_yu_Mur_MuMu_Grace060824", "Kuluservski_Youoii_yu_Mur_MuMu_Grace060824_xd"),
		entry("TopiseaNotFound_AaBo_duck_wSogee_M_Mewlamb", "TopiseaNotFound_AaBo_duck_wSogee_M_Mewlamb_xd"),
		entry("XLT__Coin_MUMUXI123", "XLT__Coin_MUMUXI123_xd"),
		entry("XLT__Coin_MUMUXI123", "XLT__Coin_MUMUXI123_xd_2"),
		entry("二期物品", "christmas_hat"),
		entry("二期物品", "odd_crown"),
		entry("二期物品", "hidden_goddess"),
		entry("二期扩池", "pool_book"),
		entry("二期扩池", "pool_wither"),
		entry("二期扩池", "pool_turtle"),
		entry("二期扩池", "pool_rabbit"),
		entry("二期扩池", "pool_tadpole"),
		entry("二期扩池", "pool_polar_bear"),
		entry("二期扩池", "pool_panda"),
		entry("二期扩池", "pool_piglin"),
		entry("二期扩池", "pool_zombified_piglin"),
		entry("二期扩池", "pool_nautilus"),
		entry("二期扩池", "pool_sniffer"),
		entry("二期扩池", "pool_dolphin"),
		entry("二期扩池", "pool_hoglin"),
		entry("二期扩池", "pool_armadillo"),
		entry("二期扩池", "pool_glow_squid"),
		entry("二期扩池", "pool_fox"),
		entry("二期扩池", "pool_strider"),
		entry("二期扩池", "pool_zombie_villager"),
		entry("二期扩池", "pool_squid"),
		entry("二期扩池", "pool_goat")
	);

	private static final Map<String, List<String>> GROUP_PLAYERS = Map.ofEntries(
		Map.entry("bit_rush_7_grace060824_banana23333_chenmoamoa_elevenyears11_xd", List.of("Bit_Rush_7", "Grace060824", "banana23333", "chenmoamoa", "Elevenyears11")),
		Map.entry("kuluservski_youoii_yu_mur_mumu_grace060824_xd", List.of("Kuluservski", "Youoii_yu", "Mur_MuMu", "Grace060824")),
		Map.entry("topiseanotfound_aabo_duck_wsogee_m_mewlamb_xd", List.of("TopiseaNotFound", "AaBo_duck", "wSogee_M", "Mewlamb")),
		Map.entry("xlt__coin_mumuxi123_xd", List.of("XLT__Coin", "MUMUXI123")),
		Map.entry("xlt__coin_mumuxi123_xd_2", List.of("XLT__Coin", "MUMUXI123"))
	);

	private Phase2DollCatalog() {
	}

	public static List<String> groupPlayers(String id) {
		List<String> names = GROUP_PLAYERS.get(id);
		return names == null ? List.of() : names;
	}

	public static String ellipsize(String text, int maxChars) {
		if (text == null || text.isEmpty()) {
			return "";
		}
		if (text.length() <= maxChars) {
			return text;
		}
		if (maxChars <= 1) {
			return "…";
		}
		return text.substring(0, maxChars - 1) + "…";
	}

	private static DollEntry entry(String folder, String stem) {
		return new DollEntry(folder, stem, stem.toLowerCase());
	}
}
