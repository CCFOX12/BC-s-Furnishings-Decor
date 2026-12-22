package cc.fox.bcsfurnishings.statue;

import cc.fox.bcsfurnishings.profile.PlayerProfiles;
import com.mojang.serialization.Codec;
import java.util.EnumMap;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class PlayerStatueBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<BlockPos> {
	public static final EquipmentSlot[] GUI_SLOTS = {
			EquipmentSlot.HEAD,
			EquipmentSlot.CHEST,
			EquipmentSlot.LEGS,
			EquipmentSlot.FEET,
			EquipmentSlot.MAINHAND,
			EquipmentSlot.OFFHAND
	};

	private @Nullable ResolvableProfile profile;
	private StatueDyes dyes = StatueDyes.NONE;
	private int pose = PlayerStatuePoses.DEFAULT;
	private boolean glowing;
	private @Nullable Component customName;
	private final EnumMap<EquipmentSlot, ItemStack> equipment = new EnumMap<>(EquipmentSlot.class);

	public PlayerStatueBlockEntity(BlockPos pos, BlockState state) {
		super(PlayerStatueBlocks.BLOCK_ENTITY, pos, state);
		for (EquipmentSlot slot : GUI_SLOTS) {
			this.equipment.put(slot, ItemStack.EMPTY);
		}
	}

	public @Nullable ResolvableProfile getProfile() {
		return this.profile;
	}

	public void setResolvedProfile(ResolvableProfile profile) {
		this.profile = profile;
	}

	@Override
	public void setLevel(Level level) {
		super.setLevel(level);
		this.requestSkinFill();
	}

	private void requestSkinFill() {
		if (this.level instanceof ServerLevel serverLevel) {
			PlayerProfiles.completeBlockEntity(serverLevel.getServer(), this);
		}
	}

	public StatueDyes getDyes() {
		return this.dyes;
	}

	public void setDyes(StatueDyes dyes) {
		if (this.dyes.equals(dyes)) {
			return;
		}
		this.dyes = dyes;
		this.sync();
	}

	public int getPose() {
		return this.pose;
	}

	public void setPose(int pose) {
		int clamped = PlayerStatuePoses.clamp(pose);
		if (this.pose == clamped) {
			return;
		}
		this.pose = clamped;
		this.sync();
	}

	public boolean isGlowing() {
		return this.glowing;
	}

	public void setGlowing(boolean glowing) {
		if (this.glowing == glowing) {
			return;
		}
		this.glowing = glowing;
		this.sync();
	}

	public @Nullable Component getCustomName() {
		return this.customName;
	}

	public void setCustomName(@Nullable Component customName) {
		if (this.customName == null ? customName == null : this.customName.equals(customName)) {
			return;
		}
		this.customName = customName;
		this.sync();
	}

	public ItemStack getEquipment(EquipmentSlot slot) {
		return this.equipment.getOrDefault(slot, ItemStack.EMPTY);
	}

	public void setEquipment(EquipmentSlot slot, ItemStack stack) {
		ItemStack stored = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
		ItemStack current = getEquipment(slot);
		if (ItemStack.matches(current, stored)) {
			return;
		}
		this.equipment.put(slot, stored);
		this.sync();
	}

	public boolean hasAnyEquipment() {
		for (EquipmentSlot slot : GUI_SLOTS) {
			if (!getEquipment(slot).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	public Container createEquipmentContainer() {
		return new Container() {
			@Override
			public int getContainerSize() {
				return GUI_SLOTS.length;
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}

			@Override
			public boolean isEmpty() {
				return !hasAnyEquipment();
			}

			@Override
			public ItemStack getItem(int index) {
				if (index < 0 || index >= GUI_SLOTS.length) {
					return ItemStack.EMPTY;
				}
				return getEquipment(GUI_SLOTS[index]);
			}

			@Override
			public ItemStack removeItem(int index, int count) {
				if (count <= 0 || index < 0 || index >= GUI_SLOTS.length) {
					return ItemStack.EMPTY;
				}
				ItemStack current = getEquipment(GUI_SLOTS[index]);
				if (current.isEmpty()) {
					return ItemStack.EMPTY;
				}
				ItemStack taken = current.copy();
				setEquipment(GUI_SLOTS[index], ItemStack.EMPTY);
				return taken;
			}

			@Override
			public ItemStack removeItemNoUpdate(int index) {
				if (index < 0 || index >= GUI_SLOTS.length) {
					return ItemStack.EMPTY;
				}
				ItemStack current = getEquipment(GUI_SLOTS[index]);
				if (current.isEmpty()) {
					return ItemStack.EMPTY;
				}
				ItemStack taken = current.copy();
				setEquipment(GUI_SLOTS[index], ItemStack.EMPTY);
				return taken;
			}

			@Override
			public void setItem(int index, ItemStack stack) {
				if (index < 0 || index >= GUI_SLOTS.length) {
					return;
				}
				setEquipment(GUI_SLOTS[index], stack);
			}

			@Override
			public void setChanged() {
				sync();
			}

			@Override
			public boolean stillValid(Player player) {
				return Container.stillValidBlockEntity(PlayerStatueBlockEntity.this, player);
			}

			@Override
			public void clearContent() {
				for (EquipmentSlot slot : GUI_SLOTS) {
					PlayerStatueBlockEntity.this.equipment.put(slot, ItemStack.EMPTY);
				}
				sync();
			}

			@Override
			public boolean canPlaceItem(int index, ItemStack stack) {
				if (index < 0 || index >= GUI_SLOTS.length) {
					return false;
				}
				EquipmentSlot slot = GUI_SLOTS[index];
				if (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) {
					return PlayerStatueEquipmentRules.canHoldInHand(stack);
				}
				return PlayerStatueEquipmentRules.resolveArmorSlot(stack) == slot;
			}
		};
	}

	@Override
	public BlockPos getScreenOpeningData(ServerPlayer player) {
		return this.worldPosition;
	}

	@Override
	public Component getDisplayName() {
		if (this.customName != null) {
			return this.customName;
		}
		if (this.profile != null) {
			return Component.translatable("block.bcs_furnishings.player_statue");
		}
		boolean slim = this.getBlockState().getBlock() instanceof PlayerStatueBlock statue && statue.isSlim();
		return Component.translatable(slim
				? "item.bcs_furnishings.player_statue.alex"
				: "item.bcs_furnishings.player_statue.steve");
	}

	@Override
	public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
		return new PlayerStatueMenu(syncId, playerInventory, this);
	}

	public void copyToItem(ItemStack stack) {
		if (this.profile != null) {
			stack.set(DataComponents.PROFILE, this.profile);
		}
		stack.set(PlayerStatueComponents.DYES, this.dyes);
		stack.set(PlayerStatueComponents.POSE, this.pose);
		stack.set(PlayerStatueComponents.GLOWING, this.glowing);
		if (this.customName != null) {
			stack.set(DataComponents.CUSTOM_NAME, this.customName);
		}
	}

	void sync() {
		this.setChanged();
		if (this.level != null && !this.level.isClientSide()) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (this.level instanceof ServerLevel serverLevel) {
			double x = pos.getX() + 0.5;
			double y = pos.getY() + 0.5;
			double z = pos.getZ() + 0.5;
			for (EquipmentSlot slot : GUI_SLOTS) {
				ItemStack stack = getEquipment(slot);
				if (!stack.isEmpty()) {
					Containers.dropItemStack(serverLevel, x, y, z, stack.copy());
					this.equipment.put(slot, ItemStack.EMPTY);
				}
			}
		}
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("profile", ResolvableProfile.CODEC, this.profile);
		output.store("dyes", StatueDyes.CODEC, this.dyes);
		output.store("pose", Codec.INT, this.pose);
		output.store("glowing", Codec.BOOL, this.glowing);
		output.storeNullable("custom_name", ComponentSerialization.CODEC, this.customName);
		storeEquipment(output, "equip_head", EquipmentSlot.HEAD);
		storeEquipment(output, "equip_chest", EquipmentSlot.CHEST);
		storeEquipment(output, "equip_legs", EquipmentSlot.LEGS);
		storeEquipment(output, "equip_feet", EquipmentSlot.FEET);
		storeEquipment(output, "equip_mainhand", EquipmentSlot.MAINHAND);
		storeEquipment(output, "equip_offhand", EquipmentSlot.OFFHAND);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.profile = input.read("profile", ResolvableProfile.CODEC).orElse(null);
		this.dyes = input.read("dyes", StatueDyes.CODEC).orElse(StatueDyes.NONE);
		this.pose = PlayerStatuePoses.clamp(input.read("pose", Codec.INT).orElse(PlayerStatuePoses.DEFAULT));
		this.glowing = input.read("glowing", Codec.BOOL).orElse(false);
		this.customName = input.read("custom_name", ComponentSerialization.CODEC).orElse(null);
		loadEquipment(input, "equip_head", EquipmentSlot.HEAD);
		loadEquipment(input, "equip_chest", EquipmentSlot.CHEST);
		loadEquipment(input, "equip_legs", EquipmentSlot.LEGS);
		loadEquipment(input, "equip_feet", EquipmentSlot.FEET);
		loadEquipment(input, "equip_mainhand", EquipmentSlot.MAINHAND);
		loadEquipment(input, "equip_offhand", EquipmentSlot.OFFHAND);
	}

	private void storeEquipment(ValueOutput output, String key, EquipmentSlot slot) {
		ItemStack stack = getEquipment(slot);
		if (!stack.isEmpty()) {
			output.store(key, ItemStack.CODEC, stack);
		}
	}

	private void loadEquipment(ValueInput input, String key, EquipmentSlot slot) {
		this.equipment.put(slot, input.read(key, ItemStack.CODEC).orElse(ItemStack.EMPTY));
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter getter) {
		super.applyImplicitComponents(getter);
		this.profile = getter.get(DataComponents.PROFILE);
		this.dyes = getter.getOrDefault(PlayerStatueComponents.DYES, StatueDyes.NONE);
		this.pose = PlayerStatuePoses.clamp(getter.getOrDefault(PlayerStatueComponents.POSE, PlayerStatuePoses.DEFAULT));
		this.glowing = getter.getOrDefault(PlayerStatueComponents.GLOWING, false);
		this.customName = getter.get(DataComponents.CUSTOM_NAME);
		this.requestSkinFill();
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder builder) {
		super.collectImplicitComponents(builder);
		if (this.profile != null) {
			builder.set(DataComponents.PROFILE, this.profile);
		}
		builder.set(PlayerStatueComponents.DYES, this.dyes);
		builder.set(PlayerStatueComponents.POSE, this.pose);
		builder.set(PlayerStatueComponents.GLOWING, this.glowing);
		if (this.customName != null) {
			builder.set(DataComponents.CUSTOM_NAME, this.customName);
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
