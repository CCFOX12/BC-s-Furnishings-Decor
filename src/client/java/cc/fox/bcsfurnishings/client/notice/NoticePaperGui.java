package cc.fox.bcsfurnishings.client.notice;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

final class NoticePaperGui {
	static final int CARD_WIDTH = 232;
	static final int FOOTER_SPACE = 26;
	static final int INSET = 14;
	static final int TEXT = 0xFF3B2414;
	static final int TITLE = 0xFF3A1F0D;
	static final int MUTED = 0xFF7D5D38;
	static final int COUNT = 0xFF8C6B43;
	static final int HEADING = 0xFF6E2614;
	static final int ACCENT = 0xFF9E2A2B;
	static final int MARKER = 0xFFB89F74;
	static final int CARET = 0xFF4A2A14;

	static int rgb(int argb) {
		return argb & 0xFFFFFF;
	}

	private static final int SHADOW = 0x55000000;
	private static final int OUTER = 0xFF5C3D24;
	private static final int HIGHLIGHT = 0xFFFBF3DC;
	private static final int SHADE = 0xFFD2BC8B;
	private static final int FILL = 0xFFF4E7C5;
	private static final int VIGNETTE = 0x189E7B48;
	private static final int INNER = 0x407A5530;
	private static final int NAIL = 0x885C3D24;
	private static final int DIVIDER = 0x557A5530;
	private static final int DIAMOND = 0x995C3D24;
	private static final int TRACK = 0x225C3D24;
	private static final int THUMB = 0x996B4728;
	private static final int THUMB_HOT = 0xCC5C3D24;

	private NoticePaperGui() {
	}

	static int cardHeight(int screenHeight) {
		return Math.min(234, Math.max(140, screenHeight - 54));
	}

	static int left(int screenWidth) {
		return (screenWidth - CARD_WIDTH) / 2;
	}

	static int top(int screenHeight, int cardHeight) {
		int used = cardHeight + FOOTER_SPACE;
		return Math.max(8, (screenHeight - used) / 2);
	}

	static void drawParchmentCard(GuiGraphics graphics, int left, int top, int width, int height) {
		graphics.fill(left + 2, top + height, left + width + 2, top + height + 2, SHADOW);
		graphics.fill(left + width, top + 2, left + width + 2, top + height + 2, SHADOW);
		graphics.fill(left, top, left + width, top + height, OUTER);
		graphics.fill(left + 1, top + 1, left + width - 1, top + 2, HIGHLIGHT);
		graphics.fill(left + 1, top + 1, left + 2, top + height - 1, HIGHLIGHT);
		graphics.fill(left + 1, top + height - 2, left + width - 1, top + height - 1, SHADE);
		graphics.fill(left + width - 2, top + 1, left + width - 1, top + height - 1, SHADE);
		graphics.fill(left + 2, top + 2, left + width - 2, top + height - 2, FILL);
		graphics.fill(left + 2, top + 2, left + width - 2, top + 5, VIGNETTE);
		graphics.fill(left + 2, top + height - 5, left + width - 2, top + height - 2, VIGNETTE);
		graphics.fill(left + 2, top + 2, left + 5, top + height - 2, VIGNETTE);
		graphics.fill(left + width - 5, top + 2, left + width - 2, top + height - 2, VIGNETTE);
		int innerL = left + 5;
		int innerT = top + 5;
		int innerR = left + width - 5;
		int innerB = top + height - 5;
		graphics.fill(innerL, innerT, innerR, innerT + 1, INNER);
		graphics.fill(innerL, innerB - 1, innerR, innerB, INNER);
		graphics.fill(innerL, innerT, innerL + 1, innerB, INNER);
		graphics.fill(innerR - 1, innerT, innerR, innerB, INNER);
		graphics.fill(innerL + 1, innerT + 1, innerL + 3, innerT + 3, NAIL);
		graphics.fill(innerR - 3, innerT + 1, innerR - 1, innerT + 3, NAIL);
		graphics.fill(innerL + 1, innerB - 3, innerL + 3, innerB - 1, NAIL);
		graphics.fill(innerR - 3, innerB - 3, innerR - 1, innerB - 1, NAIL);
		for (int i = 0; i < 7; i++) {
			int x = left + width - 9 + i;
			int y = top + height - 9 + i;
			graphics.fill(x, y, left + width - 2, y + 1, 0xFFEFE0B8);
			graphics.fill(x, y, x + 1, top + height - 2, 0xFFC4AE7A);
		}
	}

	static void drawDivider(GuiGraphics graphics, int x, int y, int width) {
		graphics.fill(x, y, x + width, y + 1, DIVIDER);
		int mid = x + width / 2;
		graphics.fill(mid - 1, y - 1, mid + 2, y + 2, DIAMOND);
		graphics.fill(mid, y - 2, mid + 1, y + 3, DIAMOND);
	}

	static void drawScrollbar(
			GuiGraphics graphics,
			int trackX,
			int topY,
			int height,
			int scrollOffset,
			int maxScroll,
			int contentHeight,
			boolean hot
	) {
		if (maxScroll <= 0 || height <= 0) {
			return;
		}
		graphics.fill(trackX, topY, trackX + 4, topY + height, TRACK);
		int thumbH = thumbHeight(height, contentHeight);
		int thumbY = thumbY(topY, height, thumbH, scrollOffset, maxScroll);
		graphics.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, hot ? THUMB_HOT : THUMB);
	}

	static int thumbHeight(int trackHeight, int contentHeight) {
		if (contentHeight <= trackHeight) {
			return trackHeight;
		}
		return Mth.clamp(trackHeight * trackHeight / contentHeight, 12, trackHeight);
	}

	static int thumbY(int topY, int trackHeight, int thumbH, int scrollOffset, int maxScroll) {
		if (maxScroll <= 0) {
			return topY;
		}
		return topY + (int) ((trackHeight - thumbH) * (scrollOffset / (float) maxScroll));
	}

	static boolean overThumb(int mouseX, int mouseY, int trackX, int topY, int height, int scrollOffset, int maxScroll, int contentHeight) {
		if (maxScroll <= 0) {
			return false;
		}
		int thumbH = thumbHeight(height, contentHeight);
		int thumbY = thumbY(topY, height, thumbH, scrollOffset, maxScroll);
		return mouseX >= trackX && mouseX < trackX + 4 && mouseY >= thumbY && mouseY < thumbY + thumbH;
	}

	static boolean overTrack(int mouseX, int mouseY, int trackX, int topY, int height) {
		return mouseX >= trackX && mouseX < trackX + 4 && mouseY >= topY && mouseY < topY + height;
	}

	static int scrollFromThumb(int mouseY, int topY, int height, int contentHeight, int maxScroll) {
		int thumbH = thumbHeight(height, contentHeight);
		int range = Math.max(1, height - thumbH);
		int rel = Mth.clamp(mouseY - topY - thumbH / 2, 0, range);
		return maxScroll * rel / range;
	}
}
