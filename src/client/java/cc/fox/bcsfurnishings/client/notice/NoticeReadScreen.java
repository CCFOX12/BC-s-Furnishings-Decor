package cc.fox.bcsfurnishings.client.notice;

import cc.fox.bcsfurnishings.notice.ReadNoticePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

public class NoticeReadScreen extends Screen {
	private final @Nullable Integer entityId;
	private final String noticeTitle;
	private final String body;
	private final String author;
	private final NoticeScrollPane pane = new NoticeScrollPane();
	private int cardTop;
	private int cardHeight;

	public NoticeReadScreen(@Nullable Integer entityId, String noticeTitle, String body, String author) {
		super(Component.translatable("block.bcs_furnishings.notice_paper"));
		this.entityId = entityId;
		this.noticeTitle = noticeTitle == null ? "" : noticeTitle;
		this.body = body == null ? "" : body;
		this.author = author == null ? "" : author;
	}

	@Override
	protected void init() {
		if (this.entityId != null && this.minecraft != null && this.minecraft.getConnection() != null) {
			ClientPlayNetworking.send(new ReadNoticePayload(this.entityId));
		}
		this.cardHeight = NoticePaperGui.cardHeight(this.height);
		this.cardTop = NoticePaperGui.top(this.height, this.cardHeight);
		int left = NoticePaperGui.left(this.width);
		int innerLeft = left + NoticePaperGui.INSET;
		int innerWidth = NoticePaperGui.CARD_WIDTH - NoticePaperGui.INSET * 2;
		int headerBottom = layoutHeader(null, innerLeft, innerWidth, this.cardTop);
		int bodyTop = headerBottom + 4;
		int bodyBottom = this.cardTop + this.cardHeight - 14;
		int bodyHeight = Math.max(24, bodyBottom - bodyTop);
		int trackX = left + NoticePaperGui.CARD_WIDTH - NoticePaperGui.INSET - 4;
		int textWidth = Math.max(16, innerWidth - 10);
		this.pane.setBounds(innerLeft, bodyTop, textWidth, bodyHeight, trackX);
		this.pane.setLines(NoticeTextFormatter.layout(this.font, this.body, textWidth));
		int footerY = this.cardTop + this.cardHeight + 6;
		this.addRenderableWidget(Button.builder(
						Component.translatable("gui.bcs_furnishings.notice_paper.close"),
						button -> this.onClose()
				)
				.bounds(left + (NoticePaperGui.CARD_WIDTH - 96) / 2, footerY, 96, 20)
				.build());
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
		NoticePaperGui.drawParchmentCard(
				graphics,
				NoticePaperGui.left(this.width),
				this.cardTop,
				NoticePaperGui.CARD_WIDTH,
				this.cardHeight
		);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		int left = NoticePaperGui.left(this.width);
		int innerLeft = left + NoticePaperGui.INSET;
		int innerWidth = NoticePaperGui.CARD_WIDTH - NoticePaperGui.INSET * 2;
		layoutHeader(graphics, innerLeft, innerWidth, this.cardTop);
		this.pane.render(graphics, this.font, mouseX, mouseY, true);
	}

	private int layoutHeader(@Nullable GuiGraphics graphics, int innerLeft, int innerWidth, int top) {
		String heading = this.noticeTitle.isBlank()
				? Component.translatable("block.bcs_furnishings.notice_paper").getString()
				: this.noticeTitle;
		var titleLines = this.font.split(
				Component.literal(heading).withStyle(ChatFormatting.BOLD),
				innerWidth
		);
		int shown = Math.min(2, titleLines.size());
		int y = top + 12;
		if (graphics != null) {
			for (int i = 0; i < shown; i++) {
				FormattedCharSequence line = titleLines.get(i);
				int x = innerLeft + (innerWidth - this.font.width(line)) / 2;
				graphics.drawString(this.font, line, x, y, NoticePaperGui.TITLE, false);
				y += 11;
			}
		} else {
			y += 11 * Math.max(1, shown);
		}
		y += 4;
		if (graphics != null) {
			NoticePaperGui.drawDivider(graphics, innerLeft, y, innerWidth);
		}
		y += 6;
		if (!this.author.isBlank()) {
			if (graphics != null) {
				Component signed = Component.translatable("gui.bcs_furnishings.notice_paper.signed", this.author);
				int ax = innerLeft + Math.max(0, innerWidth - this.font.width(signed));
				graphics.drawString(this.font, signed, ax, y, NoticePaperGui.MUTED, false);
			}
			y += 12;
		}
		return y;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (this.pane.mouseScrolled(mouseX, mouseY, scrollY)) {
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (event.button() == 0 && this.pane.mouseClicked(event.x(), event.y())) {
			return true;
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (this.pane.mouseDragged(event.y())) {
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		boolean handled = this.pane.mouseReleased();
		return super.mouseReleased(event) || handled;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.pane.keyPressed(event)) {
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
