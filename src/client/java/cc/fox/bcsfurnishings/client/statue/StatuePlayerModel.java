package cc.fox.bcsfurnishings.client.statue;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

public class StatuePlayerModel extends PlayerModel {
	public StatuePlayerModel(ModelPart root, boolean slim) {
		super(root, slim);
	}

	@Override
	public void setupAnim(AvatarRenderState state) {
		this.resetPose();
		this.setAllVisible(true);
		this.hat.visible = true;
		this.jacket.visible = true;
		this.leftSleeve.visible = true;
		this.rightSleeve.visible = true;
		this.leftPants.visible = true;
		this.rightPants.visible = true;
		PlayerStatuePoseApplier.applyJava(this, PlayerStatuePoseApplier.poseOf(state));
	}
}
