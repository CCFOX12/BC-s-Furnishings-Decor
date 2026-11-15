package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.fashion.FashionAttachments;
import cc.fox.bcsfurnishings.fashion.FashionShipping;
import cc.fox.bcsfurnishings.fashion.HideArmorPayload;
import dev.emi.trinkets.TrinketSlot;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

public final class FashionClientHooks {
	private FashionClientHooks() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> FashionSkinCache.tick());
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloader(
				BcsFurnishings.id("fashion_skins"),
				(ResourceManagerReloadListener) manager -> FashionSkinCache.clear()
		);
	}

	public static @Nullable Button createHideArmorButton(AbstractContainerMenu menu, int leftPos, int topPos) {
		if (!FashionShipping.VISIBLE) {
			return null;
		}
		return HideArmorButton.create(menu, leftPos, topPos);
	}

	public static void recaptureHideArmorButton(@Nullable Button button, AbstractContainerMenu menu, int leftPos, int topPos) {
		if (button instanceof HideArmorButton hideArmor) {
			hideArmor.recapture(menu, leftPos, topPos);
		}
	}

	private static final class HideArmorButton extends ImageButton {
		private static final Identifier SHOW = BcsFurnishings.id("textures/gui/hide_armor_off.png");
		private static final Identifier HIDE = BcsFurnishings.id("textures/gui/hide_armor_on.png");
		private static final WidgetSprites SPRITES = new WidgetSprites(SHOW);
		private static final int SIZE = 16;
		private int slotX;
		private int slotY;

		private HideArmorButton(int x, int y, int slotX, int slotY) {
			super(x, y, SIZE, SIZE, SPRITES, HideArmorButton::toggle, Component.translatable("gui.bcs_furnishings.hide_armor"));
			this.slotX = slotX;
			this.slotY = slotY;
			refreshTooltip();
		}

		static HideArmorButton create(AbstractContainerMenu menu, int leftPos, int topPos) {
			int[] pos = slotPosition(menu);
			int slotX = pos[0];
			int slotY = pos[1];
			return new HideArmorButton(leftPos + slotX, topPos + slotY, slotX, slotY);
		}

		void recapture(AbstractContainerMenu menu, int leftPos, int topPos) {
			int[] pos = slotPosition(menu);
			this.slotX = pos[0];
			this.slotY = pos[1];
			setX(leftPos + this.slotX);
			setY(topPos + this.slotY);
			refreshTooltip();
		}

		@Override
		public void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			refreshTooltip();
			Identifier texture = hiding() ? HIDE : SHOW;
			graphics.blit(RenderPipelines.GUI_TEXTURED, texture, getX(), getY(), 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE);
		}

		private void refreshTooltip() {
			setTooltip(Tooltip.create(Component.translatable(hiding()
					? "gui.bcs_furnishings.hide_armor.on"
					: "gui.bcs_furnishings.hide_armor.off")));
		}

		private static void toggle(Button button) {
			Player player = Minecraft.getInstance().player;
			if (player == null) {
				return;
			}
			boolean next = !FashionAttachments.hideArmor(player);
			player.setAttached(FashionAttachments.HIDE_ARMOR, next);
			ClientPlayNetworking.send(new HideArmorPayload(next));
			if (button instanceof HideArmorButton hideArmor) {
				hideArmor.refreshTooltip();
			}
		}

		private static boolean hiding() {
			Player player = Minecraft.getInstance().player;
			return player != null && FashionAttachments.hideArmor(player);
		}

		private static int[] slotPosition(AbstractContainerMenu menu) {
			if (menu instanceof InventoryMenu) {
				for (Slot slot : menu.slots) {
					if (slot.container instanceof Inventory && slot.getContainerSlot() == Inventory.SLOT_OFFHAND) {
						return new int[]{slot.x, slot.y - 18};
					}
				}
				return new int[]{77, 44};
			}
			int minX = Integer.MAX_VALUE;
			int minY = Integer.MAX_VALUE;
			int maxY = Integer.MIN_VALUE;
			for (Slot slot : menu.slots) {
				if (!(slot instanceof TrinketSlot trinket) || !"cosmetic".equals(trinket.getType().getName())) {
					continue;
				}
				minX = Math.min(minX, slot.x);
				minY = Math.min(minY, slot.y);
				maxY = Math.max(maxY, slot.y);
			}
			if (minX == Integer.MAX_VALUE) {
				return new int[]{-18, 8};
			}
			return new int[]{minX - 18, minY + Math.max(0, (maxY - minY + 16 - SIZE) / 2)};
		}
	}
}
