package cc.fox.bcsfurnishings.client.decor;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public class FairyLightRenderState extends EntityRenderState {
	public Direction facing = Direction.SOUTH;
	public BlockPos attachPos = BlockPos.ZERO;
	public float r;
	public float g;
	public float b;
	public float alpha;
}
