package cc.fox.bcsfurnishings.client.notice;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

final class NoticeTextFormatter {
	enum Align {
		LEFT,
		CENTER
	}

	enum Kind {
		TEXT,
		BULLET,
		DIVIDER,
		BLANK
	}

	record VisualLine(int height, int extraTop, Align align, Kind kind, FormattedCharSequence text) {
		static VisualLine blank() {
			return new VisualLine(6, 0, Align.LEFT, Kind.BLANK, FormattedCharSequence.EMPTY);
		}

		static VisualLine divider() {
			return new VisualLine(9, 0, Align.LEFT, Kind.DIVIDER, FormattedCharSequence.EMPTY);
		}
	}

	private NoticeTextFormatter() {
	}

	static List<VisualLine> layout(Font font, String body, int width) {
		List<VisualLine> lines = new ArrayList<>();
		if (body == null || body.isEmpty()) {
			return lines;
		}
		String[] raw = body.split("\n", -1);
		int wrap = Math.max(8, width);
		for (String source : raw) {
			String line = source.replace("\r", "");
			if (line.isEmpty()) {
				lines.add(VisualLine.blank());
				continue;
			}
			if ("---".equals(line.trim())) {
				lines.add(VisualLine.divider());
				continue;
			}
			boolean heading = line.startsWith("# ");
			boolean center = line.startsWith(">> ");
			boolean bullet = line.startsWith("- ");
			String rest = heading ? line.substring(2) : center ? line.substring(3) : bullet ? line.substring(2) : line;
			Component styled = heading
					? parseInline(rest).copy().withStyle(style -> style.withBold(true).withColor(NoticePaperGui.rgb(NoticePaperGui.HEADING)))
					: parseInline(rest);
			int indent = bullet ? 8 : 0;
			int inner = Math.max(8, wrap - indent);
			List<FormattedCharSequence> wrapped = font.split(styled, inner);
			if (wrapped.isEmpty()) {
				wrapped = List.of(FormattedCharSequence.EMPTY);
			}
			boolean first = true;
			for (FormattedCharSequence piece : wrapped) {
				int extra = heading && first ? 3 : 0;
				int height = heading ? 13 : 11;
				Kind kind = bullet ? Kind.BULLET : Kind.TEXT;
				Align align = center ? Align.CENTER : Align.LEFT;
				lines.add(new VisualLine(height, extra, align, kind, piece));
				first = false;
			}
		}
		return lines;
	}

	static int contentHeight(List<VisualLine> lines) {
		int height = 0;
		for (VisualLine line : lines) {
			height += line.extraTop() + line.height();
		}
		return height;
	}

	static void render(
			GuiGraphics graphics,
			Font font,
			List<VisualLine> lines,
			int left,
			int top,
			int width,
			int scroll
	) {
		int y = top - scroll;
		for (VisualLine line : lines) {
			y += line.extraTop();
			if (line.kind() == Kind.BLANK) {
				y += line.height();
				continue;
			}
			if (line.kind() == Kind.DIVIDER) {
				NoticePaperGui.drawDivider(graphics, left, y + 4, width);
				y += line.height();
				continue;
			}
			int textX = left;
			if (line.kind() == Kind.BULLET) {
				graphics.fill(left + 1, y + 4, left + 3, y + 6, NoticePaperGui.TEXT);
				textX = left + 8;
			} else if (line.align() == Align.CENTER) {
				textX = left + Math.max(0, (width - font.width(line.text())) / 2);
			}
			int color = line.kind() == Kind.TEXT || line.kind() == Kind.BULLET ? NoticePaperGui.TEXT : NoticePaperGui.HEADING;
			graphics.drawString(font, line.text(), textX, y, color, false);
			y += line.height();
		}
	}

	static Component parseInline(String source) {
		MutableComponent root = Component.empty();
		int index = 0;
		while (index < source.length()) {
			int bold = source.indexOf("**", index);
			int red = source.indexOf("==", index);
			int next = nextMark(bold, red);
			if (next < 0) {
				root.append(Component.literal(source.substring(index)));
				break;
			}
			root.append(Component.literal(source.substring(index, next)));
			if (bold == next) {
				int close = source.indexOf("**", next + 2);
				if (close < 0) {
					root.append(Component.literal(source.substring(next)));
					break;
				}
				root.append(Component.literal(source.substring(next + 2, close)).withStyle(ChatFormatting.BOLD));
				index = close + 2;
			} else {
				int close = source.indexOf("==", next + 2);
				if (close < 0) {
					root.append(Component.literal(source.substring(next)));
					break;
				}
				root.append(Component.literal(source.substring(next + 2, close)).withStyle(Style.EMPTY
						.withBold(true)
						.withColor(NoticePaperGui.rgb(NoticePaperGui.ACCENT))));
				index = close + 2;
			}
		}
		return root;
	}

	private static int nextMark(int bold, int red) {
		if (bold < 0) {
			return red;
		}
		if (red < 0) {
			return bold;
		}
		return Math.min(bold, red);
	}
}
