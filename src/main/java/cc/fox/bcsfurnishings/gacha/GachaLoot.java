package cc.fox.bcsfurnishings.gacha;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.dance.JingleBellRockDisc;
import cc.fox.bcsfurnishings.doll.DollBlocks;
import cc.fox.bcsfurnishings.doll.DollEntry;
import cc.fox.bcsfurnishings.doll.ExtractedDollCatalog;
import cc.fox.bcsfurnishings.doll.Phase2DollCatalog;
import cc.fox.bcsfurnishings.fashion.FashionItems;
import cc.fox.bcsfurnishings.head.BallHeads;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class GachaLoot {
	private static final int WEIGHT_LIMITED = 5;
	private static final int WEIGHT_SPECIAL = 10;
	private static final int WEIGHT_REGULAR = 30;
	/** 0 on purpose so PHASE_1 never rolls fashion even after {@code FashionShipping.VISIBLE} is true. */
	private static final int WEIGHT_FASHION = 0;
	private static final int WEIGHT_JUNK = 55;

	private static GachaPool PHASE_1 = GachaPool.uniform(List.of());
	private static GachaPool PHASE_2 = GachaPool.uniform(List.of());

	private GachaLoot() {
	}

	public static void buildPools() {
		List<Item> limited = new ArrayList<>();
		List<Item> special = new ArrayList<>();
		List<Item> regular = new ArrayList<>();
		List<Item> fashion = new ArrayList<>();
		Set<String> extracted = ExtractedDollCatalog.ids();
		Map<String, String> extractedFolder = new LinkedHashMap<>();
		Map<String, List<Item>> junkBySpecies = new LinkedHashMap<>();
		for (DollEntry entry : ExtractedDollCatalog.ENTRIES) {
			extractedFolder.put(entry.id(), entry.folder());
			junkBySpecies.computeIfAbsent(entry.folder(), key -> new ArrayList<>());
		}
		for (Item item : DollBlocks.items()) {
			String id = BuiltInRegistries.ITEM.getKey(item).getPath();
			if (extracted.contains(id)) {
				String folder = extractedFolder.get(id);
				if (folder != null) {
					junkBySpecies.get(folder).add(item);
				}
				continue;
			}
			if (id.endsWith("_xd")) {
				limited.add(item);
			} else if (id.endsWith("_sp")) {
				special.add(item);
			} else {
				regular.add(item);
			}
		}
		PHASE_1 = GachaPool.tiered(List.of(
				GachaPool.flatTier("LIMITED", WEIGHT_LIMITED, limited),
				GachaPool.flatTier("SPECIAL", WEIGHT_SPECIAL, special),
				GachaPool.flatTier("REGULAR", WEIGHT_REGULAR, regular),
				GachaPool.flatTier("FASHION", WEIGHT_FASHION, fashion),
				GachaPool.groupedTier("JUNK", WEIGHT_JUNK, junkBySpecies.values())
		));

		Map<String, String> phase2Folder = new LinkedHashMap<>();
		for (DollEntry entry : Phase2DollCatalog.ENTRIES) {
			phase2Folder.put(entry.id(), entry.folder());
		}

		List<Item> phase2Limited = new ArrayList<>();
		List<Item> phase2Special = new ArrayList<>();
		List<Item> phase2Regular = new ArrayList<>();
		List<Item> phase2Junk = new ArrayList<>();
		Set<Item> seen = new LinkedHashSet<>();

		for (Item item : BallHeads.items()) {
			String id = BuiltInRegistries.ITEM.getKey(item).getPath();
			if (id.endsWith("_stayball")) {
				offer(phase2Special, seen, item);
			} else {
				offer(phase2Regular, seen, item);
			}
		}
		for (Item item : JingleBellRockDisc.items()) {
			offer(phase2Special, seen, item);
		}
		for (Item item : DollBlocks.phase2Items()) {
			String id = BuiltInRegistries.ITEM.getKey(item).getPath();
			String folder = phase2Folder.getOrDefault(id, "");
			if ("二期扩池".equals(folder)) {
				offer(phase2Junk, seen, item);
			} else if ("二期物品".equals(folder)) {
				offer(phase2Special, seen, item);
			} else if (id.endsWith("_xd") || id.contains("_xd_")) {
				offer(phase2Limited, seen, item);
			} else {
				offer(phase2Regular, seen, item);
			}
		}
		phase2Limited.addAll(extraPhase2LimitedItems());
		phase2Special.addAll(extraPhase2SpecialItems());
		phase2Regular.addAll(extraPhase2RegularItems());
		phase2Junk.addAll(extraPhase2JunkItems());
		for (Item item : FashionItems.items()) {
			offer(phase2Special, seen, item);
		}

		PHASE_2 = GachaPool.tiered(List.of(
				GachaPool.flatTier("LIMITED", WEIGHT_LIMITED, phase2Limited),
				GachaPool.flatTier("SPECIAL", WEIGHT_SPECIAL, phase2Special),
				GachaPool.flatTier("REGULAR", WEIGHT_REGULAR, phase2Regular),
				GachaPool.flatTier("JUNK", WEIGHT_JUNK, phase2Junk)
		));

		BcsFurnishings.LOGGER.info(
				"gacha phase2 LIMITED={} SPECIAL={} REGULAR={} JUNK={} unique={}",
				phase2Limited.size(),
				phase2Special.size(),
				phase2Regular.size(),
				phase2Junk.size(),
				seen.size()
		);
	}

	public static ItemStack roll(RandomSource random) {
		return rollPhase1(random);
	}

	public static ItemStack rollPhase1(RandomSource random) {
		return safe(PHASE_1.roll(random));
	}

	public static ItemStack rollPhase2(RandomSource random) {
		return safe(PHASE_2.roll(random));
	}

	public static GachaPool phase1Pool() {
		return PHASE_1;
	}

	public static GachaPool phase2Pool() {
		return PHASE_2;
	}

	/** Extra limited prizes not in BallHeads / Phase2DollCatalog. */
	private static List<Item> extraPhase2LimitedItems() {
		return List.of();
	}

	/** Extra special prizes (stayballs / discs / relics). */
	private static List<Item> extraPhase2SpecialItems() {
		return List.of();
	}

	/** Extra regular prizes (sit / ordinary balls). */
	private static List<Item> extraPhase2RegularItems() {
		return List.of();
	}

	/** Extra junk prizes (phase-2 pool animals). Never ExtractedDollCatalog. */
	private static List<Item> extraPhase2JunkItems() {
		return List.of();
	}

	private static void offer(List<Item> sink, Set<Item> seen, Item item) {
		if (item == null || !seen.add(item)) {
			return;
		}
		sink.add(item);
	}

	private static ItemStack safe(ItemStack stack) {
		return stack == null ? ItemStack.EMPTY : stack;
	}
}
