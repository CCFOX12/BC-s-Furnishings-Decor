package cc.fox.bcsfurnishings.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

public class DisplayStandMenu extends AbstractContainerMenu {
	public static final int SLOT_ITEM = DisplayStandBlockEntity.SLOT_ITEM;
	public static final int SLOT_GLASS = DisplayStandBlockEntity.SLOT_GLASS;
	public static final int STAND_SLOT_COUNT = DisplayStandBlockEntity.SLOT_COUNT;
	public static final int PLAYER_INV_START = STAND_SLOT_COUNT;
	public static final int PLAYER_INV_END = PLAYER_INV_START + 27;
	public static final int HOTBAR_START = PLAYER_INV_END;
	public static final int HOTBAR_END = HOTBAR_START + 9;
	public static final int SLOT_ITEM_X = 16;
	public static final int SLOT_ITEM_Y = 32;
	public static final int SLOT_GLASS_X = 16;
	public static final int SLOT_GLASS_Y = 62;
	public static final int PLAYER_INV_X = 44;
	public static final int PLAYER_INV_Y = 146;

	private final @Nullable DisplayStandBlockEntity blockEntity;
	private int isolatedFlag;

	public DisplayStandMenu(int syncId, Inventory playerInventory, BlockPos pos) {
		this(syncId, playerInventory, findStand(playerInventory.player.level(), pos));
	}

	public DisplayStandMenu(int syncId, Inventory playerInventory, @Nullable DisplayStandBlockEntity blockEntity) {
		this(
				syncId,
				playerInventory,
				blockEntity,
				blockEntity != null ? blockEntity.createContainer() : new SimpleContainer(STAND_SLOT_COUNT)
		);
	}

	private DisplayStandMenu(
			int syncId,
			Inventory playerInventory,
			@Nullable DisplayStandBlockEntity blockEntity,
			Container stand
	) {
		super(DecorBlocks.DISPLAY_STAND_MENU, syncId);
		this.blockEntity = blockEntity;
		this.isolatedFlag = blockEntity != null && blockEntity.isIsolated() ? 1 : 0;
		this.addSlot(new StandSlot(stand, SLOT_ITEM, SLOT_ITEM_X, SLOT_ITEM_Y, false));
		this.addSlot(new StandSlot(stand, SLOT_GLASS, SLOT_GLASS_X, SLOT_GLASS_Y, true));
		this.addStandardInventorySlots(playerInventory, PLAYER_INV_X, PLAYER_INV_Y);
		this.addDataSlot(new DataSlot() {
			@Override
			public int get() {
				return DisplayStandMenu.this.blockEntity != null && DisplayStandMenu.this.blockEntity.isIsolated() ? 1 : 0;
			}

			@Override
			public void set(int value) {
				DisplayStandMenu.this.isolatedFlag = value;
			}
		});
	}

	public @Nullable DisplayStandBlockEntity getStandEntity() {
		return this.blockEntity;
	}

	public void setClientIsolated(boolean isolated) {
		this.isolatedFlag = isolated ? 1 : 0;
	}

	public boolean isIsolated() {
		return this.blockEntity != null ? this.blockEntity.isIsolated() : this.isolatedFlag != 0;
	}

	@Override
	public boolean stillValid(Player player) {
		if (this.blockEntity == null || this.blockEntity.isRemoved()) {
			return false;
		}
		Level level = this.blockEntity.getLevel();
		BlockPos pos = this.blockEntity.getBlockPos();
		if (level == null || !(level.getBlockState(pos).getBlock() instanceof DisplayStandBlock)) {
			return false;
		}
		return player.distanceToSqr(pos.getCenter()) <= 64.0;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		ItemStack copy = ItemStack.EMPTY;
		Slot slot = this.slots.get(index);
		if (slot == null || !slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		copy = stack.copy();
		boolean moved;
		if (index < STAND_SLOT_COUNT) {
			moved = this.moveItemStackTo(stack, PLAYER_INV_START, HOTBAR_END, true);
		} else {
			moved = this.moveFromPlayerInventory(stack);
			if (!moved) {
				if (index < HOTBAR_START) {
					moved = this.moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false);
				} else {
					moved = this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, false);
				}
			}
		}
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY, copy);
		} else {
			slot.setChanged();
		}
		slot.onTake(player, stack);
		return copy;
	}

	private boolean moveFromPlayerInventory(ItemStack stack) {
		if (DisplayStandGlass.isValidGlass(stack)) {
			if (this.moveItemStackTo(stack, SLOT_GLASS, SLOT_GLASS + 1, false)) {
				return true;
			}
		}
		return this.moveItemStackTo(stack, SLOT_ITEM, SLOT_ITEM + 1, false);
	}

	private static @Nullable DisplayStandBlockEntity findStand(Level level, BlockPos pos) {
		BlockEntity blockEntity = level.getBlockEntity(pos);
		return blockEntity instanceof DisplayStandBlockEntity stand ? stand : null;
	}

	private static final class StandSlot extends Slot {
		private final boolean glassOnly;

		private StandSlot(Container container, int index, int x, int y, boolean glassOnly) {
			super(container, index, x, y);
			this.glassOnly = glassOnly;
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public int getMaxStackSize(ItemStack stack) {
			return 1;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			if (stack.isEmpty()) {
				return false;
			}
			return !this.glassOnly || DisplayStandGlass.isValidGlass(stack);
		}
	}
}
