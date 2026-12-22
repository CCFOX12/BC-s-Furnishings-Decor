package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.fashion.FashionClientHooks;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Survival inventory hide-armor button, parked on the player preview's top-right.
 * Fashion pages / gacha stay hidden; {@code FashionShipping.VISIBLE} is unused here.
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenFashionMixin extends AbstractContainerScreen<InventoryMenu> {
	@Unique
	private Button bcsfurnishings$hideArmor;

	protected InventoryScreenFashionMixin(InventoryMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Inject(method = "init()V", at = @At("TAIL"))
	private void bcsfurnishings$addHideArmorButton(CallbackInfo ci) {
		this.bcsfurnishings$hideArmor = FashionClientHooks.createHideArmorButton(this.menu, this.leftPos, this.topPos);
		if (this.bcsfurnishings$hideArmor != null) {
			this.addRenderableWidget(this.bcsfurnishings$hideArmor);
		}
	}

	@Inject(method = "containerTick()V", at = @At("TAIL"))
	private void bcsfurnishings$repositionHideArmorButton(CallbackInfo ci) {
		FashionClientHooks.recaptureHideArmorButton(this.bcsfurnishings$hideArmor, this.menu, this.leftPos, this.topPos);
	}
}
