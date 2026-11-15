package cc.fox.bcsfurnishings.client.notice;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.client.ShaderPacks;
import cc.fox.bcsfurnishings.notice.NoticePaperEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

public class NoticePaperEntityRenderer<R extends EntityRenderState & GeoRenderState>
		extends GeoEntityRenderer<NoticePaperEntity, R> {
	private static final DataTicket<BlockPos> HANG_POS = DataTicket.create("bcs_notice_hang", BlockPos.class);

	public NoticePaperEntityRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedBlockGeoModel<NoticePaperEntity>(BcsFurnishings.id("notice_paper"))
				.withAltAnimations(BcsFurnishings.id("doll_empty")));
	}

	@Override
	public void addRenderData(NoticePaperEntity animatable, Void relatedObject, R renderState, float partialTick) {
		renderState.addGeckolibData(HANG_POS, animatable.getPos());
	}

	@Override
	public RenderType getRenderType(R renderState, Identifier texture) {
		if (renderState.isInvisible) {
			return renderState.appearsGlowing() ? RenderTypes.outline(texture) : null;
		}
		return RenderTypes.entityCutoutNoCull(texture);
	}

	@Override
	public void preRenderPass(RenderPassInfo<R> renderPassInfo, SubmitNodeCollector renderTasks) {
		BlockPos hang = renderPassInfo.getOrDefaultGeckolibData(HANG_POS, BlockPos.ZERO);
		R state = renderPassInfo.renderState();
		renderPassInfo.poseStack().translate(
				hang.getX() - state.x + 0.5,
				hang.getY() - state.y,
				hang.getZ() - state.z + 0.5
		);
	}

	@Override
	public void submitRenderTasks(RenderPassInfo<R> renderPassInfo, OrderedSubmitNodeCollector renderTasks,
			@Nullable RenderType renderType) {
		super.submitRenderTasks(renderPassInfo, renderTasks, renderType);
		R state = renderPassInfo.renderState();
		if (!state.appearsGlowing() || renderType == null || renderType.isOutline()) {
			return;
		}
		if (ShaderPacks.shadowPass()) {
			return;
		}
		int packedLight = renderPassInfo.packedLight();
		int packedOverlay = renderPassInfo.packedOverlay();
		int renderColor = renderPassInfo.renderColor();
		Identifier texture = getTextureLocation(state);
		renderTasks.submitCustomGeometry(renderPassInfo.poseStack(), RenderTypes.outline(texture), (pose, vertexConsumer) -> {
			PoseStack poseStack = renderPassInfo.poseStack();
			poseStack.pushPose();
			poseStack.last().set(pose);
			renderPassInfo.renderPosed(() -> renderPassInfo.model().render(
					renderPassInfo, vertexConsumer, packedLight, packedOverlay, renderColor));
			poseStack.popPose();
		});
	}
}
