package cc.fox.bcsfurnishings.fashion;

import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class FashionCatalog {
	public static final List<FashionEntry> ENTRIES = List.of(
			entry("sweater_red_top", FashionKind.TEXTURE, EquipmentSlot.CHEST, false),
			entry("clown_costume_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("halloween_costume_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("skull_costume_1_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("qianhui_shuishou_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("yanmai_zhenzhi_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("suse_qipao_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("xueyu_zangpao_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("rishi_wunv_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("danzi_xiaoyuan_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("feise_wanghou_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("tangzhi_hanfu_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("didiao_heixizhuang_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("fense_maid_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("moyu_wujing_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("moyu_zhen_maoxian_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("moyu_zhen_yihu_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("moyu_zhen_yuanyi_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("moyu_zhen_gongcheng_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("moyu_zhen_xiaofang_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("moyu_zhen_shenfu_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("moyu_zhen_xingzheng_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("moyu_zhen_jingwei_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("moyu_zhen_zhongqiu_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("banana_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("dream_zhushen_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("notch_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("buxiu_bianfu_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("juzhe_tou_steve_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("qiguai_yinghua_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("nailong_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("yaoyan_taiyang_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("jirou_kucha_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("creeper_niang_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("undertale_sans_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("hades_zagreus_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("stardew_abigail_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("slay_the_spire_ironclad_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("disco_elysium_harry_du_bois_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("dead_cells_white_king_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("terraria_empress_of_light_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("hollow_knight_the_knight_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("sultans_game_sultans_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true),
			entry("dont_starve_wilson_set", FashionKind.TEXTURE, EquipmentSlot.CHEST, true)
	);

	private FashionCatalog() {
	}

	public static FashionEntry of(ItemStack stack) {
		if (stack.getItem() instanceof FashionItem item) {
			return item.entry();
		}
		return null;
	}

	public static boolean isFullSet(ItemStack stack) {
		FashionEntry entry = of(stack);
		return entry != null && entry.fullSet();
	}

	private static FashionEntry entry(String id, FashionKind kind, EquipmentSlot slot, boolean fullSet) {
		return new FashionEntry(id, kind, slot, fullSet);
	}
}
