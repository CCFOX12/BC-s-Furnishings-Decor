package cc.fox.bcsfurnishings.decor;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class DisplayStandBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<BlockPos> {
	public static final int SLOT_ITEM = 0;
	public static final int SLOT_GLASS = 1;
	public static final int SLOT_COUNT = 2;
	public static final int MIN_SPIN_SPEED = 0;
	public static final int MAX_SPIN_SPEED = 100;
	public static final int DEFAULT_SPIN_SPEED = 25;
	public static final float MIN_HEIGHT_OFFSET = -0.25F;
	public static final float MAX_HEIGHT_OFFSET = 0.50F;
	public static final float DEFAULT_HEIGHT_OFFSET = 0.0F;
	public static final int MIN_BASE_YAW_DEG = 0;
	public static final int MAX_BASE_YAW_DEG = 359;
	public static final int DEFAULT_BASE_YAW_DEG = 0;

	private ItemStack item = ItemStack.EMPTY;
	private ItemStack glass = ItemStack.EMPTY;
	private boolean isolated;
	private int spinSpeed = DEFAULT_SPIN_SPEED;
	private float heightOffset = DEFAULT_HEIGHT_OFFSET;
	private int baseYawDeg = DEFAULT_BASE_YAW_DEG;
	private int placedYawDeg = DEFAULT_BASE_YAW_DEG;
	private volatile DisplayStandRenderData renderData = DisplayStandRenderData.EMPTY;

	public DisplayStandBlockEntity(BlockPos pos, BlockState state) {
		super(DecorBlocks.DISPLAY_STAND_ENTITY, pos, state);
	}

	public ItemStack getItem() {
		return this.item;
	}

	public ItemStack getGlass() {
		return this.glass;
	}

	public boolean isIsolated() {
		return this.isolated;
	}

	public int getSpinSpeed() {
		return this.spinSpeed;
	}

	public float getHeightOffset() {
		return this.heightOffset;
	}

	public int getBaseYawDeg() {
		return this.baseYawDeg;
	}

	public int getPlacedYawDeg() {
		return this.placedYawDeg;
	}

	@Override
	public DisplayStandRenderData getRenderData() {
		return this.renderData;
	}

	public void placeOrSwap(Player player, ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		ItemStack incoming = stack.copyWithCount(1);
		ItemStack previous = this.item;
		this.item = incoming;
		if (!player.hasInfiniteMaterials()) {
			stack.shrink(1);
		}
		if (!previous.isEmpty()) {
			player.getInventory().placeItemBackInInventory(previous);
		}
		this.sync();
	}

	public void take(Player player) {
		if (this.item.isEmpty()) {
			return;
		}
		ItemStack taken = this.item;
		this.item = ItemStack.EMPTY;
		player.getInventory().placeItemBackInInventory(taken);
		this.sync();
	}

	public void installGlass(Player player, ItemStack stack, boolean isolated) {
		if (!DisplayStandGlass.isValidGlass(stack)) {
			return;
		}
		ItemStack incoming = stack.copyWithCount(1);
		ItemStack previous = this.glass;
		this.glass = incoming;
		this.isolated = isolated;
		if (!player.hasInfiniteMaterials()) {
			stack.shrink(1);
		}
		if (!previous.isEmpty()) {
			player.getInventory().placeItemBackInInventory(previous);
		}
		this.updateRenderDataAndEnclosed();
	}

	public void setItemFromMenu(ItemStack stack) {
		this.item = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
		this.sync();
	}

	public void setGlassFromMenu(ItemStack stack) {
		if (!stack.isEmpty() && DisplayStandGlass.blockOf(stack) == null) {
			return;
		}
		this.glass = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
		this.updateRenderDataAndEnclosed();
	}

	public void applyConfig(int spinSpeed, float heightOffset, int baseYawDeg, boolean isolated) {
		this.spinSpeed = clampSpinSpeed(spinSpeed);
		this.heightOffset = clampHeightOffset(heightOffset);
		this.baseYawDeg = clampBaseYawDeg(baseYawDeg);
		boolean isolatedChanged = this.isolated != isolated;
		this.isolated = isolated;
		if (isolatedChanged) {
			this.updateRenderDataAndEnclosed();
		} else {
			this.sync();
		}
	}

	public void initializePlacedYaw(float placerYRot) {
		this.placedYawDeg = snapPlacerYaw(placerYRot);
		this.baseYawDeg = this.placedYawDeg;
		this.sync();
	}

	public static int clampSpinSpeed(int spinSpeed) {
		return Mth.clamp(spinSpeed, MIN_SPIN_SPEED, MAX_SPIN_SPEED);
	}

	public static float clampHeightOffset(float heightOffset) {
		if (!Float.isFinite(heightOffset)) {
			return DEFAULT_HEIGHT_OFFSET;
		}
		return Mth.clamp(heightOffset, MIN_HEIGHT_OFFSET, MAX_HEIGHT_OFFSET);
	}

	public static int clampBaseYawDeg(int baseYawDeg) {
		int yaw = baseYawDeg % 360;
		if (yaw < 0) {
			yaw += 360;
		}
		if (yaw > MAX_BASE_YAW_DEG) {
			yaw = MIN_BASE_YAW_DEG;
		}
		return yaw;
	}

	public static int snapPlacerYaw(float yRot) {
		float wrapped = Mth.wrapDegrees(yRot);
		if (wrapped < 0.0F) {
			wrapped += 360.0F;
		}
		int snapped = Math.round(wrapped / 45.0F) * 45;
		return clampBaseYawDeg(snapped);
	}

	public Container createContainer() {
		return new Container() {
			@Override
			public int getContainerSize() {
				return SLOT_COUNT;
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}

			@Override
			public boolean isEmpty() {
				return DisplayStandBlockEntity.this.item.isEmpty() && DisplayStandBlockEntity.this.glass.isEmpty();
			}

			@Override
			public ItemStack getItem(int index) {
				if (index == SLOT_ITEM) {
					return DisplayStandBlockEntity.this.item;
				}
				if (index == SLOT_GLASS) {
					return DisplayStandBlockEntity.this.glass;
				}
				return ItemStack.EMPTY;
			}

			@Override
			public ItemStack removeItem(int index, int count) {
				if (count <= 0) {
					return ItemStack.EMPTY;
				}
				return removeSlot(index);
			}

			@Override
			public ItemStack removeItemNoUpdate(int index) {
				return removeSlot(index);
			}

			@Override
			public void setItem(int index, ItemStack stack) {
				if (index == SLOT_ITEM) {
					setItemFromMenu(stack);
				} else if (index == SLOT_GLASS) {
					setGlassFromMenu(stack);
				}
			}

			@Override
			public void setChanged() {
				if (DisplayStandGlass.blockOf(DisplayStandBlockEntity.this.glass) != DisplayStandBlockEntity.this.renderData.glassBlock()) {
					updateRenderDataAndEnclosed();
				} else {
					sync();
				}
			}

			@Override
			public boolean stillValid(Player player) {
				return Container.stillValidBlockEntity(DisplayStandBlockEntity.this, player);
			}

			@Override
			public void clearContent() {
				DisplayStandBlockEntity.this.item = ItemStack.EMPTY;
				DisplayStandBlockEntity.this.glass = ItemStack.EMPTY;
				updateRenderDataAndEnclosed();
			}

			@Override
			public boolean canPlaceItem(int index, ItemStack stack) {
				if (index == SLOT_ITEM) {
					return true;
				}
				if (index == SLOT_GLASS) {
					return DisplayStandGlass.isValidGlass(stack);
				}
				return false;
			}

			private ItemStack removeSlot(int index) {
				if (index == SLOT_ITEM) {
					if (DisplayStandBlockEntity.this.item.isEmpty()) {
						return ItemStack.EMPTY;
					}
					ItemStack taken = DisplayStandBlockEntity.this.item.copy();
					setItemFromMenu(ItemStack.EMPTY);
					return taken;
				}
				if (index == SLOT_GLASS) {
					if (DisplayStandBlockEntity.this.glass.isEmpty()) {
						return ItemStack.EMPTY;
					}
					ItemStack taken = DisplayStandBlockEntity.this.glass.copy();
					setGlassFromMenu(ItemStack.EMPTY);
					return taken;
				}
				return ItemStack.EMPTY;
			}
		};
	}

	@Override
	public BlockPos getScreenOpeningData(ServerPlayer player) {
		return this.worldPosition;
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("gui.bcs_furnishings.display_stand.title");
	}

	@Override
	public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
		return new DisplayStandMenu(syncId, playerInventory, this);
	}

	@Override
	public void setLevel(Level level) {
		super.setLevel(level);
		this.rebuildRenderData();
	}

	private void updateRenderDataAndEnclosed() {
		DisplayStandRenderData previous = this.renderData;
		this.rebuildRenderData();
		this.setChanged();
		if (this.level == null) {
			return;
		}
		if (this.level.isClientSide()) {
			if (!previous.equals(this.renderData)) {
				DisplayStandClientOpen.ON_VISUAL_CHANGE.run(this.worldPosition);
			}
			return;
		}
		this.syncEnclosedState();
		this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
	}

	private void rebuildRenderData() {
		this.renderData = new DisplayStandRenderData(DisplayStandGlass.blockOf(this.glass), this.isolated);
	}

	private void syncEnclosedState() {
		if (this.level == null || this.level.isClientSide()) {
			return;
		}
		BlockState state = this.level.getBlockState(this.worldPosition);
		if (!(state.getBlock() instanceof DisplayStandBlock) || !state.hasProperty(DisplayStandBlock.ENCLOSED)) {
			return;
		}
		boolean shouldBeEnclosed = DisplayStandGlass.blockOf(this.glass) != null;
		if (state.getValue(DisplayStandBlock.ENCLOSED) != shouldBeEnclosed) {
			this.level.setBlock(
					this.worldPosition,
					state.setValue(DisplayStandBlock.ENCLOSED, shouldBeEnclosed),
					Block.UPDATE_ALL
			);
		}
	}

	private void sync() {
		this.setChanged();
		if (this.level != null && !this.level.isClientSide()) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (this.level != null) {
			double x = pos.getX() + 0.5;
			double y = pos.getY() + 0.5;
			double z = pos.getZ() + 0.5;
			if (!this.item.isEmpty()) {
				Containers.dropItemStack(this.level, x, y, z, this.item);
				this.item = ItemStack.EMPTY;
			}
			if (!this.glass.isEmpty()) {
				Containers.dropItemStack(this.level, x, y, z, this.glass);
				this.glass = ItemStack.EMPTY;
			}
			this.rebuildRenderData();
		}
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("Item", ItemStack.OPTIONAL_CODEC, this.item);
		output.store("Glass", ItemStack.OPTIONAL_CODEC, this.glass);
		output.putBoolean("Isolated", this.isolated);
		output.putInt("SpinSpeed", this.spinSpeed);
		output.putFloat("HeightOffset", this.heightOffset);
		output.putInt("BaseYawDeg", this.baseYawDeg);
		output.putInt("PlacedYawDeg", this.placedYawDeg);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		DisplayStandRenderData previous = this.renderData;
		this.item = input.read("Item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		this.glass = input.read("Glass", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		this.isolated = input.getBooleanOr("Isolated", false);
		this.spinSpeed = clampSpinSpeed(input.getIntOr("SpinSpeed", DEFAULT_SPIN_SPEED));
		this.heightOffset = clampHeightOffset(input.getFloatOr("HeightOffset", DEFAULT_HEIGHT_OFFSET));
		this.baseYawDeg = clampBaseYawDeg(input.getIntOr("BaseYawDeg", DEFAULT_BASE_YAW_DEG));
		this.placedYawDeg = clampBaseYawDeg(input.getIntOr("PlacedYawDeg", this.baseYawDeg));
		this.rebuildRenderData();
		if (this.level != null && this.level.isClientSide() && !previous.equals(this.renderData)) {
			DisplayStandClientOpen.ON_VISUAL_CHANGE.run(this.worldPosition);
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return this.saveWithoutMetadata(registries);
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
