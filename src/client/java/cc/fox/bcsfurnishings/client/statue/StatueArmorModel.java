package cc.fox.bcsfurnishings.client.statue;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

public class StatueArmorModel extends HumanoidModel<AvatarRenderState> {
	public StatueArmorModel(ModelPart root) {
		super(root);
	}

	@Override
	public void setupAnim(AvatarRenderState state) {
		this.resetPose();
		PlayerStatuePoseApplier.applyJava(this, PlayerStatuePoseApplier.poseOf(state));
	}
}
