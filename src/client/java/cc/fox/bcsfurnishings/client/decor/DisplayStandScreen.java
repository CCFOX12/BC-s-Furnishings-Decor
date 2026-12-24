package cc.fox.bcsfurnishings.client.decor;

import cc.fox.bcsfurnishings.decor.DisplayStandBlockEntity;
import cc.fox.bcsfurnishings.decor.DisplayStandConfigC2SPayload;
import cc.fox.bcsfurnishings.decor.DisplayStandMenu;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

public class DisplayStandScreen extends AbstractContainerScreen<DisplayStandMenu> {
	private static final int PANEL = 0xFFC6C6C6;
	private static final int OUTER_BLACK = 0xFF000000;
	private static final int HIGHLIGHT = 0xFFFFFFFF;
	private static final int SHADOW = 0xFF555555;
	private static final int SLOT_DARK = 0xFF373737;
	private static final int SLOT_LIGHT = 0xFFFFFFFF;
	private static final int SLOT_FILL = 0xFF8B8B8B;
	private static final int LABEL_COLOR = 0xFF404040;
	private static final int SLIDER_WIDTH = 156;
	private static final int YAW_STEPS = 24;

	private int committedSpinSpeed;
	private float committedHeightOffset;
	private int committedBaseYawDeg;
	private int spinSpeed;
	private float heightOffset;
	private int baseYawDeg;
	private boolean saved;
	private @Nullable Button modeButton;
	private @Nullable SpinSlider spinSlider;
	private @Nullable HeightSlider heightSlider;
	private @Nullable YawSlider yawSlider;

	public DisplayStandScreen(DisplayStandMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
		this.imageWidth = 248;
		this.imageHeight = 228;
		this.titleLabelX = 8;
		this.titleLabelY = 6;
		this.inventoryLabelX = DisplayStandMenu.PLAYER_INV_X;
		this.inventoryLabelY = 134;
		DisplayStandBlockEntity stand = menu.getStandEntity();
		this.spinSpeed = stand != null ? stand.getSpinSpeed() : DisplayStandBlockEntity.DEFAULT_SPIN_SPEED;
		this.heightOffset = stand != null ? stand.getHeightOffset() : DisplayStandBlockEntity.DEFAULT_HEIGHT_OFFSET;
		this.baseYawDeg = stand != null ? stand.getBaseYawDeg() : DisplayStandBlockEntity.DEFAULT_BASE_YAW_DEG;
		this.committedSpinSpeed = this.spinSpeed;
		this.committedHeightOffset = this.heightOffset;
		this.committedBaseYawDeg = this.baseYawDeg;
	}

	@Override
	protected void init() {
		super.init();
		int sliderX = this.leftPos + 80;
		this.modeButton = this.addRenderableWidget(Button.builder(modeMessage(), button -> this.toggleIsolated())
				.bounds(sliderX, this.topPos + 20, SLIDER_WIDTH, 20)
				.build());
		this.spinSlider = this.addRenderableWidget(new SpinSlider(sliderX, this.topPos + 44, SLIDER_WIDTH, 20));
		this.heightSlider = this.addRenderableWidget(new HeightSlider(sliderX, this.topPos + 66, SLIDER_WIDTH, 20));
		this.yawSlider = this.addRenderableWidget(new YawSlider(sliderX, this.topPos + 88, SLIDER_WIDTH, 20));
		this.addRenderableWidget(Button.builder(
				Component.translatable("gui.bcs_furnishings.display_stand.reset"),
				button -> this.resetDefaults()
		).bounds(sliderX, this.topPos + 110, 74, 20).build());
		this.addRenderableWidget(Button.builder(
				Component.translatable("gui.bcs_furnishings.display_stand.save"),
				button -> this.save()
		).bounds(sliderX + 82, this.topPos + 110, 74, 20).build());
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		int left = this.leftPos;
		int top = this.topPos;
		drawPanel(graphics, left, top, this.imageWidth, this.imageHeight);
		for (Slot slot : this.menu.slots) {
			drawSlotBox(graphics, left + slot.x - 1, top + slot.y - 1);
		}
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, LABEL_COLOR, false);
		graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, LABEL_COLOR, false);
		graphics.drawString(
				this.font,
				Component.translatable("gui.bcs_furnishings.display_stand.slot.item"),
				DisplayStandMenu.SLOT_ITEM_X,
				DisplayStandMenu.SLOT_ITEM_Y - 11,
				LABEL_COLOR,
				false
		);
		graphics.drawString(
				this.font,
				Component.translatable("gui.bcs_furnishings.display_stand.slot.glass_short"),
				DisplayStandMenu.SLOT_GLASS_X,
				DisplayStandMenu.SLOT_GLASS_Y - 11,
				LABEL_COLOR,
				false
		);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		if (this.modeButton != null) {
			this.modeButton.setMessage(modeMessage());
		}
		super.render(graphics, mouseX, mouseY, partialTick);
		this.renderTooltip(graphics, mouseX, mouseY);
		if (this.hoveredSlot != null && !this.hoveredSlot.hasItem()) {
			Component hint = slotHint(this.hoveredSlot.index);
			if (hint != null) {
				graphics.setTooltipForNextFrame(hint, mouseX, mouseY);
			}
		}
	}

	@Override
	public void removed() {
		if (!this.saved && (
				this.spinSpeed != this.committedSpinSpeed
						|| this.heightOffset != this.committedHeightOffset
						|| this.baseYawDeg != this.committedBaseYawDeg
		)) {
			this.preview(this.committedSpinSpeed, this.committedHeightOffset, this.committedBaseYawDeg, this.menu.isIsolated());
		}
		super.removed();
	}

	private void toggleIsolated() {
		boolean next = !this.menu.isIsolated();
		this.menu.setClientIsolated(next);
		this.preview(this.spinSpeed, this.heightOffset, this.baseYawDeg, next);
		this.sendConfig(next);
		if (this.modeButton != null) {
			this.modeButton.setMessage(modeMessage(next));
		}
	}

	private void resetDefaults() {
		DisplayStandBlockEntity stand = this.menu.getStandEntity();
		this.spinSpeed = DisplayStandBlockEntity.DEFAULT_SPIN_SPEED;
		this.heightOffset = DisplayStandBlockEntity.DEFAULT_HEIGHT_OFFSET;
		this.baseYawDeg = stand != null ? stand.getPlacedYawDeg() : DisplayStandBlockEntity.DEFAULT_BASE_YAW_DEG;
		if (this.spinSlider != null) {
			this.spinSlider.setFromSpin(this.spinSpeed);
		}
		if (this.heightSlider != null) {
			this.heightSlider.setFromHeight(this.heightOffset);
		}
		if (this.yawSlider != null) {
			this.yawSlider.setFromYaw(this.baseYawDeg);
		}
		this.preview(this.spinSpeed, this.heightOffset, this.baseYawDeg, this.menu.isIsolated());
		this.sendConfig();
	}

	private void save() {
		this.saved = true;
		this.sendConfig(this.menu.isIsolated());
		this.onClose();
	}

	private void preview(int spinSpeed, float heightOffset, int baseYawDeg, boolean isolated) {
		DisplayStandBlockEntity stand = this.menu.getStandEntity();
		if (stand != null) {
			stand.applyConfig(spinSpeed, heightOffset, baseYawDeg, isolated);
		}
	}

	private void sendConfig() {
		this.sendConfig(this.menu.isIsolated());
	}

	private void sendConfig(boolean isolated) {
		DisplayStandBlockEntity stand = this.menu.getStandEntity();
		if (stand == null) {
			return;
		}
		this.committedSpinSpeed = this.spinSpeed;
		this.committedHeightOffset = this.heightOffset;
		this.committedBaseYawDeg = this.baseYawDeg;
		ClientPlayNetworking.send(new DisplayStandConfigC2SPayload(
				stand.getBlockPos(),
				this.spinSpeed,
				this.heightOffset,
				this.baseYawDeg,
				isolated
		));
	}

	private Component modeMessage() {
		return modeMessage(this.menu.isIsolated());
	}

	private static Component modeMessage(boolean isolated) {
		return Component.translatable(isolated
				? "gui.bcs_furnishings.display_stand.glass_mode.isolated"
				: "gui.bcs_furnishings.display_stand.glass_mode.connected");
	}

	private static @Nullable Component slotHint(int index) {
		return switch (index) {
			case DisplayStandMenu.SLOT_ITEM -> Component.translatable("gui.bcs_furnishings.display_stand.slot.item");
			case DisplayStandMenu.SLOT_GLASS -> Component.translatable("gui.bcs_furnishings.display_stand.slot.glass");
			default -> null;
		};
	}

	private static void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
		graphics.fill(x, y, x + width, y + height, OUTER_BLACK);
		graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, PANEL);
		graphics.fill(x + 1, y + 1, x + width - 3, y + 3, HIGHLIGHT);
		graphics.fill(x + 1, y + 1, x + 3, y + height - 3, HIGHLIGHT);
		graphics.fill(x + 3, y + height - 3, x + width - 1, y + height - 1, SHADOW);
		graphics.fill(x + width - 3, y + 3, x + width - 1, y + height - 1, SHADOW);
	}

	private static void drawSlotBox(GuiGraphics graphics, int x, int y) {
		graphics.fill(x, y, x + 18, y + 1, SLOT_DARK);
		graphics.fill(x, y, x + 1, y + 18, SLOT_DARK);
		graphics.fill(x + 17, y, x + 18, y + 18, SLOT_LIGHT);
		graphics.fill(x, y + 17, x + 18, y + 18, SLOT_LIGHT);
		graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_FILL);
	}

	private final class SpinSlider extends AbstractSliderButton {
		private SpinSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), DisplayStandScreen.this.spinSpeed / 100.0);
			this.updateMessage();
		}

		@Override
		protected void updateMessage() {
			if (DisplayStandScreen.this.spinSpeed <= 0) {
				this.setMessage(Component.translatable("gui.bcs_furnishings.display_stand.spin_speed.still"));
				return;
			}
			this.setMessage(Component.translatable(
					"gui.bcs_furnishings.display_stand.spin_speed",
					DisplayStandScreen.this.spinSpeed
			));
		}

		@Override
		protected void applyValue() {
			DisplayStandScreen.this.spinSpeed = (int) Math.round(this.value * DisplayStandBlockEntity.MAX_SPIN_SPEED);
			DisplayStandScreen.this.preview(
					DisplayStandScreen.this.spinSpeed,
					DisplayStandScreen.this.heightOffset,
					DisplayStandScreen.this.baseYawDeg,
					DisplayStandScreen.this.menu.isIsolated()
			);
		}

		@Override
		public void onRelease(MouseButtonEvent event) {
			super.onRelease(event);
			DisplayStandScreen.this.sendConfig();
		}

		private void setFromSpin(int spinSpeed) {
			this.setValue(spinSpeed / 100.0);
		}
	}

	private final class HeightSlider extends AbstractSliderButton {
		private static final float SPAN = DisplayStandBlockEntity.MAX_HEIGHT_OFFSET - DisplayStandBlockEntity.MIN_HEIGHT_OFFSET;

		private HeightSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), heightToValue(DisplayStandScreen.this.heightOffset));
			this.updateMessage();
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable(
					"gui.bcs_furnishings.display_stand.height_offset",
					String.format(Locale.ROOT, "%+.2f", DisplayStandScreen.this.heightOffset)
			));
		}

		@Override
		protected void applyValue() {
			DisplayStandScreen.this.heightOffset = DisplayStandBlockEntity.clampHeightOffset(
					(float) (this.value * SPAN + DisplayStandBlockEntity.MIN_HEIGHT_OFFSET)
			);
			DisplayStandScreen.this.preview(
					DisplayStandScreen.this.spinSpeed,
					DisplayStandScreen.this.heightOffset,
					DisplayStandScreen.this.baseYawDeg,
					DisplayStandScreen.this.menu.isIsolated()
			);
		}

		@Override
		public void onRelease(MouseButtonEvent event) {
			super.onRelease(event);
			DisplayStandScreen.this.sendConfig();
		}

		private void setFromHeight(float heightOffset) {
			this.setValue(heightToValue(heightOffset));
		}

		private static double heightToValue(float heightOffset) {
			return (heightOffset - DisplayStandBlockEntity.MIN_HEIGHT_OFFSET) / SPAN;
		}
	}

	private final class YawSlider extends AbstractSliderButton {
		private YawSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), yawToValue(DisplayStandScreen.this.baseYawDeg));
			this.updateMessage();
		}

		@Override
		protected void updateMessage() {
			int step = (int) Math.round(this.value * YAW_STEPS);
			int shown = step * 15;
			this.setMessage(Component.translatable("gui.bcs_furnishings.display_stand.base_yaw", shown));
		}

		@Override
		protected void applyValue() {
			int step = (int) Math.round(this.value * YAW_STEPS);
			DisplayStandScreen.this.baseYawDeg = DisplayStandBlockEntity.clampBaseYawDeg(step * 15);
			DisplayStandScreen.this.preview(
					DisplayStandScreen.this.spinSpeed,
					DisplayStandScreen.this.heightOffset,
					DisplayStandScreen.this.baseYawDeg,
					DisplayStandScreen.this.menu.isIsolated()
			);
		}

		@Override
		public void onRelease(MouseButtonEvent event) {
			super.onRelease(event);
			DisplayStandScreen.this.sendConfig();
		}

		private void setFromYaw(int yawDeg) {
			this.setValue(yawToValue(yawDeg));
		}

		private static double yawToValue(int yawDeg) {
			return DisplayStandBlockEntity.clampBaseYawDeg(yawDeg) / 360.0;
		}
	}
}
