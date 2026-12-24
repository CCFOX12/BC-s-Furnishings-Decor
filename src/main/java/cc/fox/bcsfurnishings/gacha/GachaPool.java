package cc.fox.bcsfurnishings.gacha;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Function;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Immutable weighted or uniform gacha table. Built once at registry time, then only read.
 */
public final class GachaPool {
	public record Tier(String name, int weight, Function<RandomSource, ItemStack> roller, List<Item> displayItems) {
		public Tier {
			displayItems = displayItems == null ? List.of() : List.copyOf(displayItems);
		}
	}

	private static final Function<RandomSource, ItemStack> EMPTY_ROLLER = random -> ItemStack.EMPTY;

	private final List<Item> uniformItems;
	private final List<Tier> tiers;
	private final int totalWeight;

	private GachaPool(List<Item> uniformItems, List<Tier> tiers, int totalWeight) {
		this.uniformItems = uniformItems;
		this.tiers = tiers;
		this.totalWeight = totalWeight;
	}

	public static GachaPool uniform(List<? extends Item> items) {
		List<Item> cleaned = sanitize(items);
		return new GachaPool(cleaned, List.of(), cleaned.size());
	}

	public static GachaPool tiered(List<Tier> tiers) {
		List<Tier> kept = new ArrayList<>();
		int total = 0;
		if (tiers != null) {
			for (Tier tier : tiers) {
				if (tier == null || tier.weight() <= 0 || tier.roller() == null || tier.roller() == EMPTY_ROLLER) {
					continue;
				}
				kept.add(tier);
				total += tier.weight();
			}
		}
		return new GachaPool(List.of(), List.copyOf(kept), total);
	}

	public static Tier flatTier(String name, int weight, List<? extends Item> items) {
		List<Item> cleaned = sanitize(items);
		return new Tier(name, weight, flatRoller(cleaned), cleaned);
	}

	public static Tier groupedTier(String name, int weight, Collection<? extends List<? extends Item>> groups) {
		List<Item> display = new ArrayList<>();
		if (groups != null) {
			for (List<? extends Item> group : groups) {
				display.addAll(sanitize(group));
			}
		}
		return new Tier(name, weight, groupedRoller(groups), List.copyOf(display));
	}

	public static Function<RandomSource, ItemStack> flatRoller(List<? extends Item> items) {
		List<Item> cleaned = sanitize(items);
		if (cleaned.isEmpty()) {
			return EMPTY_ROLLER;
		}
		return random -> new ItemStack(cleaned.get(random.nextInt(cleaned.size())));
	}

	public static Function<RandomSource, ItemStack> groupedRoller(Collection<? extends List<? extends Item>> groups) {
		List<List<Item>> cleanedGroups = new ArrayList<>();
		if (groups != null) {
			for (List<? extends Item> group : groups) {
				List<Item> cleaned = sanitize(group);
				if (!cleaned.isEmpty()) {
					cleanedGroups.add(cleaned);
				}
			}
		}
		if (cleanedGroups.isEmpty()) {
			return EMPTY_ROLLER;
		}
		List<List<Item>> frozen = List.copyOf(cleanedGroups);
		return random -> {
			List<Item> group = frozen.get(random.nextInt(frozen.size()));
			return new ItemStack(group.get(random.nextInt(group.size())));
		};
	}

	public ItemStack roll(RandomSource random) {
		if (!this.uniformItems.isEmpty()) {
			return new ItemStack(this.uniformItems.get(random.nextInt(this.uniformItems.size())));
		}
		if (this.totalWeight <= 0 || this.tiers.isEmpty()) {
			return ItemStack.EMPTY;
		}
		int pick = random.nextInt(this.totalWeight);
		for (Tier tier : this.tiers) {
			pick -= tier.weight();
			if (pick < 0) {
				ItemStack stack = tier.roller().apply(random);
				return stack == null ? ItemStack.EMPTY : stack;
			}
		}
		return ItemStack.EMPTY;
	}

	public List<Tier> tiers() {
		return this.tiers;
	}

	public List<Item> uniformItems() {
		return this.uniformItems;
	}

	public int totalWeight() {
		return this.totalWeight;
	}

	public boolean isUniform() {
		return !this.uniformItems.isEmpty();
	}

	private static List<Item> sanitize(List<? extends Item> items) {
		if (items == null || items.isEmpty()) {
			return List.of();
		}
		LinkedHashSet<Item> unique = new LinkedHashSet<>();
		for (Item item : items) {
			if (item != null && item != Items.AIR) {
				unique.add(item);
			}
		}
		return List.copyOf(unique);
	}
}
