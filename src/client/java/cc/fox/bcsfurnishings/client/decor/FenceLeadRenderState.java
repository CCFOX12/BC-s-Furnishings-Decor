package cc.fox.bcsfurnishings.client.decor;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class FenceLeadRenderState extends EntityRenderState {
	public boolean renderKnotModel = true;
	public final List<RopeSegment> ropes = new ArrayList<>();

	public record RopeSegment(
			float dx,
			float dy,
			float dz,
			float sag,
			int startBlockLight,
			int endBlockLight,
			int startSkyLight,
			int endSkyLight
	) {
	}
}
