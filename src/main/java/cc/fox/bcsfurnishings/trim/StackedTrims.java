package cc.fox.bcsfurnishings.trim;

import cc.fox.bcsfurnishings.BcsFurnishings;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;

public final class StackedTrims {
	public static final int MAX_LAYERS = 3;
	public static final int MAX_EXTRA_LAYERS = MAX_LAYERS - 1;
	public static final int FULL_GLOW_MASK = (1 << MAX_LAYERS) - 1;
	public static DataComponentType<List<ArmorTrim>> EXTRA_TRIMS;
	public static DataComponentType<Integer> TRIM_GLOW_MASK;

	private StackedTrims() {
	}

	public static void register() {
		EXTRA_TRIMS = Registry.register(
				BuiltInRegistries.DATA_COMPONENT_TYPE,
				BcsFurnishings.id("extra_trims"),
				DataComponentType.<List<ArmorTrim>>builder()
						.persistent(ArmorTrim.CODEC.listOf(0, MAX_EXTRA_LAYERS))
						.networkSynchronized(ArmorTrim.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_EXTRA_LAYERS)))
						.cacheEncoding()
						.build()
		);
		TRIM_GLOW_MASK = Registry.register(
				BuiltInRegistries.DATA_COMPONENT_TYPE,
				BcsFurnishings.id("trim_glow_mask"),
				DataComponentType.<Integer>builder()
						.persistent(Codec.intRange(1, FULL_GLOW_MASK))
						.networkSynchronized(ByteBufCodecs.VAR_INT)
						.cacheEncoding()
						.build()
		);
	}

	public static int glowMask(ItemStack stack) {
		Integer value = stack.get(TRIM_GLOW_MASK);
		if (value == null || value <= 0) {
			return 0;
		}
		return value & FULL_GLOW_MASK;
	}

	public static boolean isLayerGlowing(ItemStack stack, int layerIndex) {
		int mask = glowMask(stack);
		return mask != 0 && layerIndex >= 0 && layerIndex < MAX_LAYERS && (mask & (1 << layerIndex)) != 0;
	}

	public static boolean isTopGlowing(ItemStack stack) {
		int mask = glowMask(stack);
		if (mask == 0 || stack.get(DataComponents.TRIM) == null) {
			return false;
		}
		List<ArmorTrim> extras = stack.get(EXTRA_TRIMS);
		int topIndex = 0;
		if (extras != null) {
			for (ArmorTrim extra : extras) {
				if (extra != null && topIndex < MAX_EXTRA_LAYERS) {
					topIndex++;
				}
			}
		}
		return (mask & (1 << topIndex)) != 0;
	}

	public static int glowInkCost(ItemStack base) {
		if (base.isEmpty()) {
			return 0;
		}
		int count = allLayers(base).size();
		if (count == 0) {
			return 0;
		}
		int full = (1 << count) - 1;
		int current = glowMask(base) & full;
		return Integer.bitCount(full & ~current);
	}

	public static boolean canApplyGlow(ItemStack base, ItemStack addition) {
		int cost = glowInkCost(base);
		return cost > 0 && addition.getCount() >= cost;
	}

	public static ItemStack applyGlow(ItemStack base, ItemStack addition) {
		int cost = glowInkCost(base);
		if (cost <= 0 || addition.getCount() < cost) {
			return ItemStack.EMPTY;
		}
		int count = allLayers(base).size();
		ItemStack result = base.copyWithCount(1);
		result.set(TRIM_GLOW_MASK, (1 << count) - 1);
		return result;
	}

	public static List<ArmorTrim> allLayers(ItemStack stack) {
		List<ArmorTrim> layers = new ArrayList<>(MAX_LAYERS);
		List<ArmorTrim> extras = stack.get(EXTRA_TRIMS);
		if (extras != null) {
			for (ArmorTrim extra : extras) {
				if (extra != null) {
					layers.add(extra);
				}
			}
		}
		ArmorTrim top = stack.get(DataComponents.TRIM);
		if (top != null) {
			layers.add(top);
		}
		if (layers.size() > MAX_LAYERS) {
			return List.copyOf(layers.subList(0, MAX_LAYERS));
		}
		return List.copyOf(layers);
	}

	public static boolean hasAnyTrim(ItemStack stack) {
		return !allLayers(stack).isEmpty();
	}

	public static boolean canApply(ItemStack stack, ArmorTrim incoming) {
		List<ArmorTrim> existing = allLayers(stack);
		if (existing.size() >= MAX_LAYERS) {
			return false;
		}
		for (ArmorTrim layer : existing) {
			if (Objects.equals(layer, incoming)) {
				return false;
			}
		}
		return true;
	}

	public static ItemStack apply(ItemStack base, ArmorTrim incoming) {
		if (base.isEmpty() || incoming == null || !canApply(base, incoming)) {
			return ItemStack.EMPTY;
		}
		ItemStack result = base.copyWithCount(1);
		List<ArmorTrim> existing = allLayers(base);
		if (existing.isEmpty()) {
			result.set(DataComponents.TRIM, incoming);
			result.remove(EXTRA_TRIMS);
			result.remove(TRIM_GLOW_MASK);
			return result;
		}
		result.set(EXTRA_TRIMS, List.copyOf(existing));
		result.set(DataComponents.TRIM, incoming);
		int keepMask = glowMask(base) & ((1 << existing.size()) - 1);
		if (keepMask == 0) {
			result.remove(TRIM_GLOW_MASK);
		} else {
			result.set(TRIM_GLOW_MASK, keepMask);
		}
		return result;
	}

	public static ItemStack removeTop(ItemStack base) {
		List<ArmorTrim> existing = allLayers(base);
		if (existing.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack result = base.copyWithCount(1);
		int remaining = existing.size() - 1;
		if (existing.size() == 1) {
			result.remove(EXTRA_TRIMS);
			result.remove(DataComponents.TRIM);
		} else if (existing.size() == 2) {
			result.remove(EXTRA_TRIMS);
			result.set(DataComponents.TRIM, existing.get(0));
		} else {
			result.set(EXTRA_TRIMS, List.of(existing.get(0)));
			result.set(DataComponents.TRIM, existing.get(1));
		}
		int keepMask = remaining <= 0 ? 0 : (glowMask(base) & ((1 << remaining) - 1));
		if (keepMask == 0) {
			result.remove(TRIM_GLOW_MASK);
		} else {
			result.set(TRIM_GLOW_MASK, keepMask);
		}
		return result;
	}
}
