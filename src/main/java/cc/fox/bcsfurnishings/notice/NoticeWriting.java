package cc.fox.bcsfurnishings.notice;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class NoticeWriting {
	private NoticeWriting() {
	}

	public static void seal(ServerPlayer player, boolean offhand, int slot, String title, String body) {
		write(player, offhand, slot, title, body, true);
	}

	public static void saveDraft(ServerPlayer player, boolean offhand, int slot, String title, String body) {
		write(player, offhand, slot, title, body, false);
	}

	private static void write(ServerPlayer player, boolean offhand, int slot, String title, String body, boolean seal) {
		InteractionHand hand = offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		int expected = offhand ? Inventory.SLOT_OFFHAND : player.getInventory().getSelectedSlot();
		if (slot != expected) {
			return;
		}
		ItemStack held = player.getItemInHand(hand);
		if (!held.is(NoticeBlocks.ITEM)) {
			return;
		}
		NoticeContent existing = NoticeContent.of(held);
		if (existing != null && existing.sealed()) {
			return;
		}
		String cleanTitle = NoticeContent.sanitize(title, NoticeContent.MAX_TITLE, true);
		String cleanBody = NoticeContent.sanitize(body, NoticeContent.MAX_BODY, false);
		if (seal) {
			if (cleanTitle.isBlank() && cleanBody.isBlank()) {
				return;
			}
			NoticeContent sealed = NoticeContent.sealed(cleanTitle, cleanBody, player.getScoreboardName());
			if (player.hasInfiniteMaterials()) {
				if (existing != null && existing.hasText() && held.getCount() == 1) {
					NoticeContent.applySealed(held, sealed);
				} else {
					ItemStack extra = held.copyWithCount(1);
					NoticeContent.applySealed(extra, sealed);
					player.getInventory().placeItemBackInInventory(extra);
				}
			} else if (held.getCount() > 1) {
				held.shrink(1);
				ItemStack one = held.copyWithCount(1);
				NoticeContent.applySealed(one, sealed);
				player.getInventory().placeItemBackInInventory(one);
			} else {
				NoticeContent.applySealed(held, sealed);
			}
			return;
		}
		if (cleanTitle.isBlank() && cleanBody.isBlank()) {
			if (existing != null && held.getCount() == 1) {
				NoticeContent.clear(held);
			}
			return;
		}
		if (player.hasInfiniteMaterials()) {
			if (held.getCount() == 1) {
				NoticeContent.applyDraft(held, cleanTitle, cleanBody);
			} else {
				ItemStack extra = held.copyWithCount(1);
				NoticeContent.applyDraft(extra, cleanTitle, cleanBody);
				player.getInventory().placeItemBackInInventory(extra);
			}
		} else if (held.getCount() > 1) {
			held.shrink(1);
			ItemStack one = held.copyWithCount(1);
			NoticeContent.applyDraft(one, cleanTitle, cleanBody);
			player.getInventory().placeItemBackInInventory(one);
		} else {
			NoticeContent.applyDraft(held, cleanTitle, cleanBody);
		}
	}
}
