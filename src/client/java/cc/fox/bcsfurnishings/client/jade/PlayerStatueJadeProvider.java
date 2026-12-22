package cc.fox.bcsfurnishings.client.jade;

import cc.fox.bcsfurnishings.BcsFurnishings;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlock;
import cc.fox.bcsfurnishings.statue.PlayerStatueBlockEntity;
import cc.fox.bcsfurnishings.statue.PlayerStatueTooltips;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.JadeIds;
import snownee.jade.api.config.IPluginConfig;

public enum PlayerStatueJadeProvider implements IBlockComponentProvider {
	INSTANCE;

	@Override
	public Identifier getUid() {
		return BcsFurnishings.id("player_statue");
	}

	@Override
	public int getDefaultPriority() {
		return 1000;
	}

	@Override
	public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
		BlockEntity raw = accessor.getBlockEntity();
		if (!(raw instanceof PlayerStatueBlockEntity)) {
			raw = PlayerStatueBlock.statueEntity(accessor.getLevel(), accessor.getPosition(), accessor.getBlockState());
		}
		if (!(raw instanceof PlayerStatueBlockEntity blockEntity)) {
			return;
		}
		boolean slim = accessor.getBlock() instanceof PlayerStatueBlock statue && statue.isSlim();
		ItemStack stack = new ItemStack(accessor.getBlock());
		blockEntity.copyToItem(stack);
		Component name = stack.getHoverName();
		if (!tooltip.replace(JadeIds.CORE_OBJECT_NAME, name)) {
			tooltip.add(0, name, JadeIds.CORE_OBJECT_NAME);
		}
		PlayerStatueTooltips.appendJade(
				blockEntity.getProfile(),
				blockEntity.getDyes(),
				slim,
				blockEntity.isGlowing(),
				tooltip::add
		);
	}
}
