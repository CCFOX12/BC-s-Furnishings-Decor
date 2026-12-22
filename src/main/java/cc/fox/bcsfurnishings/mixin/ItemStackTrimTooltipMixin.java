package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.trim.StackedTrims;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.TooltipProvider;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * 0/1 trim layers keep vanilla tooltip text. 2–3 layers collapse into one
 * numbered block so the top layer is obvious before smithing again.
 */
@Mixin(ItemStack.class)
public class ItemStackTrimTooltipMixin {
	@WrapOperation(
			method = "addDetailsToTooltip",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/item/ItemStack;addToTooltip(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V"
			),
			slice = @Slice(
					from = @At(
							value = "FIELD",
							target = "Lnet/minecraft/core/component/DataComponents;TRIM:Lnet/minecraft/core/component/DataComponentType;"
					),
					to = @At(
							value = "FIELD",
							target = "Lnet/minecraft/core/component/DataComponents;STORED_ENCHANTMENTS:Lnet/minecraft/core/component/DataComponentType;"
					)
			)
	)
	private <T extends TooltipProvider> void bcsfurnishings$layeredTrimTooltip(
			ItemStack instance,
			DataComponentType<T> componentType,
			Item.TooltipContext context,
			TooltipDisplay display,
			Consumer<Component> consumer,
			TooltipFlag flag,
			Operation<Void> original
	) {
		ItemStack self = (ItemStack) (Object) this;
		List<ArmorTrim> extra = self.get(StackedTrims.EXTRA_TRIMS);
		if (extra == null || extra.isEmpty()) {
			original.call(instance, componentType, context, display, consumer, flag);
			if (display.shows(DataComponents.TRIM) && StackedTrims.isTopGlowing(self)) {
				consumer.accept(CommonComponents.space().append(
						Component.translatable("tooltip.bcs_furnishings.stacked_trims.glowing")
								.withStyle(ChatFormatting.AQUA)));
			}
			return;
		}
		if (!display.shows(DataComponents.TRIM)) {
			return;
		}
		List<ArmorTrim> layers = StackedTrims.allLayers(self);
		if (layers.isEmpty()) {
			return;
		}
		if (layers.size() == 1) {
			original.call(instance, componentType, context, display, consumer, flag);
			return;
		}
		consumer.accept(Component.translatable(
				"tooltip.bcs_furnishings.stacked_trims.header",
				layers.size(),
				StackedTrims.MAX_LAYERS
		).withStyle(ChatFormatting.GRAY));
		for (int i = 0; i < layers.size(); i++) {
			ArmorTrim trim = layers.get(i);
			Component patternText = trim.pattern().value().copyWithStyle(trim.material());
			Component materialText = trim.material().value().description();
			boolean isTop = i == layers.size() - 1;
			String key = isTop
					? "tooltip.bcs_furnishings.stacked_trims.top_entry"
					: "tooltip.bcs_furnishings.stacked_trims.entry";
			MutableComponent line = Component.translatable(key, i + 1, patternText, materialText)
					.withStyle(ChatFormatting.GRAY);
			if (StackedTrims.isLayerGlowing(self, i)) {
				line.append(CommonComponents.space()).append(
						Component.translatable("tooltip.bcs_furnishings.stacked_trims.glow_badge")
								.withStyle(ChatFormatting.AQUA));
			}
			consumer.accept(line);
		}
	}
}
