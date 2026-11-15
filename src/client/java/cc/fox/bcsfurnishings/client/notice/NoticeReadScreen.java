package cc.fox.bcsfurnishings.client.notice;

import cc.fox.bcsfurnishings.notice.ReadNoticePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

public class NoticeReadScreen extends Screen {
	private final @Nullable Integer entityId;
	private final String noticeTitle;
	private final String body;
	private final String author;
	private List<FormattedCharSequence> bodyLines = List.of();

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
		int inner = NoticePaperGui.TEX - NoticePaperGui.INSET * 2;
		this.bodyLines = this.font.split(Component.literal(this.body), inner);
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
		String heading = this.noticeTitle.isEmpty()
				? this.title.getString()
				: this.noticeTitle;
		graphics.drawString(this.font, heading, left + NoticePaperGui.INSET, top + 12, NoticePaperGui.TEXT, false);
		int y = top + 28;
		if (!this.author.isEmpty()) {
			graphics.drawString(
					this.font,
					Component.translatable("gui.bcs_furnishings.notice_paper.author", this.author),
					left + NoticePaperGui.INSET,
					y,
					NoticePaperGui.MUTED,
					false
			);
			y += 14;
		}
		int maxY = top + 154;
		for (FormattedCharSequence line : this.bodyLines) {
			if (y + 9 > maxY) {
				break;
			}
			graphics.drawString(this.font, line, left + NoticePaperGui.INSET, y, NoticePaperGui.TEXT, false);
			y += 9;
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
