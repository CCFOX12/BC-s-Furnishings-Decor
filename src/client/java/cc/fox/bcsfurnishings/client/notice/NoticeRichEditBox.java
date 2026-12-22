package cc.fox.bcsfurnishings.client.notice;

import cc.fox.bcsfurnishings.notice.NoticeContent;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;

final class NoticeRichEditBox extends AbstractWidget {
	private static final int WHEEL = 22;
	private static final int TRACK_W = 4;
	private static final int DIVIDER_FILL = 0xDDF4E7C5;
	private static final Style STYLE_TEXT = Style.EMPTY.withBold(false).withColor(NoticePaperGui.rgb(NoticePaperGui.TEXT));
	private static final Style STYLE_HEADING = Style.EMPTY.withBold(true).withColor(NoticePaperGui.rgb(NoticePaperGui.HEADING));
	private static final Style STYLE_MARKER = Style.EMPTY.withBold(false).withColor(NoticePaperGui.rgb(NoticePaperGui.MARKER));
	private static final Style STYLE_RED = Style.EMPTY.withBold(true).withColor(NoticePaperGui.rgb(NoticePaperGui.ACCENT));

	private final Font font;
	private final Component placeholder;
	private String value = "";
	private Style[] styles = new Style[0];
	private List<EditLine> lines = List.of();
	private int cursor;
	private int selectCursor;
	private boolean selecting;
	private int scroll;
	private boolean draggingBar;
	private boolean draggingText;
	private long focusedTime = Util.getMillis();
	private int characterLimit = NoticeContent.MAX_BODY;
	private int trackX;
	private Consumer<String> valueListener = ignored -> {
	};

	NoticeRichEditBox(Font font, int x, int y, int width, int height, Component placeholder) {
		super(x, y, width, height, placeholder);
		this.font = font;
		this.placeholder = placeholder;
		this.trackX = x + width - TRACK_W;
		this.reflow();
	}

	void setTrackX(int trackX) {
		this.trackX = trackX;
	}

	void setCharacterLimit(int limit) {
		this.characterLimit = Math.max(0, limit);
	}

	void setValueListener(Consumer<String> listener) {
		this.valueListener = listener == null ? ignored -> {
		} : listener;
	}

	String getValue() {
		return this.value;
	}

	void setValue(String text) {
		String next = truncate(sanitize(text), this.characterLimit);
		this.value = next;
		this.cursor = next.length();
		this.selectCursor = this.cursor;
		this.selecting = false;
		this.onValueChange();
	}

	int cursor() {
		return this.cursor;
	}

	void seekCursor(int index) {
		this.cursor = Mth.clamp(index, 0, this.value.length());
		if (!this.selecting) {
			this.selectCursor = this.cursor;
		}
		this.ensureCursorVisible();
	}

	boolean hasSelection() {
		return this.selectCursor != this.cursor;
	}

	String getSelectedText() {
		int begin = this.selectionBegin();
		int end = this.selectionEnd();
		return this.value.substring(begin, end);
	}

	void insertText(String text) {
		this.replace(this.selectionBegin(), this.selectionEnd(), text, -1, -1);
	}

	void wrapSelectionOrInsert(String mark, String placeholder) {
		int begin = this.selectionBegin();
		int end = this.selectionEnd();
		int markLen = mark.length();
		if (this.hasSelection()) {
			if (end - begin >= markLen * 2
					&& this.value.startsWith(mark, begin)
					&& this.value.startsWith(mark, end - markLen)) {
				String inner = this.value.substring(begin + markLen, end - markLen);
				this.replace(begin, end, inner, begin, begin + inner.length());
				return;
			}
			if (begin >= markLen
					&& end + markLen <= this.value.length()
					&& this.value.startsWith(mark, begin - markLen)
					&& this.value.startsWith(mark, end)) {
				String inner = this.value.substring(begin, end);
				this.replace(begin - markLen, end + markLen, inner, begin - markLen, begin - markLen + inner.length());
				return;
			}
			this.replace(begin, end, mark + this.value.substring(begin, end) + mark, begin + markLen, begin + markLen + (end - begin));
			return;
		}
		String sample = placeholder == null ? "" : placeholder;
		int innerStart = begin + markLen;
		this.replace(begin, end, mark + sample + mark, innerStart, innerStart + sample.length());
	}

	void toggleLinePrefix(String prefix) {
		int begin = lineBegin(this.value, this.cursor);
		int end = lineEnd(this.value, begin);
		String raw = this.value.substring(begin, end);
		boolean atEnd = this.cursor >= end;
		boolean had = raw.startsWith(prefix);
		String stripped = stripLinePrefix(raw);
		String next = had ? stripped : prefix + stripped;
		int bodyRelative = Math.max(0, this.cursor - begin - stripLinePrefixLength(raw));
		int newPrefix = had ? 0 : prefix.length();
		int newCursor = atEnd ? begin + next.length() : begin + newPrefix + Math.min(bodyRelative, stripped.length());
		this.replace(begin, end, next, newCursor, newCursor);
	}

	void insertDividerRule() {
		int begin = lineBegin(this.value, this.cursor);
		int end = lineEnd(this.value, begin);
		String raw = this.value.substring(begin, end);
		if (raw.isEmpty()) {
			boolean hasNewline = end < this.value.length() && this.value.charAt(end) == '\n';
			String insert = hasNewline ? "---" : "---\n";
			this.replace(begin, end, insert, begin + 3, begin + 3);
			return;
		}
		if (end < this.value.length() && this.value.charAt(end) == '\n') {
			this.replace(end, end, "\n---", end + 4, end + 4);
		} else {
			this.replace(end, end, "\n---\n", end + 4, end + 4);
		}
	}

	@Override
	public void setFocused(boolean focused) {
		super.setFocused(focused);
		if (focused) {
			this.focusedTime = Util.getMillis();
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!this.visible || !this.isFocused()) {
			return false;
		}
		this.selecting = event.hasShiftDown();
		if (event.isSelectAll()) {
			this.selectCursor = 0;
			this.cursor = this.value.length();
			this.ensureCursorVisible();
			return true;
		}
		if (event.isCopy()) {
			Minecraft.getInstance().keyboardHandler.setClipboard(this.getSelectedText());
			return true;
		}
		if (event.isPaste()) {
			this.insertText(Minecraft.getInstance().keyboardHandler.getClipboard());
			return true;
		}
		if (event.isCut()) {
			Minecraft.getInstance().keyboardHandler.setClipboard(this.getSelectedText());
			this.insertText("");
			return true;
		}
		if (event.isConfirmation()) {
			this.insertText("\n");
			return true;
		}
		switch (event.key()) {
			case InputConstants.KEY_BACKSPACE -> {
				if (event.hasControlDownWithQuirk()) {
					this.deleteTo(this.previousWord().start);
				} else {
					this.deleteBy(-1);
				}
				return true;
			}
			case InputConstants.KEY_DELETE -> {
				if (event.hasControlDownWithQuirk()) {
					this.deleteTo(this.nextWord().start);
				} else {
					this.deleteBy(1);
				}
				return true;
			}
			case InputConstants.KEY_RIGHT -> {
				if (event.hasControlDownWithQuirk()) {
					this.seekCursor(this.nextWord().start);
				} else {
					this.seekCursor(this.cursor + 1);
				}
				return true;
			}
			case InputConstants.KEY_LEFT -> {
				if (event.hasControlDownWithQuirk()) {
					this.seekCursor(this.previousWord().start);
				} else {
					this.seekCursor(this.cursor - 1);
				}
				return true;
			}
			case InputConstants.KEY_DOWN -> {
				if (!event.hasControlDownWithQuirk()) {
					this.seekCursorLine(1);
				}
				return true;
			}
			case InputConstants.KEY_UP -> {
				if (!event.hasControlDownWithQuirk()) {
					this.seekCursorLine(-1);
				}
				return true;
			}
			case InputConstants.KEY_PAGEUP -> {
				this.seekCursor(0);
				return true;
			}
			case InputConstants.KEY_PAGEDOWN -> {
				this.seekCursor(this.value.length());
				return true;
			}
			case InputConstants.KEY_HOME -> {
				if (event.hasControlDownWithQuirk()) {
					this.seekCursor(0);
				} else {
					this.seekCursor(this.lineAt(this.lineIndexAtCursor()).beginIndex);
				}
				return true;
			}
			case InputConstants.KEY_END -> {
				if (event.hasControlDownWithQuirk()) {
					this.seekCursor(this.value.length());
				} else {
					this.seekCursor(this.lineAt(this.lineIndexAtCursor()).endIndex);
				}
				return true;
			}
			default -> {
				return false;
			}
		}
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (this.visible && this.isFocused() && event.isAllowedChatCharacter()) {
			this.insertText(event.codepointAsString());
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (!this.visible || !this.active || event.button() != 0) {
			return false;
		}
		int mouseX = Mth.floor(event.x());
		int mouseY = Mth.floor(event.y());
		if (!this.isMouseOver(event.x(), event.y())) {
			return false;
		}
		this.setFocused(true);
		if (this.maxScroll() > 0 && (NoticePaperGui.overTrack(mouseX, mouseY, this.trackX(), this.getY(), this.getHeight())
				|| NoticePaperGui.overThumb(mouseX, mouseY, this.trackX(), this.getY(), this.getHeight(), this.scroll, this.maxScroll(), this.contentHeight()))) {
			this.draggingBar = true;
			this.scroll = NoticePaperGui.scrollFromThumb(mouseY, this.getY(), this.getHeight(), this.contentHeight(), this.maxScroll());
			this.clampScroll();
			return true;
		}
		this.selecting = event.hasShiftDown();
		if (doubled) {
			this.selectWordAtCursor();
		} else {
			this.seekCursorToPoint(event.x(), event.y());
			this.draggingText = true;
		}
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (this.draggingBar) {
			this.scroll = NoticePaperGui.scrollFromThumb(
					Mth.floor(event.y()), this.getY(), this.getHeight(), this.contentHeight(), this.maxScroll());
			this.clampScroll();
			return true;
		}
		if (this.draggingText && event.button() == 0) {
			this.selecting = true;
			this.seekCursorToPoint(event.x(), event.y());
			this.selecting = event.hasShiftDown();
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		boolean handled = this.draggingBar || this.draggingText;
		this.draggingBar = false;
		this.draggingText = false;
		return handled;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!this.visible || !this.isMouseOver(mouseX, mouseY) || this.maxScroll() <= 0) {
			return false;
		}
		this.scroll -= (int) Math.signum(scrollY) * WHEEL;
		this.clampScroll();
		return true;
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		int contentLeft = this.getX();
		int contentTop = this.getY();
		int textWidth = this.textWidth();
		int viewHeight = this.getHeight();
		this.clampScroll();
		graphics.enableScissor(contentLeft, contentTop, contentLeft + textWidth, contentTop + viewHeight);
		if (this.value.isEmpty() && !this.isFocused()) {
			graphics.drawString(this.font, this.placeholder, contentLeft, contentTop, NoticePaperGui.MUTED, false);
		} else {
			int selBegin = this.selectionBegin();
			int selEnd = this.selectionEnd();
			boolean blink = this.isFocused() && (Util.getMillis() - this.focusedTime) / 300L % 2L == 0L;
			int caretLine = this.lineIndexAtCursor();
			boolean caretDrawn = false;
			for (int i = 0; i < this.lines.size(); i++) {
				EditLine line = this.lines.get(i);
				int drawY = contentTop + line.y - this.scroll;
				if (drawY + line.height < contentTop || drawY > contentTop + viewHeight) {
					continue;
				}
				if (line.kind == LineKind.DIVIDER) {
					NoticePaperGui.drawDivider(graphics, contentLeft, drawY + 5, textWidth);
					boolean showSource = this.cursorOverlaps(line) || this.selectionOverlaps(line, selBegin, selEnd);
					if (showSource && line.beginIndex < line.endIndex) {
						int textX = contentLeft + line.textX;
						int tw = this.measureRange(line, line.beginIndex, line.endIndex);
						graphics.fill(textX - 1, drawY, textX + tw + 1, drawY + 10, DIVIDER_FILL);
						graphics.drawString(this.font, line.rendered, textX, drawY, NoticePaperGui.TEXT, false);
					}
				} else if (line.kind == LineKind.BULLET) {
					graphics.fill(contentLeft + 1, drawY + 4, contentLeft + 3, drawY + 6, NoticePaperGui.TEXT);
					graphics.drawString(this.font, line.rendered, contentLeft + line.textX, drawY, NoticePaperGui.TEXT, false);
				} else {
					graphics.drawString(this.font, line.rendered, contentLeft + line.textX, drawY, NoticePaperGui.TEXT, false);
				}
				if (this.hasSelection()) {
					int from = Math.max(selBegin, line.beginIndex);
					int to = Math.min(selEnd, line.endIndex);
					if (from < to || (from == to && selBegin < selEnd && line.beginIndex == line.endIndex && selBegin <= line.beginIndex && selEnd >= line.endIndex)) {
						int x0 = contentLeft + line.textX + this.measureRange(line, line.beginIndex, from);
						int x1 = contentLeft + line.textX + this.measureRange(line, line.beginIndex, to);
						if (x1 <= x0) {
							x1 = x0 + 1;
						}
						graphics.textHighlight(x0, drawY, x1, drawY + Math.min(line.height, 10), true);
					}
				}
				if (blink && !caretDrawn && i == caretLine) {
					int caretX = contentLeft + line.textX + this.measureRange(line, line.beginIndex, this.cursor);
					graphics.fill(caretX, drawY - 1, caretX + 1, drawY + 10, NoticePaperGui.CARET);
					caretDrawn = true;
				}
			}
		}
		graphics.disableScissor();
		int max = this.maxScroll();
		if (max > 0) {
			boolean hot = this.draggingBar || NoticePaperGui.overThumb(
					mouseX, mouseY, this.trackX(), this.getY(), this.getHeight(), this.scroll, max, this.contentHeight());
			NoticePaperGui.drawScrollbar(
					graphics, this.trackX(), this.getY(), this.getHeight(), this.scroll, max, this.contentHeight(), hot);
		}
		if (this.isHovered() && mouseX < this.trackX()) {
			graphics.requestCursor(CursorTypes.IBEAM);
		}
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, Component.translatable("gui.narrate.editBox", this.getMessage(), this.value));
	}

	private void deleteBy(int delta) {
		if (!this.hasSelection()) {
			this.selectCursor = Mth.clamp(this.cursor + delta, 0, this.value.length());
		}
		this.insertText("");
	}

	private void deleteTo(int index) {
		if (!this.hasSelection()) {
			this.selectCursor = Mth.clamp(index, 0, this.value.length());
		}
		this.insertText("");
	}

	private void selectWordAtCursor() {
		WordSpan word = this.previousWord();
		this.selecting = false;
		this.seekCursor(word.start);
		this.selecting = true;
		this.seekCursor(word.end);
		this.selecting = false;
	}

	private void seekCursorLine(int delta) {
		if (delta == 0 || this.lines.isEmpty()) {
			return;
		}
		int index = Mth.clamp(this.lineIndexAtCursor() + delta, 0, this.lines.size() - 1);
		EditLine current = this.lineAt(this.lineIndexAtCursor());
		int pixelX = current.textX + this.measureRange(current, current.beginIndex, this.cursor);
		EditLine target = this.lines.get(index);
		this.seekCursor(this.indexAt(target, pixelX - target.textX));
	}

	private void seekCursorToPoint(double mouseX, double mouseY) {
		if (this.lines.isEmpty()) {
			this.seekCursor(0);
			return;
		}
		int relY = Mth.floor(mouseY) - this.getY() + this.scroll;
		EditLine line = this.lineAtY(relY);
		int relX = Mth.floor(mouseX) - this.getX() - line.textX;
		this.seekCursor(this.indexAt(line, relX));
	}

	private void replace(int begin, int end, String insert, int newCursor, int newSelect) {
		int from = Mth.clamp(Math.min(begin, end), 0, this.value.length());
		int to = Mth.clamp(Math.max(begin, end), 0, this.value.length());
		String filtered = sanitize(insert);
		int allowed = this.characterLimit - (this.value.length() - (to - from));
		if (allowed < 0) {
			allowed = 0;
		}
		filtered = truncate(filtered, allowed);
		this.value = this.value.substring(0, from) + filtered + this.value.substring(to);
		if (newCursor < 0) {
			this.cursor = from + filtered.length();
			this.selectCursor = this.cursor;
		} else {
			this.cursor = Mth.clamp(newCursor, 0, this.value.length());
			this.selectCursor = Mth.clamp(newSelect < 0 ? this.cursor : newSelect, 0, this.value.length());
		}
		this.selecting = false;
		this.onValueChange();
	}

	private void onValueChange() {
		this.reflow();
		this.valueListener.accept(this.value);
		this.ensureCursorVisible();
	}

	private void reflow() {
		List<EditLine> next = new ArrayList<>();
		int length = this.value.length();
		this.styles = new Style[length];
		int textWidth = Math.max(8, this.textWidth());
		int y = 0;
		if (length == 0) {
			next.add(new EditLine(0, 0, y, 11, 0, 0, LineKind.NORMAL, FormattedCharSequence.EMPTY));
			this.lines = List.copyOf(next);
			this.clampScroll();
			return;
		}
		int paraStart = 0;
		while (paraStart <= length) {
			int newline = this.value.indexOf('\n', paraStart);
			int paraEnd = newline < 0 ? length : newline;
			y = this.layoutParagraph(next, paraStart, paraEnd, y, textWidth);
			if (newline < 0) {
				break;
			}
			paraStart = newline + 1;
			if (paraStart == length) {
				next.add(new EditLine(length, length, y, 11, 0, 0, LineKind.NORMAL, FormattedCharSequence.EMPTY));
				break;
			}
		}
		this.lines = List.copyOf(next);
		this.clampScroll();
	}

	private int layoutParagraph(List<EditLine> next, int paraStart, int paraEnd, int startY, int textWidth) {
		String para = this.value.substring(paraStart, paraEnd);
		int paraLen = paraEnd - paraStart;
		int y = startY;
		if ("---".equals(para.trim())) {
			Style marker = STYLE_MARKER;
			for (int i = 0; i < paraLen; i++) {
				this.styles[paraStart + i] = marker;
			}
			int lineWidth = this.measureRaw(paraStart, paraEnd);
			int textX = Math.max(0, (textWidth - lineWidth) / 2);
			next.add(new EditLine(paraStart, paraEnd, y, 11, 0, textX, LineKind.DIVIDER, this.sequence(paraStart, paraEnd)));
			return y + 11;
		}
		boolean heading = para.startsWith("# ");
		boolean center = para.startsWith(">> ");
		boolean bullet = para.startsWith("- ");
		int prefix = heading ? 2 : center ? 3 : bullet ? 2 : 0;
		Style bodyStyle = heading ? STYLE_HEADING : STYLE_TEXT;
		for (int i = 0; i < paraLen; i++) {
			this.styles[paraStart + i] = i < prefix ? STYLE_MARKER : bodyStyle;
		}
		this.applyInlineStyles(para, paraStart, prefix);
		int indent = bullet ? 8 : 0;
		int wrapWidth = Math.max(8, textWidth - indent);
		LineKind firstKind = heading ? LineKind.HEADING : center ? LineKind.CENTER : bullet ? LineKind.BULLET : LineKind.NORMAL;
		if (paraLen == 0) {
			next.add(new EditLine(paraStart, paraEnd, y, 11, 0, indent, firstKind, FormattedCharSequence.EMPTY));
			return y + 11;
		}
		boolean first = true;
		int index = paraStart;
		while (index < paraEnd) {
			int wrapEnd = this.findWrapEnd(index, paraEnd, wrapWidth);
			int extraTop = heading && first ? 3 : 0;
			int height = heading ? 13 : 11;
			y += extraTop;
			int lineWidth = this.measureRaw(index, wrapEnd);
			int textX = indent;
			if (center) {
				if (first && index == paraStart && wrapEnd > paraStart + 3) {
					int prefixWidth = this.measureRaw(paraStart, paraStart + 3);
					int bodyWidth = this.measureRaw(paraStart + 3, wrapEnd);
					int bodyStartX = Math.max(prefixWidth, (textWidth - bodyWidth) / 2);
					textX = bodyStartX - prefixWidth;
				} else {
					textX = Math.max(0, (textWidth - lineWidth) / 2);
				}
			}
			LineKind kind = first ? firstKind : bullet ? LineKind.BULLET_CONT : firstKind == LineKind.HEADING ? LineKind.HEADING : firstKind == LineKind.CENTER ? LineKind.CENTER : LineKind.NORMAL;
			next.add(new EditLine(index, wrapEnd, y, height, extraTop, textX, kind, this.sequence(index, wrapEnd)));
			y += height;
			index = wrapEnd;
			first = false;
		}
		return y;
	}

	private void applyInlineStyles(String para, int paraStart, int prefix) {
		for (NoticeTextFormatter.InlineRun run : NoticeTextFormatter.scanInlineRuns(para, prefix)) {
			switch (run.kind()) {
				case MARKER -> {
					for (int i = run.start(); i < run.end(); i++) {
						this.styles[paraStart + i] = STYLE_MARKER;
					}
				}
				case BOLD -> {
					for (int i = run.start(); i < run.end(); i++) {
						this.styles[paraStart + i] = this.styles[paraStart + i].withBold(true);
					}
				}
				case RED -> {
					for (int i = run.start(); i < run.end(); i++) {
						this.styles[paraStart + i] = STYLE_RED;
					}
				}
				case TEXT -> {
				}
			}
		}
	}

	private int findWrapEnd(int start, int paraEnd, int wrapWidth) {
		int width = 0;
		int lastSpace = -1;
		int index = start;
		while (index < paraEnd) {
			int charWidth = this.charWidth(index);
			if (width > 0 && width + charWidth > wrapWidth) {
				if (lastSpace >= start) {
					return lastSpace + 1;
				}
				return index;
			}
			if (this.value.charAt(index) == ' ') {
				lastSpace = index;
			}
			width += charWidth;
			index++;
		}
		return paraEnd;
	}

	private void ensureCursorVisible() {
		if (this.lines.isEmpty()) {
			this.scroll = 0;
			return;
		}
		EditLine line = this.lineAt(this.lineIndexAtCursor());
		int viewHeight = this.getHeight();
		if (line.y < this.scroll) {
			this.scroll = line.y;
		} else if (line.y + line.height > this.scroll + viewHeight) {
			this.scroll = line.y + line.height - viewHeight;
		}
		this.clampScroll();
	}

	private void clampScroll() {
		this.scroll = Mth.clamp(this.scroll, 0, this.maxScroll());
	}

	private int contentHeight() {
		if (this.lines.isEmpty()) {
			return 0;
		}
		EditLine last = this.lines.get(this.lines.size() - 1);
		return last.y + last.height;
	}

	private int maxScroll() {
		return Math.max(0, this.contentHeight() - this.getHeight());
	}

	private int textWidth() {
		return Math.max(8, this.getWidth());
	}

	private int trackX() {
		return this.trackX;
	}

	@Override
	public boolean isMouseOver(double mouseX, double mouseY) {
		if (!this.visible) {
			return false;
		}
		int right = Math.max(this.getX() + this.getWidth(), this.trackX() + TRACK_W);
		return mouseX >= this.getX() && mouseX < right && mouseY >= this.getY() && mouseY < this.getY() + this.getHeight();
	}

	private int selectionBegin() {
		return Math.min(this.cursor, this.selectCursor);
	}

	private int selectionEnd() {
		return Math.max(this.cursor, this.selectCursor);
	}

	private boolean cursorOverlaps(EditLine line) {
		return this.cursor >= line.beginIndex && this.cursor <= line.endIndex;
	}

	private boolean selectionOverlaps(EditLine line, int selBegin, int selEnd) {
		return this.hasSelection() && selBegin < line.endIndex && selEnd > line.beginIndex
				|| this.hasSelection() && line.beginIndex == line.endIndex && selBegin <= line.beginIndex && selEnd >= line.endIndex;
	}

	private int lineIndexAtCursor() {
		if (this.lines.isEmpty()) {
			return 0;
		}
		int found = this.lines.size() - 1;
		for (int i = 0; i < this.lines.size(); i++) {
			EditLine line = this.lines.get(i);
			if (this.cursor < line.beginIndex || this.cursor > line.endIndex) {
				continue;
			}
			if (this.cursor == line.endIndex && i + 1 < this.lines.size() && this.lines.get(i + 1).beginIndex == this.cursor) {
				continue;
			}
			return i;
		}
		return found;
	}

	private EditLine lineAt(int index) {
		return this.lines.get(Mth.clamp(index, 0, this.lines.size() - 1));
	}

	private EditLine lineAtY(int relY) {
		EditLine first = this.lines.get(0);
		if (relY < first.y) {
			return first;
		}
		for (EditLine line : this.lines) {
			if (relY < line.y + line.height) {
				return line;
			}
		}
		return this.lines.get(this.lines.size() - 1);
	}

	private int indexAt(EditLine line, int relX) {
		if (relX <= 0 || line.beginIndex == line.endIndex) {
			return line.beginIndex;
		}
		int x = 0;
		for (int i = line.beginIndex; i < line.endIndex; i++) {
			int width = this.charWidth(i);
			if (relX < x + (width + 1) / 2) {
				return i;
			}
			x += width;
		}
		return line.endIndex;
	}

	private int measureRange(EditLine line, int from, int to) {
		int begin = Mth.clamp(from, line.beginIndex, line.endIndex);
		int end = Mth.clamp(to, line.beginIndex, line.endIndex);
		if (end <= begin) {
			return 0;
		}
		return this.measureRaw(begin, end);
	}

	private int measureRaw(int from, int to) {
		if (to <= from) {
			return 0;
		}
		return this.font.width(this.sequence(from, to));
	}

	private int charWidth(int index) {
		if (index < 0 || index >= this.value.length() || this.value.charAt(index) == '\n') {
			return 0;
		}
		return this.measureRaw(index, index + 1);
	}

	private FormattedCharSequence sequence(int from, int to) {
		if (to <= from) {
			return FormattedCharSequence.EMPTY;
		}
		MutableComponent root = Component.empty();
		int index = from;
		while (index < to) {
			Style style = this.styleAt(index);
			int end = index + 1;
			while (end < to && this.styleAt(end).equals(style)) {
				end++;
			}
			root.append(Component.literal(this.value.substring(index, end)).withStyle(style));
			index = end;
		}
		return root.getVisualOrderText();
	}

	private Style styleAt(int index) {
		if (index < 0 || index >= this.styles.length || this.styles[index] == null) {
			return STYLE_TEXT;
		}
		return this.styles[index];
	}

	private WordSpan previousWord() {
		if (this.value.isEmpty()) {
			return new WordSpan(0, 0);
		}
		int index = Mth.clamp(this.cursor, 0, this.value.length() - 1);
		while (index > 0 && Character.isWhitespace(this.value.charAt(index - 1))) {
			index--;
		}
		while (index > 0 && !Character.isWhitespace(this.value.charAt(index - 1))) {
			index--;
		}
		return new WordSpan(index, wordEnd(this.value, index));
	}

	private WordSpan nextWord() {
		if (this.value.isEmpty()) {
			return new WordSpan(0, 0);
		}
		int index = Mth.clamp(this.cursor, 0, this.value.length() - 1);
		while (index < this.value.length() && !Character.isWhitespace(this.value.charAt(index))) {
			index++;
		}
		while (index < this.value.length() && Character.isWhitespace(this.value.charAt(index))) {
			index++;
		}
		return new WordSpan(index, wordEnd(this.value, index));
	}

	private static int wordEnd(String value, int start) {
		int index = start;
		while (index < value.length() && !Character.isWhitespace(value.charAt(index))) {
			index++;
		}
		return index;
	}

	private static int lineBegin(String value, int cursor) {
		if (cursor <= 0) {
			return 0;
		}
		return value.lastIndexOf('\n', cursor - 1) + 1;
	}

	private static int lineEnd(String value, int begin) {
		int newline = value.indexOf('\n', begin);
		return newline < 0 ? value.length() : newline;
	}

	private static String stripLinePrefix(String line) {
		if (line.startsWith("# ") || line.startsWith("- ")) {
			return line.substring(2);
		}
		if (line.startsWith(">> ")) {
			return line.substring(3);
		}
		return line;
	}

	private static int stripLinePrefixLength(String line) {
		if (line.startsWith("# ") || line.startsWith("- ")) {
			return 2;
		}
		if (line.startsWith(">> ")) {
			return 3;
		}
		return 0;
	}

	private static String sanitize(String raw) {
		if (raw == null || raw.isEmpty()) {
			return "";
		}
		String text = raw.replace("\r\n", "\n").replace('\r', '\n').replace('§', ' ');
		return StringUtil.filterText(text, true);
	}

	private static String truncate(String text, int limit) {
		if (limit <= 0) {
			return "";
		}
		return StringUtil.truncateStringIfNecessary(text, limit, false);
	}

	private enum LineKind {
		NORMAL,
		HEADING,
		CENTER,
		BULLET,
		BULLET_CONT,
		DIVIDER
	}

	private record EditLine(
			int beginIndex,
			int endIndex,
			int y,
			int height,
			int extraTop,
			int textX,
			LineKind kind,
			FormattedCharSequence rendered
	) {
	}

	private record WordSpan(int start, int end) {
	}
}
