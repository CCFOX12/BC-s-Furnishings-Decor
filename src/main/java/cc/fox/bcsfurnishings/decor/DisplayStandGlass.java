package cc.fox.bcsfurnishings.decor;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

public final class DisplayStandGlass {
	private static final List<Block> ALL = List.of(
			Blocks.GLASS,
			Blocks.TINTED_GLASS,
			Blocks.WHITE_STAINED_GLASS,
			Blocks.ORANGE_STAINED_GLASS,
			Blocks.MAGENTA_STAINED_GLASS,
			Blocks.LIGHT_BLUE_STAINED_GLASS,
			Blocks.YELLOW_STAINED_GLASS,
			Blocks.LIME_STAINED_GLASS,
			Blocks.PINK_STAINED_GLASS,
			Blocks.GRAY_STAINED_GLASS,
			Blocks.LIGHT_GRAY_STAINED_GLASS,
			Blocks.CYAN_STAINED_GLASS,
			Blocks.PURPLE_STAINED_GLASS,
			Blocks.BLUE_STAINED_GLASS,
			Blocks.BROWN_STAINED_GLASS,
			Blocks.GREEN_STAINED_GLASS,
			Blocks.RED_STAINED_GLASS,
			Blocks.BLACK_STAINED_GLASS
	);
	private static final Set<Block> LOOKUP = Set.copyOf(ALL);

	private DisplayStandGlass() {
	}

	public static boolean isValidGlass(ItemStack stack) {
		return blockOf(stack) != null;
	}

	public static @Nullable Block blockOf(ItemStack stack) {
		if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
			return null;
		}
		Block block = blockItem.getBlock();
		return LOOKUP.contains(block) ? block : null;
	}

	public static Collection<Block> allGlassBlocks() {
		return ALL;
	}
}
