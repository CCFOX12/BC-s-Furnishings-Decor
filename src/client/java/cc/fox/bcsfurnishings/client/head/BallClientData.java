package cc.fox.bcsfurnishings.client.head;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.item.ItemStackRenderState;

public final class BallClientData {
	public static final RenderStateDataKey<ItemStackRenderState> HEAD_BALL_STATE = RenderStateDataKey.create(() -> "bcs_furnishings:head_ball_state");
	/** Cosmetic head slot sits on the crown; helmet slot covers the head. */
	public static final RenderStateDataKey<Boolean> SIT_ON_CROWN = RenderStateDataKey.create(() -> "bcs_furnishings:ball_sit_on_crown");
	/** Match vanilla CustomHeadLayer skull scale. Geo origin is the skull floor. */
	public static final float HAT_SCALE = 1.1875F;

	private BallClientData() {
	}
}
