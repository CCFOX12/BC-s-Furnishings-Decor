package cc.fox.bcsfurnishings.doll;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Ball-series decorative heads from {@code 模型工程文件/模型资产}. Folder is PROFILE name for statues only. */
public final class BallDollCatalog {
	public static final List<DollEntry> ENTRIES = List.of(
		entry("AaBo_duck", "AaBo_duck_ball"),
		entry("ADL_Huoni_Queen", "ADL_Huoni_Queen_ball"),
		entry("ALittle_bird", "ALittle_bird_ball"),
		entry("banana23333", "banana23333_ball"),
		entry("BCS23", "BCS23_ball"),
		entry("Bit_Rush_7", "Bit_Rush_7_ball"),
		entry("CaffNic", "CaffNic_ball"),
		entry("Chelsie_seven7", "Chelsie_seven7_ball"),
		entry("CHENLIN06", "CHENLIN06_ball"),
		entry("CHENLIN06", "CHENLIN06_stayball"),
		entry("chenmoamoa", "chenmoamoa_ball"),
		entry("chohiv", "chohiv_ball"),
		entry("chongqin2108", "chongqin2108_ball"),
		entry("Elevenyears11", "Elevenyears11_ball"),
		entry("Grace060824", "Grace060824_ball"),
		entry("Grace060824", "Grace060824_stayball"),
		entry("Haohanlinbin", "Haohanlinbin_ball"),
		entry("Hvayie", "Hvayie_ball"),
		entry("JIANGDI014", "JIANGDI014_ball"),
		entry("jing_lan10086", "jing_lan10086_ball"),
		entry("jingzhubamjiu", "jingzhubamjiu_ball"),
		entry("Kuluservski", "Kuluservski_ball"),
		entry("Mewlamb", "Mewlamb_ball"),
		entry("MUMUXI123", "MUMUXI123_ball"),
		entry("Mur_MuMu", "Mur_MuMu_ball"),
		entry("Mur_MuMu", "Mur_MuMu_stayball"),
		entry("PPP", "PPP_ball"),
		entry("sjs15612075998", "sjs15612075998_ball"),
		entry("Sleeping_Cloud_1", "Sleeping_Cloud_1_ball"),
		entry("Tianhongshu", "Tianhongshu_ball"),
		entry("TopiseaNotFound", "TopiseaNotFound_ball"),
		entry("wSogee_M", "wSogee_M_ball"),
		entry("XLT__Coin", "XLT__Coin_ball"),
		entry("XLT__Coin", "XLT__Coin_stayball"),
		entry("YouHane23", "YouHane23_ball"),
		entry("Youoii_yu", "Youoii_yu_ball")
	);

	private BallDollCatalog() {
	}

	public static Set<String> ids() {
		return ENTRIES.stream().map(DollEntry::id).collect(Collectors.toUnmodifiableSet());
	}

	private static DollEntry entry(String folder, String stem) {
		return new DollEntry(folder, stem, stem.toLowerCase());
	}
}
