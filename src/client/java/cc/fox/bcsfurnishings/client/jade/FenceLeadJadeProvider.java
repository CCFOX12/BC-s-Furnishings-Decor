package cc.fox.bcsfurnishings.client.jade;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.decor.FenceLeadKnotEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum FenceLeadJadeProvider implements IEntityComponentProvider {
	INSTANCE;

	@Override
	public Identifier getUid() {
		return BcsFurnishings.id("fence_lead");
	}

	@Override
	public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
		if (!(accessor.getEntity() instanceof FenceLeadKnotEntity entity)) {
			return;
		}
		int count = entity.getSyncedLinks().size();
		if (count > 0) {
			tooltip.add(Component.translatable("jade.bcs_furnishings.fence_lead.count", count));
		}
	}
}
