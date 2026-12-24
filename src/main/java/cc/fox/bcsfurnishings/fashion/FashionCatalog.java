package cc.fox.bcsfurnishings.fashion;

import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class FashionCatalog {
	public static final List<FashionEntry> ENTRIES = List.of(
			modelHead("christmas_hat_head", "model/christmas_hat_head"),
			head("pinecone_head", "head/pinecone"),
			head("red_berry_head", "head/red_berry"),
			head("bell_head", "head/bell"),
			head("snowflake_head", "head/snowflake"),
			head("antlers_head", "head/antlers"),
			top("dress_1_top", "wide/dress_1", "slim/dress_1", 6),
			bottom("dress_1_bottom", "wide/dress_1", "slim/dress_1", 6),
			shoes("dress_1_shoes", "wide/dress_1", "slim/dress_1", 6),
			longTop("dress_2_top", "wide/dress_2", "slim/dress_2", 7),
			shoes("dress_2_shoes", "wide/dress_2", "slim/dress_2", 7),
			top("dress_3_top", "wide/dress_3", "slim/dress_3", 4),
			bottom("dress_3_bottom", "wide/dress_3", "slim/dress_3", 4),
			shoes("dress_3_shoes", "wide/dress_3", "slim/dress_3", 4),
			top("pants_1_top", "wide/pants_1", "slim/pants_1", 6),
			bottom("pants_1_bottom", "wide/pants_1", "slim/pants_1", 6),
			shoes("pants_1_shoes", "wide/pants_1", "slim/pants_1", 6),
			top("pants_2_top", "wide/pants_2", "slim/pants_2", 6),
			bottom("pants_2_bottom", "wide/pants_2", "slim/pants_2", 6),
			shoes("pants_2_shoes", "wide/pants_2", "slim/pants_2", 6),
			top("pants_3_top", "wide/pants_3", "slim/pants_3", 3),
			bottom("pants_3_bottom", "wide/pants_3", "slim/pants_3", 3),
			shoes("pants_3_shoes", "wide/pants_3", "slim/pants_3", 3)
	);

	private FashionCatalog() {
	}

	public static @Nullable FashionEntry of(ItemStack stack) {
		if (stack.getItem() instanceof FashionItem item) {
			return item.entry();
		}
		return null;
	}

	public static boolean isFullSet(ItemStack stack) {
		FashionEntry entry = of(stack);
		return entry != null && entry.fullSet();
	}

	public static FashionEntry texture(
			String id,
			EquipmentSlot slot,
			boolean fullSet,
			String wideTexture,
			@Nullable String slimTexture,
			FashionRegion region,
			int bootRows
	) {
		return new FashionEntry(id, FashionKind.TEXTURE, slot, fullSet, wideTexture, slimTexture, region, bootRows);
	}

	public static FashionEntry texture(
			String id,
			EquipmentSlot slot,
			boolean fullSet,
			String wideTexture,
			FashionRegion region,
			int bootRows
	) {
		return texture(id, slot, fullSet, wideTexture, null, region, bootRows);
	}

	private static FashionEntry modelHead(String id, String texture) {
		return new FashionEntry(
				id,
				FashionKind.MODEL,
				EquipmentSlot.HEAD,
				false,
				texture,
				null,
				FashionRegion.HEAD,
				FashionRegion.DEFAULT_BOOT_ROWS
		);
	}

	private static FashionEntry head(String id, String texture) {
		return texture(id, EquipmentSlot.HEAD, false, texture, null, FashionRegion.HEAD, FashionRegion.DEFAULT_BOOT_ROWS);
	}

	private static FashionEntry top(String id, String wide, String slim, int bootRows) {
		return texture(id, EquipmentSlot.CHEST, false, wide, slim, FashionRegion.CHEST, bootRows);
	}

	private static FashionEntry longTop(String id, String wide, String slim, int bootRows) {
		return texture(id, EquipmentSlot.CHEST, false, wide, slim, FashionRegion.LONG_TOP, bootRows);
	}

	private static FashionEntry bottom(String id, String wide, String slim, int bootRows) {
		return texture(id, EquipmentSlot.LEGS, false, wide, slim, FashionRegion.LEGS, bootRows);
	}

	private static FashionEntry shoes(String id, String wide, String slim, int bootRows) {
		return texture(id, EquipmentSlot.FEET, false, wide, slim, FashionRegion.FEET, bootRows);
	}
}
