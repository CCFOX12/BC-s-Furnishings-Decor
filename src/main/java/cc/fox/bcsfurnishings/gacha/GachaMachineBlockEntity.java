package cc.fox.bcsfurnishings.gacha;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class GachaMachineBlockEntity extends BlockEntity implements GeoBlockEntity {
	static final String CONTROLLER = "Actions";
	static final String ANIM_EMPTY = "empty";
	static final String ANIM_RUN = "run";
	static final int EMPTY_TICKS = 15;
	static final int RUN_TICKS = 40;

	private static final RawAnimation EMPTY_ANIMATION =
			RawAnimation.begin().thenPlay("Gacha_Machine_Draw_Animation_Empty");
	private static final RawAnimation RUN_ANIMATION =
			RawAnimation.begin().thenPlay("Gacha_Machine_Draw_Animation_Running");

	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
	private int remainingTicks;
	private boolean pendingEject;

	public GachaMachineBlockEntity(BlockPos pos, BlockState state) {
		super(GachaBlocks.MACHINE_ENTITY, pos, state);
	}

	public boolean isBusy() {
		return this.remainingTicks > 0;
	}

	public void startEmpty() {
		this.remainingTicks = EMPTY_TICKS;
		this.pendingEject = false;
		this.setChanged();
		this.playTriggered(ANIM_EMPTY);
	}

	public void startRun() {
		this.remainingTicks = RUN_TICKS;
		this.pendingEject = true;
		this.setChanged();
		this.playTriggered(ANIM_RUN);
	}

	private void playTriggered(String animName) {
		this.stopTriggeredAnim(CONTROLLER, null);
		this.triggerAnim(CONTROLLER, animName);
	}

	static void serverTick(Level level, BlockPos pos, BlockState state, GachaMachineBlockEntity blockEntity) {
		if (blockEntity.remainingTicks <= 0) {
			return;
		}
		blockEntity.remainingTicks--;
		if (blockEntity.remainingTicks > 0) {
			return;
		}
		if (blockEntity.pendingEject && level instanceof ServerLevel serverLevel) {
			blockEntity.pendingEject = false;
			GachaMachineBlock.ejectCapsule(serverLevel, pos, state);
		}
		blockEntity.setChanged();
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (this.pendingEject && this.level instanceof ServerLevel serverLevel) {
			this.pendingEject = false;
			this.remainingTicks = 0;
			GachaMachineBlock.ejectCapsule(serverLevel, pos, state);
		}
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("RemainingTicks", this.remainingTicks);
		output.putBoolean("PendingEject", this.pendingEject);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.remainingTicks = input.getIntOr("RemainingTicks", 0);
		this.pendingEject = input.getBooleanOr("PendingEject", false);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>("Actions", 0, test -> PlayState.STOP)
				.triggerableAnim(ANIM_EMPTY, EMPTY_ANIMATION)
				.triggerableAnim(ANIM_RUN, RUN_ANIMATION));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.geoCache;
	}
}
