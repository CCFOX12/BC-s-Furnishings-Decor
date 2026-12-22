package cc.fox.bcsfurnishings.client.mixin;

import cc.fox.bcsfurnishings.client.fashion.FashionClientHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Creative inventory hide-armor button on the inventory page, below the offhand slot.
 * Fashion pages / gacha stay hidden; {@code FashionShipping.VISIBLE} is unused here.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeInventoryFashionMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
	@Shadow
	public abstract boolean isInventoryOpen();

	@Unique
	private Button bcsfurnishings$hideArmor;

	protected CreativeInventoryFashionMixin(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Inject(method = "init()V", at = @At("TAIL"))
	private void bcsfurnishings$addHideArmorButton(CallbackInfo ci) {
		this.bcsfurnishings$hideArmor = FashionClientHooks.createHideArmorButton(this.menu, this.leftPos, this.topPos);
		if (this.bcsfurnishings$hideArmor != null) {
			this.bcsfurnishings$hideArmor.visible = isInventoryOpen();
			this.addRenderableWidget(this.bcsfurnishings$hideArmor);
		}
		this.bcsfurnishings$syncTrinketLastSlots();
	}

	@Inject(method = "containerTick()V", at = @At("TAIL"))
	private void bcsfurnishings$repositionHideArmorButton(CallbackInfo ci) {
		if (this.bcsfurnishings$hideArmor != null) {
			this.bcsfurnishings$hideArmor.visible = isInventoryOpen();
			if (this.bcsfurnishings$hideArmor.visible) {
				FashionClientHooks.recaptureHideArmorButton(this.bcsfurnishings$hideArmor, this.menu, this.leftPos, this.topPos);
			}
		}
		this.bcsfurnishings$syncTrinketLastSlots();
	}

	@Unique
	private void bcsfurnishings$syncTrinketLastSlots() {
		Player player = Minecraft.getInstance().player;
		if (player != null) {
			FashionClientHooks.syncTrinketLastSlots(player.inventoryMenu);
		}
	}
}
