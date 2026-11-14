package cc.fox.bcsfurnishings.client.jade;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.notice.NoticeContent;
import cc.fox.bcsfurnishings.notice.NoticePaperEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum NoticePaperJadeProvider implements IEntityComponentProvider {
	INSTANCE;

	@Override
	public Identifier getUid() {
		return BcsFurnishings.id("notice_paper");
	}

	@Override
	public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
		if (!(accessor.getEntity() instanceof NoticePaperEntity entity)) {
			return;
		}
		NoticeContent content = entity.content();
		if (!content.title().isEmpty()) {
			tooltip.add(Component.literal(content.title()));
		}
		if (!content.author().isEmpty()) {
			tooltip.add(Component.translatable("tooltip.bcs_furnishings.notice_paper.author", content.author()));
		}
	}
}
