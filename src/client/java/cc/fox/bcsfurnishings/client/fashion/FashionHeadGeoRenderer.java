package cc.fox.bcsfurnishings.client.fashion;

import cc.fox.bcsfurnishings.fashion.FashionModelItem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

/**
 * Shared 3D headdress pass for player cosmetic head, player statues (world + GUI),
 * and vanilla armor stands. {@link #adjustRenderPose} matches GeoArmorRenderer:
 * {@code translate(0, 24/16, 0)} then {@code scale(-1, -1, 1)}, without the
 * GeoObject default {@code (0.5, 0.51, 0.5)}.
 *
 * <p>{@code bone2} pivot {@code [0, 24, 0]} lands on {@code HumanoidModel.head}
 * origin; Y=32 maps to {@code y=-0.5}; −Z stays −Z (face) and +Z stays +Z (pom-pom).
 */
public class FashionHeadGeoRenderer extends GeoObjectRenderer<FashionModelItem, Void, GeoRenderState> {
	private static final Map<FashionModelItem, FashionHeadGeoRenderer> RENDERERS = new IdentityHashMap<>();
	private int overlay = OverlayTexture.NO_OVERLAY;

	private FashionHeadGeoRenderer(FashionModelItem item) {
		super(new FashionModelGeoModel<>(item));
	}

	public static FashionHeadGeoRenderer of(FashionModelItem item) {
		return RENDERERS.computeIfAbsent(item, FashionHeadGeoRenderer::new);
	}

	@Override
	public RenderType getRenderType(GeoRenderState renderState, Identifier texture) {
		return RenderTypes.entityCutoutNoCull(texture);
	}

	@Override
	public int getPackedOverlay(FashionModelItem animatable, @Nullable Void relatedObject, float u, float partialTick) {
		return this.overlay;
	}

	@Override
	public void adjustRenderPose(RenderPassInfo<GeoRenderState> renderPassInfo) {
		renderPassInfo.poseStack().translate(0.0F, 24.0F / 16.0F, 0.0F);
		renderPassInfo.poseStack().scale(-1.0F, -1.0F, 1.0F);
	}

	public static void render(
			FashionModelItem item,
			PoseStack poseStack,
			SubmitNodeCollector collector,
			int packedLight,
			int packedOverlay
	) {
		FashionHeadGeoRenderer renderer = of(item);
		renderer.overlay = packedOverlay;
		poseStack.pushPose();
		try {
			renderer.performRenderPass(
					item,
					null,
					poseStack,
					collector,
					cameraState(),
					packedLight,
					0
			);
		} finally {
			poseStack.popPose();
			renderer.overlay = OverlayTexture.NO_OVERLAY;
		}
	}

	/**
	 * GeckoLib 5.4.5 stores {@code CameraRenderState} on {@code RenderPassInfo}
	 * but {@code performRenderPass}/{@code submitRenderTasks} never dereference it,
	 * so {@code null} is NPE-safe (statue GUI). Pass the level camera when present.
	 */
	private static @Nullable CameraRenderState cameraState() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.gameRenderer == null) {
			return null;
		}
		LevelRenderState level = minecraft.gameRenderer.getLevelRenderState();
		return level == null ? null : level.cameraRenderState;
	}
}
