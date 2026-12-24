package cc.fox.bcsfurnishings.client.fashion;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.core.Rotations;
import net.minecraft.util.Mth;

/**
 * Wide-arm {@link PlayerModel} posed like {@code ArmorStandArmorModel#setupAnim}.
 * Overlay cubes (hat / jacket / sleeves / pants) hang off the six parent bones,
 * so only those parents receive {@link Rotations}. Shared across armor stands;
 * {@code SubmitNodeCollector.submitModel} calls {@link #setupAnim} per state.
 */
public final class ArmorStandFashionModel extends EntityModel<ArmorStandRenderState> {
	private final PlayerModel inner;

	public ArmorStandFashionModel(ModelPart root) {
		super(root);
		this.inner = new PlayerModel(root, false);
		this.inner.setAllVisible(true);
	}

	@Override
	public void setupAnim(ArmorStandRenderState state) {
		this.inner.resetPose();
		this.inner.setAllVisible(true);
		apply(this.inner.head, state.headPose);
		apply(this.inner.body, state.bodyPose);
		apply(this.inner.leftArm, state.leftArmPose);
		apply(this.inner.rightArm, state.rightArmPose);
		apply(this.inner.leftLeg, state.leftLegPose);
		apply(this.inner.rightLeg, state.rightLegPose);
	}

	private static void apply(ModelPart part, Rotations pose) {
		part.xRot = pose.x() * Mth.DEG_TO_RAD;
		part.yRot = pose.y() * Mth.DEG_TO_RAD;
		part.zRot = pose.z() * Mth.DEG_TO_RAD;
	}
}
