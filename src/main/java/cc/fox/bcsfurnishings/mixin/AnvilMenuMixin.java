package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.craft.CraftEnchantments;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Carpenter/mason books: keep axe/pickaxe support even in creative, never
 * show Too Expensive for a single tool, always cost 1 level. The third
 * literal 40 in {@code createResult} is the survival wipe; the first 40 is
 * vanilla's "left stack count &gt; 1" guard and must stay.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
	@Shadow
	@Final
	private DataSlot cost;

	@WrapOperation(
			method = "createResult",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/entity/player/Player;hasInfiniteMaterials()Z",
					ordinal = 0
			)
	)
	private boolean bcsfurnishings$keepSupportedItems(
			Player player,
			Operation<Boolean> original,
			@Local(ordinal = 0) ItemStack left,
			@Local Enchantment enchantment
	) {
		if (!left.is(Items.ENCHANTED_BOOK) && CraftEnchantments.isOurs(enchantment, player.registryAccess())) {
			return false;
		}
		return original.call(player);
	}

	@ModifyConstant(method = "createResult", constant = @Constant(intValue = 40, ordinal = 2))
	private int bcsfurnishings$craftBooksIgnoreTooExpensive(int original) {
		if (!CraftEnchantments.onlyOurs(this.bcsfurnishings$right())) {
			return original;
		}
		if (this.bcsfurnishings$self().getSlot(AnvilMenu.INPUT_SLOT).getItem().getCount() > 1) {
			return original;
		}
		return Integer.MAX_VALUE;
	}

	@Inject(method = "createResult", at = @At("TAIL"))
	private void bcsfurnishings$craftBooksCostOne(CallbackInfo ci) {
		if (!CraftEnchantments.onlyOurs(this.bcsfurnishings$right())) {
			return;
		}
		ItemStack result = this.bcsfurnishings$self().getSlot(AnvilMenu.RESULT_SLOT).getItem();
		if (result.isEmpty() || result.getCount() > 1) {
			return;
		}
		this.cost.set(1);
	}

	private ItemStack bcsfurnishings$right() {
		return this.bcsfurnishings$self().getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem();
	}

	private AnvilMenu bcsfurnishings$self() {
		return (AnvilMenu) (Object) this;
	}
}
