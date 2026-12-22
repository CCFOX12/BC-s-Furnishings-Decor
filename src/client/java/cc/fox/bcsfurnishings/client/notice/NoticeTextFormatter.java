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
		BULLET_CONT,
		DIVIDER,
		BLANK
	}

	enum InlineKind {
		TEXT,
		MARKER,
		BOLD,
		RED
	}

	record InlineRun(int start, int end, InlineKind kind) {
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
				Kind kind = bullet ? (first ? Kind.BULLET : Kind.BULLET_CONT) : Kind.TEXT;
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
			} else if (line.kind() == Kind.BULLET_CONT) {
				textX = left + 8;
			} else if (line.align() == Align.CENTER) {
				textX = left + Math.max(0, (width - font.width(line.text())) / 2);
			}
			int color = line.kind() == Kind.TEXT || line.kind() == Kind.BULLET || line.kind() == Kind.BULLET_CONT
					? NoticePaperGui.TEXT
					: NoticePaperGui.HEADING;
			graphics.drawString(font, line.text(), textX, y, color, false);
			y += line.height();
		}
	}

	static Component parseInline(String source) {
		MutableComponent root = Component.empty();
		for (InlineRun run : scanInlineRuns(source, 0)) {
			String piece = source.substring(run.start(), run.end());
			switch (run.kind()) {
				case TEXT -> root.append(Component.literal(piece));
				case MARKER -> {
				}
				case BOLD -> root.append(Component.literal(piece).withStyle(ChatFormatting.BOLD));
				case RED -> root.append(Component.literal(piece).withStyle(Style.EMPTY
						.withBold(true)
						.withColor(NoticePaperGui.rgb(NoticePaperGui.ACCENT))));
			}
		}
		return root;
	}

	static List<InlineRun> scanInlineRuns(String source, int from) {
		List<InlineRun> runs = new ArrayList<>();
		int index = Math.max(0, from);
		int length = source.length();
		while (index < length) {
			int bold = source.indexOf("**", index);
			int red = source.indexOf("==", index);
			int next = nextMark(bold, red);
			if (next < 0) {
				runs.add(new InlineRun(index, length, InlineKind.TEXT));
				break;
			}
			if (next > index) {
				runs.add(new InlineRun(index, next, InlineKind.TEXT));
			}
			if (bold == next) {
				int close = source.indexOf("**", next + 2);
				if (close < 0) {
					runs.add(new InlineRun(next, length, InlineKind.TEXT));
					break;
				}
				runs.add(new InlineRun(next, next + 2, InlineKind.MARKER));
				if (close > next + 2) {
					runs.add(new InlineRun(next + 2, close, InlineKind.BOLD));
				}
				runs.add(new InlineRun(close, close + 2, InlineKind.MARKER));
				index = close + 2;
			} else {
				int close = source.indexOf("==", next + 2);
				if (close < 0) {
					runs.add(new InlineRun(next, length, InlineKind.TEXT));
					break;
				}
				runs.add(new InlineRun(next, next + 2, InlineKind.MARKER));
				if (close > next + 2) {
					runs.add(new InlineRun(next + 2, close, InlineKind.RED));
				}
				runs.add(new InlineRun(close, close + 2, InlineKind.MARKER));
				index = close + 2;
			}
		}
		return runs;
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
