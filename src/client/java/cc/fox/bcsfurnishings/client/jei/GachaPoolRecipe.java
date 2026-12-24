package cc.fox.bcsfurnishings.client.jei;

import cc.fox.bcsfurnishings.BcsFurnishings;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

public record GachaPoolRecipe(Identifier id, List<Item> inputs, List<Item> outputs, Component description) {
	static final int PAGE_SIZE = 36;

	public static List<GachaPoolRecipe> pages(String path, List<Item> inputs, List<Item> outputs, Component title) {
		if (outputs == null || outputs.isEmpty()) {
			return List.of();
		}
		int totalPages = (outputs.size() + PAGE_SIZE - 1) / PAGE_SIZE;
		List<GachaPoolRecipe> pages = new ArrayList<>(totalPages);
		for (int page = 0; page < totalPages; page++) {
			int from = page * PAGE_SIZE;
			int to = Math.min(from + PAGE_SIZE, outputs.size());
			Identifier id = totalPages == 1
					? BcsFurnishings.id(path)
					: BcsFurnishings.id(path + "/" + (page + 1));
			Component description = totalPages == 1
					? title
					: Component.translatable("jei.bcs_furnishings.gacha_pool.paged", title, page + 1, totalPages);
			pages.add(new GachaPoolRecipe(id, List.copyOf(inputs), List.copyOf(outputs.subList(from, to)), description));
		}
		return pages;
	}
}
