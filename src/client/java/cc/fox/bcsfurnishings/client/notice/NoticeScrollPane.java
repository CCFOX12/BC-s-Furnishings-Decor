package cc.fox.bcsfurnishings.client.notice;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

final class NoticeScrollPane {
	private static final int WHEEL = 22;
	int left;
	int top;
	int width;
	int height;
	int trackX;
	int scroll;
	boolean dragging;
	private List<NoticeTextFormatter.VisualLine> lines = List.of();

	void setBounds(int left, int top, int width, int height, int trackX) {
		this.left = left;
		this.top = top;
		this.width = width;
		this.height = height;
		this.trackX = trackX;
		clamp();
	}

	void setLines(List<NoticeTextFormatter.VisualLine> lines) {
		this.lines = lines == null ? List.of() : lines;
		clamp();
	}

	int contentHeight() {
		return NoticeTextFormatter.contentHeight(this.lines);
	}

	int maxScroll() {
		return Math.max(0, contentHeight() - this.height);
	}

	void clamp() {
		this.scroll = Mth.clamp(this.scroll, 0, maxScroll());
	}

	boolean over(double mouseX, double mouseY) {
		return mouseX >= this.left
				&& mouseX < this.left + this.width + 8
				&& mouseY >= this.top
				&& mouseY < this.top + this.height;
	}

	void render(GuiGraphics graphics, Font font, int mouseX, int mouseY, boolean showHint) {
		clamp();
		graphics.enableScissor(this.left, this.top, this.left + this.width, this.top + this.height);
		NoticeTextFormatter.render(graphics, font, this.lines, this.left, this.top, this.width, this.scroll);
		graphics.disableScissor();
		int max = maxScroll();
		boolean hot = this.dragging || NoticePaperGui.overThumb(
				mouseX, mouseY, this.trackX, this.top, this.height, this.scroll, max, contentHeight());
		NoticePaperGui.drawScrollbar(graphics, this.trackX, this.top, this.height, this.scroll, max, contentHeight(), hot);
		if (showHint && max > 0 && this.scroll < max) {
			Component hint = Component.translatable("gui.bcs_furnishings.notice_paper.scroll_hint");
			int hx = this.left + this.width - font.width(hint) - 2;
			int hy = this.top + this.height - 10;
			graphics.drawString(font, hint, hx, hy, 0xAA7D5D38, false);
		}
	}

	boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
		if (maxScroll() <= 0 || !over(mouseX, mouseY)) {
			return false;
		}
		this.scroll -= (int) Math.signum(scrollY) * WHEEL;
		clamp();
		return true;
	}

	boolean mouseClicked(double mouseX, double mouseY) {
		if (maxScroll() <= 0) {
			return false;
		}
		if (NoticePaperGui.overTrack((int) mouseX, (int) mouseY, this.trackX, this.top, this.height)
				|| NoticePaperGui.overThumb(
						(int) mouseX, (int) mouseY, this.trackX, this.top, this.height, this.scroll, maxScroll(), contentHeight())) {
			this.dragging = true;
			this.scroll = NoticePaperGui.scrollFromThumb((int) mouseY, this.top, this.height, contentHeight(), maxScroll());
			clamp();
			return true;
		}
		return false;
	}

	boolean mouseDragged(double mouseY) {
		if (!this.dragging) {
			return false;
		}
		this.scroll = NoticePaperGui.scrollFromThumb((int) mouseY, this.top, this.height, contentHeight(), maxScroll());
		clamp();
		return true;
	}

	boolean mouseReleased() {
		if (!this.dragging) {
			return false;
		}
		this.dragging = false;
		return true;
	}

	boolean keyPressed(KeyEvent event) {
		if (maxScroll() <= 0) {
			return false;
		}
		if (event.isUp()) {
			this.scroll -= 11;
			clamp();
			return true;
		}
		if (event.isDown()) {
			this.scroll += 11;
			clamp();
			return true;
		}
		if (event.key() == InputConstants.KEY_PAGEUP) {
			this.scroll -= Math.max(11, this.height - 11);
			clamp();
			return true;
		}
		if (event.key() == InputConstants.KEY_PAGEDOWN) {
			this.scroll += Math.max(11, this.height - 11);
			clamp();
			return true;
		}
		return false;
	}
}
