package cc.fox.bcsfurnishings.client.jei;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

public record OoCoinLootRecipe(Identifier id, List<Item> inputs, Component chance) {
}
