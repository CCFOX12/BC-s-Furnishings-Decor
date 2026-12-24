package cc.fox.bcsfurnishings.client.jade;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.decor.DisplayStandBlockEntity;
import cc.fox.bcsfurnishings.decor.DisplayStandGlass;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum DisplayStandJadeProvider implements IBlockComponentProvider {
	INSTANCE;

	@Override
	public Identifier getUid() {
		return BcsFurnishings.id("display_stand");
	}

	@Override
	public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
		if (!(accessor.getBlockEntity() instanceof DisplayStandBlockEntity stand)) {
			return;
		}
		ItemStack item = stand.getItem();
		if (!item.isEmpty()) {
			tooltip.add(item.getHoverName());
		}
		if (DisplayStandGlass.blockOf(stand.getGlass()) != null) {
			tooltip.add(Component.translatable(stand.isIsolated()
					? "jade.bcs_furnishings.display_stand.enclosed_isolated"
					: "jade.bcs_furnishings.display_stand.enclosed_connected"));
		}
	}
}
