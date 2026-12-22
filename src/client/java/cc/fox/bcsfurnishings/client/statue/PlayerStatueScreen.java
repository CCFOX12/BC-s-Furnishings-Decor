package cc.fox.bcsfurnishings.client.statue;

import cc.fox.bcsfurnishings.statue.PlayerStatueBlockEntity;
import cc.fox.bcsfurnishings.statue.PlayerStatueMenu;
import cc.fox.bcsfurnishings.statue.PlayerStatuePoses;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

public class PlayerStatueScreen extends AbstractContainerScreen<PlayerStatueMenu> {
	private static final int PREVIEW_X = 30;
	private static final int PREVIEW_Y = 18;
	private static final int PREVIEW_W = 56;
	private static final int PREVIEW_H = 72;
	private static final float PREVIEW_SCALE = 29.0F;
	private static final int PANEL = 0xFFC6C6C6;
	private static final int OUTER_BLACK = 0xFF000000;
	private static final int HIGHLIGHT = 0xFFFFFFFF;
	private static final int SHADOW = 0xFF555555;
	private static final int SLOT_DARK = 0xFF373737;
	private static final int SLOT_LIGHT = 0xFFFFFFFF;
	private static final int SLOT_FILL = 0xFF8B8B8B;
	private static final int LABEL_COLOR = 0xFF404040;
	private static final int POSE_NAME_MAX_WIDTH = 64;

	private final PlayerStatueRenderState previewState = new PlayerStatueRenderState();
	private float previewYaw = 20.0F;
	private boolean draggingPreview;

	public PlayerStatueScreen(PlayerStatueMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
		this.imageWidth = 176;
		this.imageHeight = 176;
		this.titleLabelX = 8;
		this.titleLabelY = 6;
	}

	@Override
	protected void init() {
		super.init();
		this.addRenderableWidget(Button.builder(Component.literal("<"), button -> this.sendPoseClick(PlayerStatueMenu.BUTTON_PREV_POSE))
				.bounds(this.leftPos + 98, this.topPos + 68, 26, 18)
				.build());
		this.addRenderableWidget(Button.builder(Component.literal(">"), button -> this.sendPoseClick(PlayerStatueMenu.BUTTON_NEXT_POSE))
				.bounds(this.leftPos + 136, this.topPos + 68, 26, 18)
				.build());
	}

	private void sendPoseClick(int buttonId) {
		if (this.minecraft != null && this.minecraft.gameMode != null) {
			this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
		}
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		int left = this.leftPos;
		int top = this.topPos;
		drawPanel(graphics, left, top, this.imageWidth, this.imageHeight);
		for (Slot slot : this.menu.slots) {
			drawSlotBox(graphics, left + slot.x - 1, top + slot.y - 1);
		}
		int previewLeft = left + PREVIEW_X;
		int previewTop = top + PREVIEW_Y;
		drawSlotBox(graphics, previewLeft - 1, previewTop - 1, PREVIEW_W + 2, PREVIEW_H + 2);
		graphics.fill(previewLeft, previewTop, previewLeft + PREVIEW_W, previewTop + PREVIEW_H, OUTER_BLACK);
		submitStatuePreview(graphics, previewLeft, previewTop);
	}

	private void submitStatuePreview(GuiGraphics graphics, int x0, int y0) {
		PlayerStatueBlockEntity blockEntity = this.menu.getStatueEntity();
		if (blockEntity == null || this.minecraft == null) {
			return;
		}
		BlockEntityRenderer<?, ?> renderer = this.minecraft.getBlockEntityRenderDispatcher().getRenderer(blockEntity);
		if (!(renderer instanceof PlayerStatueBlockRenderer statueRenderer)) {
			return;
		}
		statueRenderer.populateStatueState(blockEntity, this.previewState, LightTexture.FULL_BRIGHT);
		int x1 = x0 + PREVIEW_W;
		int y1 = y0 + PREVIEW_H;
		graphics.guiRenderState.submitPicturesInPictureState(new StatueGuiPreviewState(
				this.previewState,
				statueRenderer,
				this.previewYaw,
				0.0F,
				x0,
				y0,
				x1,
				y1,
				PREVIEW_SCALE,
				new Matrix3x2f(graphics.pose()),
				null
		));
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, LABEL_COLOR, false);
		Component poseName = Component.translatable(PlayerStatuePoses.poseNameKey(this.menu.getPose()));
		if (this.font.width(poseName) > POSE_NAME_MAX_WIDTH) {
			poseName = Component.literal(this.font.plainSubstrByWidth(poseName.getString(), POSE_NAME_MAX_WIDTH - 6) + "...");
		}
		int poseWidth = this.font.width(poseName);
		graphics.drawString(this.font, poseName, 130 - poseWidth / 2, 55, LABEL_COLOR, false);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		this.renderTooltip(graphics, mouseX, mouseY);
		if (this.hoveredSlot != null && !this.hoveredSlot.hasItem()) {
			Component hint = slotHint(this.hoveredSlot.index);
			if (hint != null) {
				graphics.setTooltipForNextFrame(hint, mouseX, mouseY);
			}
		} else if (this.hoveredSlot == null && isInPreview(mouseX, mouseY)) {
			graphics.setTooltipForNextFrame(Component.translatable("gui.bcs_furnishings.player_statue.preview.rotate"), mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && isInPreview((int) event.x(), (int) event.y())) {
			this.draggingPreview = true;
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (this.draggingPreview) {
			this.previewYaw = Mth.wrapDegrees(this.previewYaw - (float) deltaX * 1.4F);
			return true;
		}
		return super.mouseDragged(event, deltaX, deltaY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.draggingPreview = false;
		return super.mouseReleased(event);
	}

	private boolean isInPreview(int mouseX, int mouseY) {
		int relX = mouseX - this.leftPos;
		int relY = mouseY - this.topPos;
		return relX >= PREVIEW_X && relX < PREVIEW_X + PREVIEW_W && relY >= PREVIEW_Y && relY < PREVIEW_Y + PREVIEW_H;
	}

	private static @Nullable Component slotHint(int index) {
		return switch (index) {
			case 0 -> Component.translatable("gui.bcs_furnishings.player_statue.slot.head");
			case 1 -> Component.translatable("gui.bcs_furnishings.player_statue.slot.chest");
			case 2 -> Component.translatable("gui.bcs_furnishings.player_statue.slot.legs");
			case 3 -> Component.translatable("gui.bcs_furnishings.player_statue.slot.feet");
			case 4 -> Component.translatable("gui.bcs_furnishings.player_statue.slot.mainhand");
			case 5 -> Component.translatable("gui.bcs_furnishings.player_statue.slot.offhand");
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
		drawSlotBox(graphics, x, y, 18, 18);
	}

	private static void drawSlotBox(GuiGraphics graphics, int x, int y, int width, int height) {
		graphics.fill(x, y, x + width, y + 1, SLOT_DARK);
		graphics.fill(x, y, x + 1, y + height, SLOT_DARK);
		graphics.fill(x + width - 1, y, x + width, y + height, SLOT_LIGHT);
		graphics.fill(x, y + height - 1, x + width, y + height, SLOT_LIGHT);
		graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, SLOT_FILL);
	}
}
