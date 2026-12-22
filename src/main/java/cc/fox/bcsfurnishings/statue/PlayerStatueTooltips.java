package cc.fox.bcsfurnishings.statue;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.DyeColor;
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
		if (!dyes.any()) {
			return Component.translatable("tooltip.bcs_furnishings.player_statue.unpainted").withStyle(ChatFormatting.GRAY);
		}
		if (dyes.isOriginalRgb()) {
			return Component.translatable("tooltip.bcs_furnishings.player_statue.complete").withStyle(ChatFormatting.GRAY);
		}
		List<DyeColor> layers = dyes.layers();
		MutableComponent colors = Component.empty();
		for (int i = 0; i < layers.size(); i++) {
			if (i > 0) {
				colors.append(Component.literal(", "));
			}
			colors.append(Component.translatable("color.minecraft." + layers.get(i).getName()));
		}
		return Component.translatable("tooltip.bcs_furnishings.player_statue.dyed_layers", layers.size(), colors)
				.withStyle(ChatFormatting.GRAY);
	}

	public static Component glowingLine() {
		return Component.translatable("tooltip.bcs_furnishings.player_statue.glowing").withStyle(ChatFormatting.YELLOW);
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
		if (stack.getOrDefault(PlayerStatueComponents.GLOWING, false)) {
			tooltip.accept(glowingLine());
		}
		tooltip.accept(experimentalLine());
	}

	public static void appendJade(
			ResolvableProfile profile,
			StatueDyes dyes,
			boolean slim,
			boolean glowing,
			Consumer<Component> tooltip
	) {
		if (profile != null) {
			tooltip.accept(nameLine(profile));
			tooltip.accept(armsLine(slim));
		}
		tooltip.accept(dyeLine(dyes));
		if (glowing) {
			tooltip.accept(glowingLine());
		}
	}
}
