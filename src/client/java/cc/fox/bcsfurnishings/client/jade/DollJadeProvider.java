package cc.fox.bcsfurnishings.client.jade;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.doll.Phase2DollCatalog;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.JadeIds;
import snownee.jade.api.config.IPluginConfig;

public enum DollJadeProvider implements IBlockComponentProvider {
	INSTANCE;

	@Override
	public Identifier getUid() {
		return BcsFurnishings.id("cosmetic_head");
	}

	@Override
	public int getDefaultPriority() {
		return 1000;
	}

	@Override
	public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
		String id = BuiltInRegistries.BLOCK.getKey(accessor.getBlock()).getPath();
		List<String> players = Phase2DollCatalog.groupPlayers(id);
		if (!players.isEmpty()) {
			String title = Phase2DollCatalog.ellipsize(
					accessor.getBlock().getName().getString(),
					Phase2DollCatalog.JADE_TITLE_MAX
			);
			Component shortName = Component.literal(title);
			if (!tooltip.replace(JadeIds.CORE_OBJECT_NAME, shortName)) {
				tooltip.add(0, shortName, JadeIds.CORE_OBJECT_NAME);
			}
			String names = String.join("、", players);
			String limited = Component.translatable("jade.bcs_furnishings.group_limited", names).getString();
			tooltip.add(Component.literal(Phase2DollCatalog.ellipsize(limited, Phase2DollCatalog.JADE_DETAIL_MAX)));
		}
		tooltip.add(Component.translatable("jade.bcs_furnishings.cosmetic_head"));
	}
}
