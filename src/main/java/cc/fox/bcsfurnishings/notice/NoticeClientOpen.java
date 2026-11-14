package cc.fox.bcsfurnishings.notice;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class NoticeClientOpen {
	public static HandOpen HAND = (stack, hand, slot) -> {
	};

	private NoticeClientOpen() {
	}

	@FunctionalInterface
	public interface HandOpen {
		void open(ItemStack stack, InteractionHand hand, int slot);
	}
}
