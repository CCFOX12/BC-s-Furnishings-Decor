package cc.fox.bcsfurnishings.head;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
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

public class BallHeadBlockEntity extends BlockEntity implements GeoBlockEntity {
	private static final long BOUNCE_DEBOUNCE_NANOS = 120_000_000L;
	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
	private BlockPos masterOffset = BlockPos.ZERO;
	private long bounceStartNanos = -1L;
	private float bounceStrength = 0.0F;

	public BallHeadBlockEntity(BlockPos pos, BlockState state) {
		super(BallHeads.BLOCK_ENTITY, pos, state);
	}

	public BlockPos getMasterOffset() {
		return this.masterOffset;
	}

	public void setMasterOffset(BlockPos offset) {
		this.masterOffset = offset == null ? BlockPos.ZERO : offset.immutable();
		this.setChanged();
	}

	public void onBounceEvent(float strength) {
		this.applyBounceVisual(strength);
	}

	public void triggerLocalBounceVisual(float strength) {
		this.applyBounceVisual(strength);
	}

	public float sampleBounceScaleY(long nowNanos) {
		if (this.bounceStartNanos < 0L) {
			return 1.0F;
		}
		double t = (nowNanos - this.bounceStartNanos) / 1_000_000_000.0;
		if (t < 0.0 || t >= 0.38) {
			this.bounceStartNanos = -1L;
			return 1.0F;
		}
		double amp = 0.14 + 0.10 * Mth.clamp(this.bounceStrength, 0.0F, 1.0F);
		double offset = -amp * Math.exp(-8.5 * t) * Math.sin(Math.PI * t / 0.13);
		return (float) Mth.clamp(1.0 + offset, 0.78, 1.12);
	}

	private void applyBounceVisual(float strength) {
		if (this.level == null || !this.level.isClientSide()) {
			return;
		}
		long now = System.nanoTime();
		if (this.bounceStartNanos >= 0L && now - this.bounceStartNanos < BOUNCE_DEBOUNCE_NANOS) {
			if (strength > this.bounceStrength) {
				this.bounceStrength = strength;
			}
			return;
		}
		this.bounceStartNanos = now;
		this.bounceStrength = strength;
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (!BallHeadMultiblock.isMutating()
				&& this.level instanceof ServerLevel serverLevel
				&& state.hasProperty(BallHeadBlock.GIANT_ROLE)
				&& state.getValue(BallHeadBlock.GIANT_ROLE) != GiantBallRole.SINGLE) {
			BlockPos masterPos = state.getValue(BallHeadBlock.GIANT_ROLE) == GiantBallRole.MASTER
					? pos
					: pos.offset(this.masterOffset);
			BallHeadMultiblock.disassemble(serverLevel, masterPos, pos, state.getBlock());
		}
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (!this.masterOffset.equals(BlockPos.ZERO)) {
			output.putIntArray("MasterOffset", new int[]{
					this.masterOffset.getX(),
					this.masterOffset.getY(),
					this.masterOffset.getZ()
			});
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.masterOffset = input.getIntArray("MasterOffset")
				.filter(values -> values.length == 3)
				.map(values -> new BlockPos(values[0], values[1], values[2]))
				.orElse(BlockPos.ZERO);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return this.saveCustomOnly(registries);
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
