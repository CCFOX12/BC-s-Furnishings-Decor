package cc.fox.bcsfurnishings.gacha;

import cc.fox.bcsfurnishings.doll.DollBlocks;
import cc.fox.bcsfurnishings.doll.DollCatalog;
import cc.fox.bcsfurnishings.doll.ExtractedDollCatalog;
import cc.fox.bcsfurnishings.fashion.FashionItems;
import cc.fox.bcsfurnishings.fashion.FashionShipping;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class GachaLoot {
	private static final int WEIGHT_LIMITED = 5;
	private static final int WEIGHT_SPECIAL = 10;
	private static final int WEIGHT_SIT = 20;
	private static final int WEIGHT_OTHER = 10;
	/** 0 on purpose for v1. Flip {@link FashionShipping#VISIBLE} does not roll fashion until this is raised. */
	private static final int WEIGHT_FASHION = 0;
	private static final int WEIGHT_JUNK = 55;
	private static final int WEIGHT_TOTAL =
			WEIGHT_LIMITED + WEIGHT_SPECIAL + WEIGHT_SIT + WEIGHT_OTHER + WEIGHT_FASHION + WEIGHT_JUNK;

	private static final List<Item> LIMITED = new ArrayList<>();
	private static final List<Item> SPECIAL = new ArrayList<>();
	private static final List<Item> SIT = new ArrayList<>();
	private static final List<Item> OTHER = new ArrayList<>();
	private static final List<Item> FASHION = new ArrayList<>();
	private static final List<Item> JUNK = new ArrayList<>();

	private GachaLoot() {
	}

	static void buildPools() {
		LIMITED.clear();
		SPECIAL.clear();
		SIT.clear();
		OTHER.clear();
		FASHION.clear();
		JUNK.clear();
		Set<String> extracted = ExtractedDollCatalog.ids();
		for (Item item : DollBlocks.items()) {
			String id = BuiltInRegistries.ITEM.getKey(item).getPath();
			if (extracted.contains(id)) {
				JUNK.add(item);
			} else if (id.endsWith("_xd")) {
				LIMITED.add(item);
			} else if (id.endsWith("_sp")) {
				SPECIAL.add(item);
			} else if (DollCatalog.isSit(id)) {
				SIT.add(item);
			} else {
				OTHER.add(item);
			}
		}
		if (FashionShipping.VISIBLE) {
			FASHION.addAll(FashionItems.items());
		}
	}

	public static ItemStack roll(RandomSource random) {
		int roll = random.nextInt(WEIGHT_TOTAL);
		if (roll < WEIGHT_LIMITED) {
			return pick(LIMITED, random);
		}
		roll -= WEIGHT_LIMITED;
		if (roll < WEIGHT_SPECIAL) {
			return pick(SPECIAL, random);
		}
		roll -= WEIGHT_SPECIAL;
		if (roll < WEIGHT_SIT) {
			return pick(SIT, random);
		}
		roll -= WEIGHT_SIT;
		if (roll < WEIGHT_OTHER) {
			return pick(OTHER, random);
		}
		roll -= WEIGHT_OTHER;
		if (roll < WEIGHT_FASHION) {
			return pick(FASHION, random);
		}
		return pick(JUNK, random);
	}

	private static ItemStack pick(List<Item> pool, RandomSource random) {
		if (pool.isEmpty()) {
			if (!JUNK.isEmpty()) {
				return new ItemStack(JUNK.get(random.nextInt(JUNK.size())));
			}
			return ItemStack.EMPTY;
		}
		return new ItemStack(pool.get(random.nextInt(pool.size())));
	}
}
