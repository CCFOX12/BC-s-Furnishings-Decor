package cc.fox.bcsfurnishings.client.doll;

import cc.fox.bcsfurnishings.BcsFurnishings;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class DollClientData {
	public static final RenderStateDataKey<ItemStackRenderState> HEAD_DOLL_STATE = RenderStateDataKey.create(() -> "bcs_furnishings:head_doll_state");
	public static final RenderStateDataKey<Boolean> HIDE_HEAD_DOLL = RenderStateDataKey.create(() -> "bcs_furnishings:hide_head_doll");
	public static final RenderStateDataKey<HeadDollTransform> HEAD_DOLL_TRANSFORM = RenderStateDataKey.create(() -> "bcs_furnishings:head_doll_transform");
	public static final float HEAD_SCALE = 0.625F;
	/** Head pivot is the neck; the 8px cube top is local Y=-0.5. Sit the geo feet on the crown. */
	public static final float HEAD_SIT_Y = -0.5F;
	public static final HeadDollTransform DEFAULT_TRANSFORM = new HeadDollTransform(HEAD_SCALE, 0.0F, HEAD_SIT_Y, 0.0F, 180.0F);

	/**
	 * Cosmetic-head pose applied in {@link DollHeadFeatureRenderer} after {@code translateToHead}.
	 * Offsets are in head-bone space (1.0 = 16 player-model pixels) <em>before</em> the Y180 / {@code (S,-S,-S)} scale.
	 */
	public record HeadDollTransform(
			float scale,
			float offsetX,
			float offsetY,
			float offsetZ,
			float yRotDeg
	) {
	}

	private DollClientData() {
	}

	/**
	 * Per-item cosmetic-head pose. Only {@code christmas_hat} and {@code odd_crown} diverge from
	 * {@link #DEFAULT_TRANSFORM}; every other doll keeps the original 0.625 / Y=-0.5 / Y180 matrix.
	 *
	 * <p>Pipeline after {@code translateToHead} (see {@code doll_item} {@code display.head} = identity scale 1,
	 * GeckoLib {@code translate(0.5, 0.51, 0.5)} cancelling vanilla {@code ItemTransform} {@code -0.5}):
	 * 1 BB pixel → 1/16 item-block → visual player-px = {@code bbPx * scale}.
	 * After Y180 then {@code scale(S,-S,-S)}, GeckoLib {@code constructCube} already negated Bedrock X:
	 * {@code headX = ox + S*(x_bb/16)}, {@code headZ = oz + S*(zPx/16)},
	 * {@code headY = oy - S*(yPx/16 + 0.01)}.
	 */
	public static HeadDollTransform headTransformFor(ItemStack stack) {
		if (stack.isEmpty()) {
			return DEFAULT_TRANSFORM;
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		if (!BcsFurnishings.MOD_ID.equals(id.getNamespace())) {
			return DEFAULT_TRANSFORM;
		}
		return switch (id.getPath()) {
			case "christmas_hat" -> CHRISTMAS_HAT_TRANSFORM;
			case "odd_crown" -> ODD_CROWN_TRANSFORM;
			default -> DEFAULT_TRANSFORM;
		};
	}

	/**
	 * Brim body X∈[-2.48375, 3.48375] (W=5.9675, cx=+0.50), Z∈[-2.63125, 3.33625] (D=5.9675, cz=+0.3525),
	 * minY=-0.71313. Target outer ≈9.75px (range 9.5–10) over an 8px head + 0.5px overlay.
	 * {@code S = 9.75 / 5.9675}. GeckoLib {@code constructCube} already negates Bedrock X, so
	 * {@code headX = ox + S*(x_bb/16)}; {@code ox = -S*(0.50/16)} cancels {@code cx=+0.50}.
	 * {@code oz = -S*(0.3525/16)}. Drop 1.5 player-px onto the hairline: {@code oy = HEAD_SIT_Y + 1.5/16}.
	 */
	private static final HeadDollTransform CHRISTMAS_HAT_TRANSFORM = new HeadDollTransform(
			9.75F / 5.9675F,
			-(9.75F / 5.9675F) * (0.50F / 16.0F),
			HEAD_SIT_Y + 1.5F / 16.0F,
			-(9.75F / 5.9675F) * (0.3525F / 16.0F),
			180.0F
	);

	/**
	 * Ring X,Z ∈[-4, 4] (W=8, centered), gems to Z=-4.5, Y∈[0, 4]. Target ring ≈9.4px (range 9.2–9.6)
	 * so it sits just outside the 9px overlay. {@code S = 9.4 / 8}. XZ already centered.
	 * Drop 2.0px from {@link #HEAD_SIT_Y} (1.25px more than the previous 0.75px) so the band bottom
	 * sits ~1.8px into the hairline: {@code oy = HEAD_SIT_Y + 2.0/16}.
	 * Y180 matches sitting dolls: geo −Z (front gems) maps to the player's face, not the back of the skull.
	 */
	private static final HeadDollTransform ODD_CROWN_TRANSFORM = new HeadDollTransform(
			9.4F / 8.0F,
			0.0F,
			HEAD_SIT_Y + 2.0F / 16.0F,
			0.0F,
			180.0F
	);
}
