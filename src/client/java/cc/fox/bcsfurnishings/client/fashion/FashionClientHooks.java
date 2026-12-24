package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.client.mixin.AbstractContainerMenuLastSlotsAccessor;
import cc.fox.bcsfurnishings.fashion.FashionAttachments;
import cc.fox.bcsfurnishings.fashion.HideArmorPayload;
import dev.emi.trinkets.SurvivalTrinketSlot;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

public final class FashionClientHooks {
	private FashionClientHooks() {
	}

	public static void register() {
		FashionItemRenderers.register();
		ClientTickEvents.END_CLIENT_TICK.register(client -> FashionSkinCache.tick());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
				client.execute(FashionSkinCache::clear));
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloader(
				BcsFurnishings.id("fashion_skins"),
				(ResourceManagerReloadListener) manager -> FashionSkinCache.clear()
		);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
				helper.register(new FashionHeadFeatureRenderer(avatarRenderer));
			}
			if (renderer instanceof ArmorStandRenderer armorStandRenderer) {
				helper.register(new ArmorStandFashionLayer(armorStandRenderer, context.getModelSet()));
			}
		});
	}

	public static @Nullable Button createHideArmorButton(AbstractContainerMenu menu, int leftPos, int topPos) {
		return HideArmorButton.create(menu, leftPos, topPos);
	}

	public static void recaptureHideArmorButton(@Nullable Button button, AbstractContainerMenu menu, int leftPos, int topPos) {
		if (button instanceof HideArmorButton hideArmor) {
			hideArmor.recapture(menu, leftPos, topPos);
		}
	}

	public static void syncTrinketLastSlots(@Nullable AbstractContainerMenu menu) {
		if (menu == null) {
			return;
		}
		NonNullList<ItemStack> lastSlots = ((AbstractContainerMenuLastSlotsAccessor) menu).bcsfurnishings$lastSlots();
		for (int i = 0; i < menu.slots.size() && i < lastSlots.size(); i++) {
			Slot slot = menu.slots.get(i);
			if (!(slot instanceof SurvivalTrinketSlot)) {
				continue;
			}
			ItemStack current = slot.getItem();
			if (!ItemStack.matches(lastSlots.get(i), current)) {
				lastSlots.set(i, current.copy());
			}
		}
	}

	private static final class HideArmorButton extends Button {
		private static final int SIZE = 14;
		private static final int HELMET_SLOT = 39;
		private static final int OFFHAND_SLOT = 40;
		private static final int CREATIVE_HELMET_INDEX = 5;
		private static final int CREATIVE_OFFHAND_INDEX = 45;
		private static final ItemStack HELMET = new ItemStack(Items.IRON_HELMET);
		private int slotX;
		private int slotY;

		private HideArmorButton(int x, int y, int slotX, int slotY) {
			super(x, y, SIZE, SIZE, Component.translatable("gui.bcs_furnishings.hide_armor"), HideArmorButton::toggle, DEFAULT_NARRATION);
			this.slotX = slotX;
			this.slotY = slotY;
			refreshTooltip();
		}

		static HideArmorButton create(AbstractContainerMenu menu, int leftPos, int topPos) {
			int[] pos = slotPosition(menu);
			return new HideArmorButton(leftPos + pos[0], topPos + pos[1], pos[0], pos[1]);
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
		protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			refreshTooltip();
			Matrix3x2fStack pose = graphics.pose();
			pose.pushMatrix();
			pose.translate(getX() + 1.0F, getY() + 1.0F);
			pose.scale(12.0F / 16.0F, 12.0F / 16.0F);
			graphics.renderFakeItem(HELMET, 0, 0);
			pose.popMatrix();
			if (hiding()) {
				graphics.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, 0x66000000);
				int x0 = getX() + 3;
				int y0 = getY() + 3;
				int x1 = getX() + getWidth() - 4;
				int y1 = getY() + getHeight() - 4;
				for (int i = 0; i <= 10; i++) {
					int x = x0 + (x1 - x0) * i / 10;
					int y = y0 + (y1 - y0) * i / 10;
					graphics.fill(x, y, x + 2, y + 2, 0xFFE03C3C);
				}
			}
		}

		private void refreshTooltip() {
			boolean hide = hiding();
			Component main = Component.translatable(hide
					? "gui.bcs_furnishings.hide_armor.hide"
					: "gui.bcs_furnishings.hide_armor.show");
			Component hint = Component.translatable(hide
							? "gui.bcs_furnishings.hide_armor.hide.hint"
							: "gui.bcs_furnishings.hide_armor.show.hint")
					.withStyle(ChatFormatting.GRAY);
			setTooltip(Tooltip.create(main.copy().append("\n").append(hint)));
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
			boolean creative = !(menu instanceof InventoryMenu);
			Slot helmet = null;
			Slot offhand = null;
			for (Slot slot : menu.slots) {
				if (!(slot.container instanceof Inventory)) {
					continue;
				}
				int id = slot.getContainerSlot();
				if (creative) {
					if (id == CREATIVE_HELMET_INDEX) {
						helmet = slot;
					} else if (id == CREATIVE_OFFHAND_INDEX) {
						offhand = slot;
					}
				} else if (id == HELMET_SLOT) {
					helmet = slot;
				} else if (id == OFFHAND_SLOT) {
					offhand = slot;
				}
			}
			if (creative && offhand != null) {
				return new int[]{offhand.x, offhand.y + 21};
			}
			if (helmet != null) {
				return new int[]{helmet.x + 53, helmet.y + 1};
			}
			return creative ? new int[]{35, 41} : new int[]{61, 9};
		}
	}
}
