package cc.fox.bcsfurnishings.statue;

import cc.fox.bcsfurnishings.profile.PlayerProfiles;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class PlayerStatueBlockEntity extends BlockEntity implements GeoBlockEntity {
	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
	private @Nullable ResolvableProfile profile;
	private StatueDyes dyes = StatueDyes.NONE;
	private int pose = PlayerStatuePoses.DEFAULT;

	public PlayerStatueBlockEntity(BlockPos pos, BlockState state) {
		super(PlayerStatueBlocks.BLOCK_ENTITY, pos, state);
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

	public void copyToItem(ItemStack stack) {
		if (this.profile != null) {
			stack.set(DataComponents.PROFILE, this.profile);
		}
		stack.set(PlayerStatueComponents.DYES, this.dyes);
		stack.set(PlayerStatueComponents.POSE, this.pose);
	}

	private void sync() {
		this.setChanged();
		if (this.level != null && !this.level.isClientSide()) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("profile", ResolvableProfile.CODEC, this.profile);
		output.store("dyes", StatueDyes.CODEC, this.dyes);
		output.store("pose", Codec.INT, this.pose);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.profile = input.read("profile", ResolvableProfile.CODEC).orElse(null);
		this.dyes = input.read("dyes", StatueDyes.CODEC).orElse(StatueDyes.NONE);
		this.pose = PlayerStatuePoses.clamp(input.read("pose", Codec.INT).orElse(PlayerStatuePoses.DEFAULT));
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter getter) {
		super.applyImplicitComponents(getter);
		this.profile = getter.get(DataComponents.PROFILE);
		this.dyes = getter.getOrDefault(PlayerStatueComponents.DYES, StatueDyes.NONE);
		this.pose = PlayerStatuePoses.clamp(getter.getOrDefault(PlayerStatueComponents.POSE, PlayerStatuePoses.DEFAULT));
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
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return this.saveWithoutMetadata(registries);
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(test -> PlayState.STOP));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.geoCache;
	}
}
