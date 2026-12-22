package cc.fox.bcsfurnishings.statue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

public class PlayerStatueMenu extends AbstractContainerMenu {
	public static final int STATUE_SLOT_COUNT = 6;
	public static final int PLAYER_INV_START = 6;
	public static final int PLAYER_INV_END = 33;
	public static final int HOTBAR_START = 33;
	public static final int HOTBAR_END = 42;
	public static final int BUTTON_PREV_POSE = 0;
	public static final int BUTTON_NEXT_POSE = 1;
	public static final Identifier EMPTY_SWORD_ICON = Identifier.withDefaultNamespace("container/slot/sword");

	private final @Nullable PlayerStatueBlockEntity blockEntity;
	private int clientPose;

	public PlayerStatueMenu(int syncId, Inventory playerInventory, BlockPos pos) {
		this(syncId, playerInventory, findStatue(playerInventory.player.level(), pos));
	}

	public PlayerStatueMenu(int syncId, Inventory playerInventory, @Nullable PlayerStatueBlockEntity blockEntity) {
		this(
				syncId,
				playerInventory,
				blockEntity,
				blockEntity != null ? blockEntity.createEquipmentContainer() : new SimpleContainer(STATUE_SLOT_COUNT)
		);
	}

	private PlayerStatueMenu(
			int syncId,
			Inventory playerInventory,
			@Nullable PlayerStatueBlockEntity blockEntity,
			Container equipment
	) {
		super(PlayerStatueBlocks.MENU_TYPE, syncId);
		this.blockEntity = blockEntity;
		this.clientPose = blockEntity != null ? blockEntity.getPose() : PlayerStatuePoses.DEFAULT;
		this.addSlot(new StatueSlot(equipment, 0, 8, 18, EquipmentSlot.HEAD, InventoryMenu.EMPTY_ARMOR_SLOT_HELMET));
		this.addSlot(new StatueSlot(equipment, 1, 8, 36, EquipmentSlot.CHEST, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE));
		this.addSlot(new StatueSlot(equipment, 2, 8, 54, EquipmentSlot.LEGS, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS));
		this.addSlot(new StatueSlot(equipment, 3, 8, 72, EquipmentSlot.FEET, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS));
		this.addSlot(new StatueSlot(equipment, 4, 104, 26, EquipmentSlot.MAINHAND, EMPTY_SWORD_ICON));
		this.addSlot(new StatueSlot(equipment, 5, 138, 26, EquipmentSlot.OFFHAND, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD));
		this.addStandardInventorySlots(playerInventory, 8, 94);
		this.addDataSlot(new DataSlot() {
			@Override
			public int get() {
				return PlayerStatueMenu.this.blockEntity != null
						? PlayerStatueMenu.this.blockEntity.getPose()
						: PlayerStatueMenu.this.clientPose;
			}

			@Override
			public void set(int value) {
				PlayerStatueMenu.this.clientPose = PlayerStatuePoses.clamp(value);
			}
		});
	}

	public @Nullable PlayerStatueBlockEntity getStatueEntity() {
		return this.blockEntity;
	}

	public int getPose() {
		return this.blockEntity != null ? this.blockEntity.getPose() : this.clientPose;
	}

	@Override
	public boolean stillValid(Player player) {
		if (this.blockEntity == null || this.blockEntity.isRemoved()) {
			return false;
		}
		Level level = this.blockEntity.getLevel();
		if (level == null || !(level.getBlockState(this.blockEntity.getBlockPos()).getBlock() instanceof PlayerStatueBlock)) {
			return false;
		}
		return Container.stillValidBlockEntity(this.blockEntity, player);
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (this.blockEntity == null || !this.stillValid(player)) {
			return false;
		}
		int next;
		if (id == BUTTON_PREV_POSE) {
			next = PlayerStatuePoses.clamp(this.blockEntity.getPose() - 1);
		} else if (id == BUTTON_NEXT_POSE) {
			next = PlayerStatuePoses.next(this.blockEntity.getPose());
		} else {
			return false;
		}
		this.blockEntity.setPose(next);
		Level level = this.blockEntity.getLevel();
		if (level != null) {
			level.playSound(null, this.blockEntity.getBlockPos(), SoundEvents.ARMOR_STAND_HIT, SoundSource.BLOCKS, 0.5F, 1.0F);
		}
		return true;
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
		if (index < STATUE_SLOT_COUNT) {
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
		EquipmentSlot armorSlot = PlayerStatueEquipmentRules.resolveArmorSlot(stack);
		if (armorSlot != null) {
			int idx = armorIndex(armorSlot);
			if (idx >= 0 && !this.slots.get(idx).hasItem()) {
				return this.moveItemStackTo(stack, idx, idx + 1, false);
			}
			return false;
		}
		if (!PlayerStatueEquipmentRules.canHoldInHand(stack)) {
			return false;
		}
		if (stack.getItem() instanceof ShieldItem) {
			return this.tryHandSlots(stack, 5, 4);
		}
		return this.tryHandSlots(stack, 4, 5);
	}

	private boolean tryHandSlots(ItemStack stack, int first, int second) {
		return this.moveItemStackTo(stack, first, first + 1, false)
				|| this.moveItemStackTo(stack, second, second + 1, false);
	}

	private static int armorIndex(EquipmentSlot slot) {
		return switch (slot) {
			case HEAD -> 0;
			case CHEST -> 1;
			case LEGS -> 2;
			case FEET -> 3;
			default -> -1;
		};
	}

	private static @Nullable PlayerStatueBlockEntity findStatue(Level level, BlockPos pos) {
		BlockEntity blockEntity = level.getBlockEntity(pos);
		return blockEntity instanceof PlayerStatueBlockEntity statue ? statue : null;
	}

	private final class StatueSlot extends Slot {
		private final EquipmentSlot expectedSlot;
		private final Identifier emptyIcon;

		private StatueSlot(Container container, int index, int x, int y, EquipmentSlot expectedSlot, Identifier emptyIcon) {
			super(container, index, x, y);
			this.expectedSlot = expectedSlot;
			this.emptyIcon = emptyIcon;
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
			if (this.expectedSlot == EquipmentSlot.MAINHAND || this.expectedSlot == EquipmentSlot.OFFHAND) {
				return PlayerStatueEquipmentRules.canHoldInHand(stack);
			}
			return PlayerStatueEquipmentRules.resolveArmorSlot(stack) == this.expectedSlot;
		}

		@Override
		public Identifier getNoItemIcon() {
			return this.emptyIcon;
		}

		@Override
		public void setByPlayer(ItemStack newStack, ItemStack oldStack) {
			if (PlayerStatueMenu.this.blockEntity != null
					&& PlayerStatueMenu.this.blockEntity.getLevel() != null
					&& !PlayerStatueMenu.this.blockEntity.getLevel().isClientSide()
					&& !newStack.isEmpty()
					&& !ItemStack.isSameItemSameComponents(newStack, oldStack)) {
				PlayerStatueMenu.this.blockEntity.getLevel().playSound(
						null,
						PlayerStatueMenu.this.blockEntity.getBlockPos(),
						equipSound(newStack),
						SoundSource.BLOCKS,
						1.0F,
						1.0F
				);
			}
			super.setByPlayer(newStack, oldStack);
		}
	}

	private static SoundEvent equipSound(ItemStack stack) {
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		if (equippable != null) {
			return equippable.equipSound().value();
		}
		return SoundEvents.ARMOR_EQUIP_GENERIC.value();
	}
}
