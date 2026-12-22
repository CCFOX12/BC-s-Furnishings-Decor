package cc.fox.bcsfurnishings.client.statue;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

public record StatueGuiPreviewState(
		PlayerStatueRenderState statueState,
		PlayerStatueBlockRenderer renderer,
		float yawDeg,
		float pitchDeg,
		int x0,
		int y0,
		int x1,
		int y1,
		float scale,
		Matrix3x2f pose,
		@Nullable ScreenRectangle scissorArea,
		@Nullable ScreenRectangle bounds
) implements PictureInPictureRenderState {
	public StatueGuiPreviewState(
			PlayerStatueRenderState statueState,
			PlayerStatueBlockRenderer renderer,
			float yawDeg,
			float pitchDeg,
			int x0,
			int y0,
			int x1,
			int y1,
			float scale,
			Matrix3x2f pose,
			@Nullable ScreenRectangle scissorArea
	) {
		this(
				statueState,
				renderer,
				yawDeg,
				pitchDeg,
				x0,
				y0,
				x1,
				y1,
				scale,
				pose,
				scissorArea,
				PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea)
		);
	}
}
