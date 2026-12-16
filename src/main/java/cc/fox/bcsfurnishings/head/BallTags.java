package cc.fox.bcsfurnishings.head;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class BallTags {
	public static final TagKey<Item> ITEMS = TagKey.create(Registries.ITEM, BcsFurnishings.id("ball_heads"));
	public static final TagKey<Block> BLOCKS = TagKey.create(Registries.BLOCK, BcsFurnishings.id("ball_heads"));

	private BallTags() {
	}
}
