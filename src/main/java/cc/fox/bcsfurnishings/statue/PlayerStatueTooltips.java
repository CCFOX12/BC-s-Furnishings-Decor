package cc.fox.bcsfurnishings.statue;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;

public final class PlayerStatueTooltips {
	private PlayerStatueTooltips() {
	}

	public static String playerName(ResolvableProfile profile) {
		if (profile == null) {
			return "Steve";
		}
		return profile.name().orElse("Steve");
	}

	public static Component nameLine(ResolvableProfile profile) {
		return Component.literal(playerName(profile)).withStyle(ChatFormatting.GRAY);
	}

	public static Component armsLine(boolean slim) {
		return Component.translatable(slim
						? "tooltip.bcs_furnishings.player_statue.slim_arms"
						: "tooltip.bcs_furnishings.player_statue.wide_arms")
				.withStyle(ChatFormatting.GRAY);
	}

	public static Component dyeLine(StatueDyes dyes) {
		return Component.translatable(dyes.dyeLineKey()).withStyle(ChatFormatting.GRAY);
	}

	public static Component experimentalLine() {
		return Component.translatable("tooltip.bcs_furnishings.player_statue.experimental").withStyle(ChatFormatting.GRAY);
	}

	public static void appendItem(ItemStack stack, Consumer<Component> tooltip) {
		ResolvableProfile profile = stack.get(DataComponents.PROFILE);
		if (profile != null) {
			tooltip.accept(nameLine(profile));
			tooltip.accept(armsLine(stack.getItem() instanceof PlayerStatueBlockItem item && item.isSlim()));
		}
		tooltip.accept(dyeLine(stack.getOrDefault(PlayerStatueComponents.DYES, StatueDyes.NONE)));
		tooltip.accept(experimentalLine());
	}

	public static void appendJade(ResolvableProfile profile, StatueDyes dyes, boolean slim, Consumer<Component> tooltip) {
		if (profile != null) {
			tooltip.accept(nameLine(profile));
			tooltip.accept(armsLine(slim));
		}
		tooltip.accept(dyeLine(dyes));
	}
}
