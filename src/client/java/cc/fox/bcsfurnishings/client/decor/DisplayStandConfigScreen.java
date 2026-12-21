package cc.fox.bcsfurnishings.client.decor;

import cc.fox.bcsfurnishings.decor.DisplayStandBlockEntity;
import cc.fox.bcsfurnishings.decor.DisplayStandConfigC2SPayload;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DisplayStandConfigScreen extends Screen {
	private static final int PANEL_WIDTH = 240;
	private static final int PANEL_HEIGHT = 148;
	private static final int SLIDER_WIDTH = 224;
	private static final int BUTTON_WIDTH = 108;
	private static final int YAW_STEPS = 24;

	private final DisplayStandBlockEntity stand;
	private final int originalSpinSpeed;
	private final float originalHeightOffset;
	private final int originalBaseYawDeg;
	private int spinSpeed;
	private float heightOffset;
	private int baseYawDeg;
	private boolean saved;
	private SpinSlider spinSlider;
	private HeightSlider heightSlider;
	private YawSlider yawSlider;

	public DisplayStandConfigScreen(DisplayStandBlockEntity stand) {
		super(Component.translatable("gui.bcs_furnishings.display_stand.title"));
		this.stand = stand;
		this.spinSpeed = stand.getSpinSpeed();
		this.heightOffset = stand.getHeightOffset();
		this.baseYawDeg = stand.getBaseYawDeg();
		this.originalSpinSpeed = this.spinSpeed;
		this.originalHeightOffset = this.heightOffset;
		this.originalBaseYawDeg = this.baseYawDeg;
	}

	@Override
	protected void init() {
		int left = (this.width - PANEL_WIDTH) / 2;
		int top = (this.height - PANEL_HEIGHT) / 2;
		int sliderX = left + 8;
		this.spinSlider = this.addRenderableWidget(new SpinSlider(sliderX, top + 28, SLIDER_WIDTH, 20));
		this.heightSlider = this.addRenderableWidget(new HeightSlider(sliderX, top + 54, SLIDER_WIDTH, 20));
		this.yawSlider = this.addRenderableWidget(new YawSlider(sliderX, top + 80, SLIDER_WIDTH, 20));
		int buttonY = top + 114;
		this.addRenderableWidget(Button.builder(
				Component.translatable("gui.bcs_furnishings.display_stand.reset"),
				button -> this.resetDefaults()
		).bounds(left + 8, buttonY, BUTTON_WIDTH, 20).build());
		this.addRenderableWidget(Button.builder(
				Component.translatable("gui.bcs_furnishings.display_stand.save"),
				button -> this.save()
		).bounds(left + PANEL_WIDTH - 8 - BUTTON_WIDTH, buttonY, BUTTON_WIDTH, 20).build());
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
		int left = (this.width - PANEL_WIDTH) / 2;
		int top = (this.height - PANEL_HEIGHT) / 2;
		graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xC0101010);
		graphics.fill(left + 1, top + 1, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, 0xFF2B2B2B);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		int left = (this.width - PANEL_WIDTH) / 2;
		int top = (this.height - PANEL_HEIGHT) / 2;
		graphics.drawString(this.font, this.title, left + 8, top + 10, 0xFFFFFF);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		if (!this.saved) {
			this.stand.applyConfig(this.originalSpinSpeed, this.originalHeightOffset, this.originalBaseYawDeg);
		}
		super.removed();
	}

	private void resetDefaults() {
		this.spinSpeed = DisplayStandBlockEntity.DEFAULT_SPIN_SPEED;
		this.heightOffset = DisplayStandBlockEntity.DEFAULT_HEIGHT_OFFSET;
		this.baseYawDeg = this.stand.getPlacedYawDeg();
		if (this.spinSlider != null) {
			this.spinSlider.setFromSpin(this.spinSpeed);
		}
		if (this.heightSlider != null) {
			this.heightSlider.setFromHeight(this.heightOffset);
		}
		if (this.yawSlider != null) {
			this.yawSlider.setFromYaw(this.baseYawDeg);
		}
		this.preview();
	}

	private void save() {
		this.saved = true;
		this.preview();
		ClientPlayNetworking.send(new DisplayStandConfigC2SPayload(
				this.stand.getBlockPos(),
				this.spinSpeed,
				this.heightOffset,
				this.baseYawDeg
		));
		this.onClose();
	}

	private void preview() {
		this.stand.applyConfig(this.spinSpeed, this.heightOffset, this.baseYawDeg);
	}

	private final class SpinSlider extends AbstractSliderButton {
		private SpinSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), DisplayStandConfigScreen.this.spinSpeed / 100.0);
			this.updateMessage();
		}

		@Override
		protected void updateMessage() {
			if (DisplayStandConfigScreen.this.spinSpeed <= 0) {
				this.setMessage(Component.translatable("gui.bcs_furnishings.display_stand.spin_speed.still"));
				return;
			}
			this.setMessage(Component.translatable(
					"gui.bcs_furnishings.display_stand.spin_speed",
					DisplayStandConfigScreen.this.spinSpeed
			));
		}

		@Override
		protected void applyValue() {
			DisplayStandConfigScreen.this.spinSpeed = (int) Math.round(this.value * DisplayStandBlockEntity.MAX_SPIN_SPEED);
			DisplayStandConfigScreen.this.preview();
		}

		private void setFromSpin(int spinSpeed) {
			this.setValue(spinSpeed / 100.0);
		}
	}

	private final class HeightSlider extends AbstractSliderButton {
		private static final float SPAN = DisplayStandBlockEntity.MAX_HEIGHT_OFFSET - DisplayStandBlockEntity.MIN_HEIGHT_OFFSET;

		private HeightSlider(int x, int y, int width, int height) {
			super(x, y, width, height, Component.empty(), heightToValue(DisplayStandConfigScreen.this.heightOffset));
			this.updateMessage();
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable(
					"gui.bcs_furnishings.display_stand.height_offset",
					String.format(Locale.ROOT, "%+.2f", DisplayStandConfigScreen.this.heightOffset)
			));
		}

		@Override
		protected void applyValue() {
			DisplayStandConfigScreen.this.heightOffset = DisplayStandBlockEntity.clampHeightOffset(
					(float) (this.value * SPAN + DisplayStandBlockEntity.MIN_HEIGHT_OFFSET)
			);
			DisplayStandConfigScreen.this.preview();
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
			super(x, y, width, height, Component.empty(), yawToValue(DisplayStandConfigScreen.this.baseYawDeg));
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
			DisplayStandConfigScreen.this.baseYawDeg = DisplayStandBlockEntity.clampBaseYawDeg(step * 15);
			DisplayStandConfigScreen.this.preview();
		}

		private void setFromYaw(int yawDeg) {
			this.setValue(yawToValue(yawDeg));
		}

		private static double yawToValue(int yawDeg) {
			return DisplayStandBlockEntity.clampBaseYawDeg(yawDeg) / 360.0;
		}
	}
}
