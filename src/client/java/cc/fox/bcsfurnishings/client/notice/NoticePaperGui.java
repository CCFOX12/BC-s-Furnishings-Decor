package cc.fox.bcsfurnishings.client.notice;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

final class NoticePaperGui {
	static final Identifier BACKGROUND = BcsFurnishings.id("textures/gui/notice_paper.png");
	static final int TEX = 256;
	static final int INSET = 16;
	static final int TEXT = 0xFF4C2C00;
	static final int MUTED = 0xFF7A5A30;

	private NoticePaperGui() {
	}

	static int left(int screenWidth) {
		return (screenWidth - TEX) / 2;
	}

	static int top(int screenHeight) {
		return (screenHeight - TEX) / 2;
	}

	static void blitBackground(GuiGraphics graphics, int left, int top) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, top, 0.0F, 0.0F, TEX, TEX, TEX, TEX);
	}
}
