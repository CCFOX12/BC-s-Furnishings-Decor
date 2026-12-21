package cc.fox.bcsfurnishings.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class DisplayStandBlockEntity extends BlockEntity {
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
	private int spinSpeed = DEFAULT_SPIN_SPEED;
	private float heightOffset = DEFAULT_HEIGHT_OFFSET;
	private int baseYawDeg = DEFAULT_BASE_YAW_DEG;
	private int placedYawDeg = DEFAULT_BASE_YAW_DEG;

	public DisplayStandBlockEntity(BlockPos pos, BlockState state) {
		super(DecorBlocks.DISPLAY_STAND_ENTITY, pos, state);
	}

	public ItemStack getItem() {
		return this.item;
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

	public void applyConfig(int spinSpeed, float heightOffset, int baseYawDeg) {
		this.spinSpeed = clampSpinSpeed(spinSpeed);
		this.heightOffset = clampHeightOffset(heightOffset);
		this.baseYawDeg = clampBaseYawDeg(baseYawDeg);
		this.sync();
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

	private void sync() {
		this.setChanged();
		if (this.level != null && !this.level.isClientSide()) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (!this.item.isEmpty() && this.level != null) {
			Containers.dropItemStack(
					this.level,
					pos.getX() + 0.5,
					pos.getY() + 0.5,
					pos.getZ() + 0.5,
					this.item
			);
			this.item = ItemStack.EMPTY;
		}
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("Item", ItemStack.OPTIONAL_CODEC, this.item);
		output.putInt("SpinSpeed", this.spinSpeed);
		output.putFloat("HeightOffset", this.heightOffset);
		output.putInt("BaseYawDeg", this.baseYawDeg);
		output.putInt("PlacedYawDeg", this.placedYawDeg);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.item = input.read("Item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		this.spinSpeed = clampSpinSpeed(input.getIntOr("SpinSpeed", DEFAULT_SPIN_SPEED));
		this.heightOffset = clampHeightOffset(input.getFloatOr("HeightOffset", DEFAULT_HEIGHT_OFFSET));
		this.baseYawDeg = clampBaseYawDeg(input.getIntOr("BaseYawDeg", DEFAULT_BASE_YAW_DEG));
		this.placedYawDeg = clampBaseYawDeg(input.getIntOr("PlacedYawDeg", this.baseYawDeg));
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
