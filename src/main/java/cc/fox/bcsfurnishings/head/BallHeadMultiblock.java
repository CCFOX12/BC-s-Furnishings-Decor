package cc.fox.bcsfurnishings.head;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public final class BallHeadMultiblock {
	public static final float GIANT_SCALE = 4.5F;
	private static final VoxelShape GIANT_FULL_BOX = Shapes.box(-0.625, 0.0, -0.625, 1.625, 2.25, 1.625);
	private static final VoxelShape[][][] COLLISION_SLICES = new VoxelShape[3][3][3];
	private static final VoxelShape[][][] OUTLINE_SLICES = new VoxelShape[3][3][3];
	private static final ThreadLocal<Boolean> MUTATING = ThreadLocal.withInitial(() -> Boolean.FALSE);

	static {
		for (int lx = -1; lx <= 1; lx++) {
			for (int ly = 0; ly <= 2; ly++) {
				for (int lz = -1; lz <= 1; lz++) {
					double minX = lx == -1 ? 6.0 : 0.0;
					double maxX = lx == 1 ? 10.0 : 16.0;
					double minY = 0.0;
					double maxY = ly == 2 ? 4.0 : 16.0;
					double minZ = lz == -1 ? 6.0 : 0.0;
					double maxZ = lz == 1 ? 10.0 : 16.0;
					COLLISION_SLICES[lx + 1][ly][lz + 1] = Block.box(minX, minY, minZ, maxX, maxY, maxZ);
					OUTLINE_SLICES[lx + 1][ly][lz + 1] = GIANT_FULL_BOX.move(-lx, -ly, -lz);
				}
			}
		}
	}

	private BallHeadMultiblock() {
	}

	public static boolean isMutating() {
		return Boolean.TRUE.equals(MUTATING.get());
	}

	public static BlockPos resolveMasterPos(BlockGetter level, BlockPos pos, BlockState state) {
		if (!state.hasProperty(BallHeadBlock.GIANT_ROLE)) {
			return pos;
		}
		if (state.getValue(BallHeadBlock.GIANT_ROLE) == GiantBallRole.MASTER) {
			return pos;
		}
		if (level.getBlockEntity(pos) instanceof BallHeadBlockEntity be) {
			return pos.offset(be.getMasterOffset());
		}
		return pos;
	}

	public static VoxelShape outlineShape(BlockGetter level, BlockPos pos, BlockState state) {
		return sliceAt(level, pos, OUTLINE_SLICES);
	}

	public static VoxelShape collisionShape(BlockGetter level, BlockPos pos, BlockState state) {
		return sliceAt(level, pos, COLLISION_SLICES);
	}

	public static void tryAssemble(ServerLevel level, BlockPos placedPos, BlockState placedState, @Nullable LivingEntity placer) {
		if (!placedState.hasProperty(BallHeadBlock.FACING)
				|| !placedState.hasProperty(BallHeadBlock.GIANT_ROLE)
				|| placedState.getValue(BallHeadBlock.FACING) != Direction.UP
				|| placedState.getValue(BallHeadBlock.GIANT_ROLE) != GiantBallRole.SINGLE
				|| (placer != null && placer.isShiftKeyDown())) {
			return;
		}
		Block expected = placedState.getBlock();
		for (int dy = -2; dy <= 0; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					BlockPos masterPos = placedPos.offset(dx, dy, dz);
					if (!isCompleteCube(level, masterPos, expected)) {
						continue;
					}
					int rawRot = placedState.getValue(BallHeadBlock.ROTATION);
					int cardinalRot = (((rawRot + 2) / 4) & 3) * 4;
					assembleAt(level, masterPos, expected, cardinalRot);
					playAssembleFeedback(level, masterPos, placedState);
					return;
				}
			}
		}
	}

	public static void disassemble(ServerLevel level, BlockPos masterPos, BlockPos brokenPos, Block expectedBlock) {
		boolean restoredAny = false;
		Boolean previous = MUTATING.get();
		MUTATING.set(Boolean.TRUE);
		try {
			for (int ly = 0; ly <= 2; ly++) {
				for (int lx = -1; lx <= 1; lx++) {
					for (int lz = -1; lz <= 1; lz++) {
						BlockPos p = masterPos.offset(lx, ly, lz);
						if (p.equals(brokenPos)) {
							continue;
						}
						BlockState state = level.getBlockState(p);
						if (state.getBlock() != expectedBlock
								|| !state.hasProperty(BallHeadBlock.GIANT_ROLE)
								|| state.getValue(BallHeadBlock.GIANT_ROLE) == GiantBallRole.SINGLE) {
							continue;
						}
						if (!belongsToMaster(level, p, state, masterPos)) {
							continue;
						}
						BlockState restored = state
								.setValue(BallHeadBlock.GIANT_ROLE, GiantBallRole.SINGLE)
								.setValue(BallHeadBlock.FACING, Direction.UP);
						level.setBlock(p, restored, Block.UPDATE_ALL);
						if (level.getBlockEntity(p) instanceof BallHeadBlockEntity be) {
							be.setMasterOffset(BlockPos.ZERO);
							level.sendBlockUpdated(p, restored, restored, Block.UPDATE_CLIENTS);
						}
						restoredAny = true;
					}
				}
			}
		} finally {
			MUTATING.set(previous);
		}
		if (restoredAny) {
			playDisassembleFeedback(level, brokenPos, expectedBlock);
		}
	}

	private static VoxelShape sliceAt(BlockGetter level, BlockPos pos, VoxelShape[][][] slices) {
		if (!(level.getBlockEntity(pos) instanceof BallHeadBlockEntity be)) {
			return BallHeadBlock.FLOOR;
		}
		BlockPos offset = be.getMasterOffset();
		int lx = -offset.getX();
		int ly = -offset.getY();
		int lz = -offset.getZ();
		if (lx < -1 || lx > 1 || ly < 0 || ly > 2 || lz < -1 || lz > 1) {
			return BallHeadBlock.FLOOR;
		}
		return slices[lx + 1][ly][lz + 1];
	}

	private static boolean isCompleteCube(ServerLevel level, BlockPos masterPos, Block expected) {
		for (int ly = 0; ly <= 2; ly++) {
			for (int lx = -1; lx <= 1; lx++) {
				for (int lz = -1; lz <= 1; lz++) {
					BlockState state = level.getBlockState(masterPos.offset(lx, ly, lz));
					if (state.getBlock() != expected
							|| !state.hasProperty(BallHeadBlock.FACING)
							|| !state.hasProperty(BallHeadBlock.GIANT_ROLE)
							|| state.getValue(BallHeadBlock.FACING) != Direction.UP
							|| state.getValue(BallHeadBlock.GIANT_ROLE) != GiantBallRole.SINGLE) {
						return false;
					}
				}
			}
		}
		return true;
	}

	private static void assembleAt(ServerLevel level, BlockPos masterPos, Block expected, int cardinalRot) {
		Boolean previous = MUTATING.get();
		MUTATING.set(Boolean.TRUE);
		try {
			for (int ly = 0; ly <= 2; ly++) {
				for (int lx = -1; lx <= 1; lx++) {
					for (int lz = -1; lz <= 1; lz++) {
						BlockPos p = masterPos.offset(lx, ly, lz);
						boolean master = lx == 0 && ly == 0 && lz == 0;
						GiantBallRole role = master ? GiantBallRole.MASTER : GiantBallRole.PART;
						BlockState current = level.getBlockState(p);
						if (current.getBlock() != expected) {
							continue;
						}
						BlockState next = current
								.setValue(BallHeadBlock.GIANT_ROLE, role)
								.setValue(BallHeadBlock.FACING, Direction.UP)
								.setValue(BallHeadBlock.ROTATION, cardinalRot);
						level.setBlock(p, next, Block.UPDATE_ALL);
						if (level.getBlockEntity(p) instanceof BallHeadBlockEntity be) {
							be.setMasterOffset(master ? BlockPos.ZERO : masterPos.subtract(p));
							level.sendBlockUpdated(p, next, next, Block.UPDATE_CLIENTS);
						}
					}
				}
			}
		} finally {
			MUTATING.set(previous);
		}
	}

	private static boolean belongsToMaster(ServerLevel level, BlockPos p, BlockState state, BlockPos masterPos) {
		GiantBallRole role = state.getValue(BallHeadBlock.GIANT_ROLE);
		if (role == GiantBallRole.MASTER) {
			return p.equals(masterPos);
		}
		BlockEntity blockEntity = level.getBlockEntity(p);
		if (!(blockEntity instanceof BallHeadBlockEntity be)) {
			return false;
		}
		return p.offset(be.getMasterOffset()).equals(masterPos);
	}

	private static void playAssembleFeedback(ServerLevel level, BlockPos masterPos, BlockState placedState) {
		level.playSound(null, masterPos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0F, 0.85F);
		level.playSound(null, masterPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F, 1.15F);
		BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, placedState);
		double minX = masterPos.getX() - 0.625;
		double maxX = masterPos.getX() + 1.625;
		double minZ = masterPos.getZ() - 0.625;
		double maxZ = masterPos.getZ() + 1.625;
		double y = masterPos.getY() + 0.05;
		for (int i = 0; i < 6; i++) {
			double t = (i + 0.5) / 6.0;
			double x = minX + (maxX - minX) * t;
			double z = minZ + (maxZ - minZ) * t;
			level.sendParticles(particle, x, y, minZ, 1, 0.0, 0.02, 0.0, 0.02);
			level.sendParticles(particle, x, y, maxZ, 1, 0.0, 0.02, 0.0, 0.02);
			level.sendParticles(particle, minX, y, z, 1, 0.0, 0.02, 0.0, 0.02);
			level.sendParticles(particle, maxX, y, z, 1, 0.0, 0.02, 0.0, 0.02);
		}
	}

	private static void playDisassembleFeedback(ServerLevel level, BlockPos brokenPos, Block expectedBlock) {
		BlockState particleState = expectedBlock.defaultBlockState();
		level.playSound(null, brokenPos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.45F, 1.15F);
		BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, particleState);
		double x = brokenPos.getX() + 0.5;
		double y = brokenPos.getY() + 0.5;
		double z = brokenPos.getZ() + 0.5;
		level.sendParticles(particle, x, y, z, 8, 0.25, 0.25, 0.25, 0.02);
	}
}
