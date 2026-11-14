package cc.fox.bcsfurnishings.client.notice;

import cc.fox.bcsfurnishings.notice.NoticeContent;
import cc.fox.bcsfurnishings.notice.SaveNoticeDraftPayload;
import cc.fox.bcsfurnishings.notice.SealNoticePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

public class NoticeEditScreen extends Screen {
	private final InteractionHand hand;
	private final int slot;
	private final String initialTitle;
	private final String initialBody;
	private EditBox titleBox;
	private MultiLineEditBox bodyBox;
	private Button complete;
	private boolean sealed;

	public NoticeEditScreen(InteractionHand hand, int slot, String initialTitle, String initialBody) {
		super(Component.translatable("block.bcs_furnishings.notice_paper"));
		this.hand = hand;
		this.slot = slot;
		this.initialTitle = initialTitle == null ? "" : initialTitle;
		this.initialBody = initialBody == null ? "" : initialBody;
	}

	@Override
	protected void init() {
		int left = NoticePaperGui.left(this.width);
		int top = NoticePaperGui.top(this.height);
		int inner = NoticePaperGui.TEX - NoticePaperGui.INSET * 2;
		this.titleBox = new EditBox(
				this.font,
				left + NoticePaperGui.INSET,
				top + 28,
				inner,
				20,
				Component.translatable("gui.bcs_furnishings.notice_paper.title")
		);
		this.titleBox.setMaxLength(NoticeContent.MAX_TITLE);
		this.titleBox.setHint(Component.translatable("gui.bcs_furnishings.notice_paper.title"));
		this.titleBox.setValue(this.initialTitle);
		this.titleBox.setResponder(value -> this.refreshComplete());
		this.titleBox.setBordered(false);
		this.titleBox.setTextColor(NoticePaperGui.TEXT);
		this.titleBox.setTextShadow(false);
		this.addRenderableWidget(this.titleBox);

		this.bodyBox = MultiLineEditBox.builder()
				.setX(left + NoticePaperGui.INSET)
				.setY(top + 54)
				.setPlaceholder(Component.translatable("gui.bcs_furnishings.notice_paper.body"))
				.setTextColor(NoticePaperGui.TEXT)
				.setTextShadow(false)
				.setShowBackground(false)
				.setShowDecorations(false)
				.build(
						this.font,
						inner,
						100,
						Component.translatable("gui.bcs_furnishings.notice_paper.body")
				);
		this.bodyBox.setCharacterLimit(NoticeContent.MAX_BODY);
		this.bodyBox.setValue(this.initialBody);
		this.bodyBox.setValueListener(value -> this.refreshComplete());
		this.addRenderableWidget(this.bodyBox);

		this.complete = this.addRenderableWidget(Button.builder(
						Component.translatable("gui.bcs_furnishings.notice_paper.complete"),
						button -> this.complete()
				)
				.bounds(left + NoticePaperGui.INSET, top + 162, inner, 20)
				.build());
		this.setInitialFocus(this.titleBox);
		this.refreshComplete();
	}

	private void refreshComplete() {
		if (this.complete == null || this.titleBox == null || this.bodyBox == null) {
			return;
		}
		this.complete.active = hasText(this.titleBox.getValue()) || hasText(this.bodyBox.getValue());
	}

	private void complete() {
		if (this.titleBox == null || this.bodyBox == null) {
			return;
		}
		if (!hasText(this.titleBox.getValue()) && !hasText(this.bodyBox.getValue())) {
			return;
		}
		this.sealed = true;
		if (this.minecraft != null && this.minecraft.getConnection() != null) {
			ClientPlayNetworking.send(new SealNoticePayload(
					this.hand == InteractionHand.OFF_HAND,
					this.slot,
					this.titleBox.getValue(),
					this.bodyBox.getValue()
			));
		}
		this.onClose();
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
		NoticePaperGui.blitBackground(graphics, NoticePaperGui.left(this.width), NoticePaperGui.top(this.height));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		int left = NoticePaperGui.left(this.width);
		int top = NoticePaperGui.top(this.height);
		graphics.drawString(this.font, this.title, left + NoticePaperGui.INSET, top + 12, NoticePaperGui.TEXT, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		if (!this.sealed && this.titleBox != null && this.bodyBox != null
				&& this.minecraft != null && this.minecraft.getConnection() != null) {
			ClientPlayNetworking.send(new SaveNoticeDraftPayload(
					this.hand == InteractionHand.OFF_HAND,
					this.slot,
					this.titleBox.getValue(),
					this.bodyBox.getValue()
			));
		}
		super.removed();
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}
}
