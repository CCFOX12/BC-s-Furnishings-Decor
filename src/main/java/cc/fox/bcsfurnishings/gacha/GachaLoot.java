package cc.fox.bcsfurnishings.gacha;

import cc.fox.bcsfurnishings.doll.DollBlocks;
import cc.fox.bcsfurnishings.fashion.FashionItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class GachaLoot {
	private static final int WEIGHT_LIMITED = 5;
	private static final int WEIGHT_SPECIAL = 10;
	private static final int WEIGHT_OTHER = 30;
	private static final int WEIGHT_FASHION = 20;
	private static final int WEIGHT_JUNK = 35;
	private static final int WEIGHT_TOTAL =
			WEIGHT_LIMITED + WEIGHT_SPECIAL + WEIGHT_OTHER + WEIGHT_FASHION + WEIGHT_JUNK;

	private static final List<Item> LIMITED = new ArrayList<>();
	private static final List<Item> SPECIAL = new ArrayList<>();
	private static final List<Item> OTHER = new ArrayList<>();
	private static final List<Item> FASHION = new ArrayList<>();
	private static final List<Item> JUNK = List.of(
			Items.STICK,
			Items.CHARCOAL,
			Items.COOKED_CHICKEN,
			Items.BREAD,
			Items.IRON_NUGGET,
			Items.REDSTONE,
			Items.BONE,
			Items.PAPER,
			Items.SNOWBALL,
			Items.ROTTEN_FLESH,
			Items.STRING,
			Items.FLINT
	);

	private GachaLoot() {
	}

	static void buildPools() {
		LIMITED.clear();
		SPECIAL.clear();
		OTHER.clear();
		FASHION.clear();
		for (Item item : DollBlocks.items()) {
			String id = BuiltInRegistries.ITEM.getKey(item).getPath();
			if (id.endsWith("_xd")) {
				LIMITED.add(item);
			} else if (id.endsWith("_sp")) {
				SPECIAL.add(item);
			} else {
				OTHER.add(item);
			}
		}
		FASHION.addAll(FashionItems.items());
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
			return new ItemStack(JUNK.get(random.nextInt(JUNK.size())));
		}
		return new ItemStack(pool.get(random.nextInt(pool.size())));
	}
}
