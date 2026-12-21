package cc.fox.bcsfurnishings.client.notice;

import cc.fox.bcsfurnishings.client.mixin.MultiLineEditBoxAccessor;
import cc.fox.bcsfurnishings.notice.NoticeContent;
import cc.fox.bcsfurnishings.notice.SaveNoticeDraftPayload;
import cc.fox.bcsfurnishings.notice.SealNoticePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Whence;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import org.jspecify.annotations.Nullable;

public class NoticeEditScreen extends Screen {
	private static final int TITLE_WELL = 16;
	private static final int TOOLBAR = 14;

	private final InteractionHand hand;
	private final int slot;
	private final String initialTitle;
	private final String initialBody;
	private EditBox titleBox;
	private MultiLineEditBox bodyBox;
	private Button saveDraft;
	private Button seal;
	private Button confirmSeal;
	private Button cancelSeal;
	private InkToolButton previewButton;
	private boolean sealed;
	private boolean preview;
	private boolean confirmingSeal;
	private int cardTop;
	private int cardHeight;
	private int innerLeft;
	private int innerWidth;
	private int titleY;
	private int bodyY;
	private int bodyH;
	private final NoticeScrollPane previewPane = new NoticeScrollPane();

	public NoticeEditScreen(InteractionHand hand, int slot, String initialTitle, String initialBody) {
		super(Component.translatable("block.bcs_furnishings.notice_paper"));
		this.hand = hand;
		this.slot = slot;
		this.initialTitle = initialTitle == null ? "" : initialTitle;
		this.initialBody = initialBody == null ? "" : initialBody;
	}

	@Override
	protected void init() {
		String title = this.titleBox != null ? this.titleBox.getValue() : this.initialTitle;
		String body = this.bodyBox != null ? this.bodyBox.getValue() : this.initialBody;
		this.cardHeight = NoticePaperGui.cardHeight(this.height);
		this.cardTop = NoticePaperGui.top(this.height, this.cardHeight);
		int left = NoticePaperGui.left(this.width);
		this.innerLeft = left + NoticePaperGui.INSET;
		this.innerWidth = NoticePaperGui.CARD_WIDTH - NoticePaperGui.INSET * 2;
		this.titleY = this.cardTop + 10;
		int toolbarY = this.titleY + TITLE_WELL + 4;
		this.bodyY = toolbarY + TOOLBAR + 4;
		this.bodyH = Math.max(32, this.cardTop + this.cardHeight - 12 - this.bodyY);
		int footerY = this.cardTop + this.cardHeight + 6;

		this.titleBox = new EditBox(
				this.font,
				this.innerLeft + 3,
				this.titleY + 3,
				this.innerWidth - 44,
				10,
				Component.translatable("gui.bcs_furnishings.notice_paper.title")
		);
		this.titleBox.setMaxLength(NoticeContent.MAX_TITLE);
		this.titleBox.setHint(Component.translatable("gui.bcs_furnishings.notice_paper.title_hint"));
		this.titleBox.setValue(title);
		this.titleBox.setBordered(false);
		this.titleBox.setTextColor(NoticePaperGui.TEXT);
		this.titleBox.setTextShadow(false);
		this.titleBox.setResponder(value -> this.refreshSeal());
		this.addRenderableWidget(this.titleBox);

		int toolX = this.innerLeft;
		toolX = this.addTool(toolX, toolbarY, 18, "gui.bcs_furnishings.notice_paper.tool.heading", this::toggleHeading);
		toolX = this.addTool(toolX, toolbarY, 18, "gui.bcs_furnishings.notice_paper.tool.center", this::toggleCenter);
		toolX = this.addTool(toolX, toolbarY, 18, "gui.bcs_furnishings.notice_paper.tool.list", this::toggleList);
		toolX = this.addTool(toolX, toolbarY, 18, "gui.bcs_furnishings.notice_paper.tool.rule", this::insertRule);
		toolX = this.addTool(toolX, toolbarY, 18, "gui.bcs_furnishings.notice_paper.tool.bold", this::insertBold);
		toolX = this.addTool(toolX, toolbarY, 18, "gui.bcs_furnishings.notice_paper.tool.red", this::insertRed);
		this.previewButton = this.addRenderableWidget(new InkToolButton(
				toolX,
				toolbarY,
				36,
				TOOLBAR,
				Component.translatable(this.preview
						? "gui.bcs_furnishings.notice_paper.edit"
						: "gui.bcs_furnishings.notice_paper.preview"),
				this::togglePreview
		));
		this.previewButton.setTooltip(Tooltip.create(Component.translatable(
				this.preview
						? "gui.bcs_furnishings.notice_paper.edit.tip"
						: "gui.bcs_furnishings.notice_paper.preview.tip"
		)));

		this.bodyBox = MultiLineEditBox.builder()
				.setX(this.innerLeft + 3)
				.setY(this.bodyY + 3)
				.setPlaceholder(Component.translatable("gui.bcs_furnishings.notice_paper.body"))
				.setTextColor(NoticePaperGui.TEXT)
				.setTextShadow(false)
				.setShowBackground(false)
				.setShowDecorations(false)
				.build(
						this.font,
						this.innerWidth - 6,
						this.bodyH - 14,
						Component.translatable("gui.bcs_furnishings.notice_paper.body")
				);
		this.bodyBox.setCharacterLimit(NoticeContent.MAX_BODY);
		this.bodyBox.setValue(body);
		this.bodyBox.setValueListener(value -> this.refreshSeal());
		this.bodyBox.visible = !this.preview;
		this.addRenderableWidget(this.bodyBox);

		int gap = 8;
		int buttonW = (this.innerWidth - gap) / 2;
		this.saveDraft = this.addRenderableWidget(Button.builder(
						Component.translatable("gui.bcs_furnishings.notice_paper.save_draft"),
						button -> this.onClose()
				)
				.bounds(this.innerLeft, footerY, buttonW, 20)
				.build());
		this.seal = this.addRenderableWidget(Button.builder(
						Component.translatable("gui.bcs_furnishings.notice_paper.seal"),
						button -> this.beginSeal()
				)
				.bounds(this.innerLeft + buttonW + gap, footerY, buttonW, 20)
				.build());
		this.confirmSeal = this.addRenderableWidget(Button.builder(
						Component.translatable("gui.bcs_furnishings.notice_paper.seal_confirm"),
						button -> this.confirmSeal()
				)
				.bounds(this.innerLeft + buttonW + gap, footerY, buttonW, 20)
				.build());
		this.cancelSeal = this.addRenderableWidget(Button.builder(
						Component.translatable("gui.bcs_furnishings.notice_paper.seal_cancel"),
						button -> this.cancelSeal()
				)
				.bounds(this.innerLeft, footerY, buttonW, 20)
				.build());
		this.refreshFooter();
		this.refreshPreviewPane();
		this.setInitialFocus(this.titleBox);
		this.refreshSeal();
	}

	private int addTool(int x, int y, int width, String key, Runnable action) {
		InkToolButton button = this.addRenderableWidget(new InkToolButton(
				x, y, width, TOOLBAR, Component.translatable(key), action));
		button.setTooltip(Tooltip.create(Component.translatable(key + ".tip")));
		return x + width + 2;
	}

	private void refreshFooter() {
		boolean confirm = this.confirmingSeal;
		if (this.saveDraft != null) {
			this.saveDraft.visible = !confirm;
		}
		if (this.seal != null) {
			this.seal.visible = !confirm;
		}
		if (this.confirmSeal != null) {
			this.confirmSeal.visible = confirm;
		}
		if (this.cancelSeal != null) {
			this.cancelSeal.visible = confirm;
		}
	}

	private void refreshSeal() {
		if (this.seal == null) {
			return;
		}
		this.seal.active = hasText(currentTitle()) || hasText(currentBody());
		this.refreshPreviewPane();
	}

	private void refreshPreviewPane() {
		int trackX = this.innerLeft + this.innerWidth - 4;
		int textWidth = Math.max(16, this.innerWidth - 10);
		this.previewPane.setBounds(this.innerLeft + 4, this.bodyY + 4, textWidth, Math.max(16, this.bodyH - 16), trackX);
		this.previewPane.setLines(NoticeTextFormatter.layout(this.font, currentBody(), textWidth));
	}

	private void togglePreview() {
		this.preview = !this.preview;
		if (this.bodyBox != null) {
			this.bodyBox.visible = !this.preview;
		}
		if (this.previewButton != null) {
			this.previewButton.setMessage(Component.translatable(this.preview
					? "gui.bcs_furnishings.notice_paper.edit"
					: "gui.bcs_furnishings.notice_paper.preview"));
			this.previewButton.setTooltip(Tooltip.create(Component.translatable(this.preview
					? "gui.bcs_furnishings.notice_paper.edit.tip"
					: "gui.bcs_furnishings.notice_paper.preview.tip")));
		}
		if (this.preview) {
			this.previewPane.scroll = 0;
			this.refreshPreviewPane();
		} else if (this.bodyBox != null) {
			this.setFocused(this.bodyBox);
		}
	}

	private void beginSeal() {
		if (this.seal == null || !this.seal.active) {
			return;
		}
		this.confirmingSeal = true;
		this.refreshFooter();
	}

	private void cancelSeal() {
		this.confirmingSeal = false;
		this.refreshFooter();
	}

	private void confirmSeal() {
		if (!hasText(currentTitle()) && !hasText(currentBody())) {
			return;
		}
		this.sealed = true;
		if (this.minecraft != null && this.minecraft.getConnection() != null) {
			ClientPlayNetworking.send(new SealNoticePayload(
					this.hand == InteractionHand.OFF_HAND,
					this.slot,
					currentTitle(),
					currentBody()
			));
		}
		this.onClose();
	}

	private void toggleHeading() {
		toggleLinePrefix("# ");
	}

	private void toggleCenter() {
		toggleLinePrefix(">> ");
	}

	private void toggleList() {
		toggleLinePrefix("- ");
	}

	private void insertRule() {
		insertAtCursor("\n---\n");
	}

	private void insertBold() {
		wrapOrInsert("**", "gui.bcs_furnishings.notice_paper.sample_bold");
	}

	private void insertRed() {
		wrapOrInsert("==", "gui.bcs_furnishings.notice_paper.sample_red");
	}

	private void wrapOrInsert(String mark, String sampleKey) {
		MultilineTextField field = textField();
		if (field == null) {
			return;
		}
		if (field.hasSelection()) {
			field.insertText(mark + field.getSelectedText() + mark);
		} else {
			field.insertText(mark + Component.translatable(sampleKey).getString() + mark);
		}
		this.refreshSeal();
	}

	private void insertAtCursor(String text) {
		MultilineTextField field = textField();
		if (field == null) {
			return;
		}
		field.insertText(text);
		this.refreshSeal();
	}

	private void toggleLinePrefix(String prefix) {
		MultilineTextField field = textField();
		if (field == null || this.bodyBox == null) {
			return;
		}
		String value = this.bodyBox.getValue();
		int cursor = field.cursor();
		int begin = value.lastIndexOf('\n', Math.max(0, cursor - 1)) + 1;
		if (cursor <= 0) {
			begin = 0;
		}
		int newline = value.indexOf('\n', begin);
		int end = newline < 0 ? value.length() : newline;
		String raw = value.substring(begin, end);
		boolean had = raw.startsWith(prefix);
		String stripped = stripLinePrefix(raw);
		String next = had ? stripped : prefix + stripped;
		this.bodyBox.setValue(value.substring(0, begin) + next + value.substring(end));
		field.seekCursor(Whence.ABSOLUTE, begin + next.length());
		this.refreshSeal();
	}

	private static String stripLinePrefix(String line) {
		if (line.startsWith("# ")) {
			return line.substring(2);
		}
		if (line.startsWith(">> ")) {
			return line.substring(3);
		}
		if (line.startsWith("- ")) {
			return line.substring(2);
		}
		return line;
	}

	private @Nullable MultilineTextField textField() {
		if (this.bodyBox == null) {
			return null;
		}
		return ((MultiLineEditBoxAccessor) this.bodyBox).bcsfurnishings$textField();
	}

	private String currentTitle() {
		return this.titleBox == null ? this.initialTitle : this.titleBox.getValue();
	}

	private String currentBody() {
		return this.bodyBox == null ? this.initialBody : this.bodyBox.getValue();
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
		boolean titleFocus = this.titleBox != null && this.titleBox.isFocused();
		graphics.fill(this.innerLeft, this.titleY, this.innerLeft + this.innerWidth, this.titleY + TITLE_WELL, 0x26A8844C);
		graphics.fill(
				this.innerLeft,
				this.titleY + TITLE_WELL - 1,
				this.innerLeft + this.innerWidth,
				this.titleY + TITLE_WELL,
				titleFocus ? 0xFF7A4B22 : 0x557A5530
		);
		boolean bodyFocus = this.bodyBox != null && this.bodyBox.isFocused() && !this.preview;
		graphics.fill(this.innerLeft, this.bodyY, this.innerLeft + this.innerWidth, this.bodyY + this.bodyH, 0x1CA8844C);
		drawRect(graphics, this.innerLeft, this.bodyY, this.innerWidth, this.bodyH, bodyFocus ? 0x997A4B22 : 0x447A5530);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		String titleCount = currentTitle().length() + "/" + NoticeContent.MAX_TITLE;
		graphics.drawString(
				this.font,
				titleCount,
				this.innerLeft + this.innerWidth - this.font.width(titleCount) - 3,
				this.titleY + 4,
				NoticePaperGui.COUNT,
				false
		);
		if (this.preview) {
			this.previewPane.render(graphics, this.font, mouseX, mouseY, true);
		}
		String bodyCount = currentBody().length() + "/" + NoticeContent.MAX_BODY;
		graphics.drawString(
				this.font,
				bodyCount,
				this.innerLeft + this.innerWidth - this.font.width(bodyCount) - 4,
				this.bodyY + this.bodyH - 11,
				NoticePaperGui.COUNT,
				false
		);
		if (this.confirmingSeal) {
			graphics.drawCenteredString(
					this.font,
					Component.translatable("gui.bcs_furnishings.notice_paper.seal_warning"),
					this.innerLeft + this.innerWidth / 2,
					this.cardTop + this.cardHeight - 12,
					NoticePaperGui.HEADING
			);
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.titleBox != null && this.titleBox.isFocused() && (event.isConfirmation() || event.isCycleFocus())) {
			if (this.bodyBox != null && !this.preview) {
				this.setFocused(this.bodyBox);
			}
			return true;
		}
		if (this.preview && this.previewPane.keyPressed(event)) {
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (this.preview && this.previewPane.mouseScrolled(mouseX, mouseY, scrollY)) {
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (this.preview && event.button() == 0 && this.previewPane.mouseClicked(event.x(), event.y())) {
			return true;
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (this.preview && this.previewPane.mouseDragged(event.y())) {
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		boolean handled = this.preview && this.previewPane.mouseReleased();
		return super.mouseReleased(event) || handled;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		if (!this.sealed && this.minecraft != null && this.minecraft.getConnection() != null) {
			ClientPlayNetworking.send(new SaveNoticeDraftPayload(
					this.hand == InteractionHand.OFF_HAND,
					this.slot,
					currentTitle(),
					currentBody()
			));
		}
		super.removed();
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}

	private static void drawRect(GuiGraphics graphics, int x, int y, int width, int height, int color) {
		graphics.fill(x, y, x + width, y + 1, color);
		graphics.fill(x, y + height - 1, x + width, y + height, color);
		graphics.fill(x, y, x + 1, y + height, color);
		graphics.fill(x + width - 1, y, x + width, y + height, color);
	}

	private static final class InkToolButton extends AbstractWidget {
		private final Runnable action;

		InkToolButton(int x, int y, int width, int height, Component message, Runnable action) {
			super(x, y, width, height, message);
			this.action = action;
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubled) {
			this.playDownSound(Minecraft.getInstance().getSoundManager());
			this.action.run();
		}

		@Override
		protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
			int bg = this.isHoveredOrFocused() ? 0x44A8844C : 0x1AA8844C;
			int border = this.isHoveredOrFocused() ? 0xFF7A4B22 : 0x885C3D24;
			graphics.fill(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight(), bg);
			drawRect(graphics, this.getX(), this.getY(), this.getWidth(), this.getHeight(), border);
			Font font = Minecraft.getInstance().font;
			graphics.drawCenteredString(
					font,
					this.getMessage(),
					this.getX() + this.getWidth() / 2,
					this.getY() + (this.getHeight() - 8) / 2,
					NoticePaperGui.TEXT
			);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			output.add(NarratedElementType.TITLE, this.getMessage());
		}
	}
}
