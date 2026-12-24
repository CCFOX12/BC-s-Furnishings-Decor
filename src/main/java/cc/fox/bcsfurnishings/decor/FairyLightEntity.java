package cc.fox.bcsfurnishings.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FairyLightEntity extends Entity {
	private static final double SHEET_THICKNESS = 0.0625;
	private static final EntityDataAccessor<Byte> DATA_COLOR =
			SynchedEntityData.defineId(FairyLightEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Direction> DATA_FACING =
			SynchedEntityData.defineId(FairyLightEntity.class, EntityDataSerializers.DIRECTION);
	private static final EntityDataAccessor<BlockPos> DATA_ATTACH_POS =
			SynchedEntityData.defineId(FairyLightEntity.class, EntityDataSerializers.BLOCK_POS);

	public FairyLightEntity(EntityType<? extends FairyLightEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
		this.blocksBuilding = false;
		this.setNoGravity(true);
	}

	public FairyLightEntity(Level level, BlockPos attachPos, Direction facing, FairyLightColor color) {
		this(DecorBlocks.FAIRY_LIGHT_ENTITY, level);
		this.setColor(color);
		this.setFacing(facing);
		this.setAttachPos(attachPos);
		this.setPos(attachPos.getX() + 0.5, attachPos.getY() + 0.5, attachPos.getZ() + 0.5);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_COLOR, (byte) 0);
		builder.define(DATA_FACING, Direction.SOUTH);
		builder.define(DATA_ATTACH_POS, BlockPos.ZERO);
	}

	public FairyLightColor getColor() {
		return FairyLightColor.fromOrdinal(this.entityData.get(DATA_COLOR));
	}

	public void setColor(FairyLightColor color) {
		this.entityData.set(DATA_COLOR, (byte) color.ordinal());
	}

	public Direction getFacing() {
		return this.entityData.get(DATA_FACING);
	}

	public void setFacing(Direction facing) {
		this.entityData.set(DATA_FACING, facing);
	}

	public BlockPos getAttachPos() {
		return this.entityData.get(DATA_ATTACH_POS);
	}

	public void setAttachPos(BlockPos attachPos) {
		this.entityData.set(DATA_ATTACH_POS, attachPos);
	}

	protected void recalculateBoundingBox() {
		BlockPos pos = this.getAttachPos();
		this.setPosRaw(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		this.setOldPosAndRot();
		this.setBoundingBox(sheetBox(pos, this.getFacing()));
	}

	@Override
	protected AABB makeBoundingBox(Vec3 position) {
		return sheetBox(this.getAttachPos(), this.getFacing());
	}

	private static AABB sheetBox(BlockPos pos, Direction facing) {
		double x0 = pos.getX();
		double y0 = pos.getY();
		double z0 = pos.getZ();
		double x1 = x0 + 1.0;
		double y1 = y0 + 1.0;
		double z1 = z0 + 1.0;
		return switch (facing) {
			case SOUTH -> new AABB(x0, y0, z0, x1, y1, z0 + SHEET_THICKNESS);
			case NORTH -> new AABB(x0, y0, z1 - SHEET_THICKNESS, x1, y1, z1);
			case EAST -> new AABB(x0, y0, z0, x0 + SHEET_THICKNESS, y1, z1);
			case WEST -> new AABB(x1 - SHEET_THICKNESS, y0, z0, x1, y1, z1);
			case UP -> new AABB(x0, y0, z0, x1, y0 + SHEET_THICKNESS, z1);
			case DOWN -> new AABB(x0, y1 - SHEET_THICKNESS, z0, x1, y1, z1);
		};
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		if (DATA_FACING.equals(key) || DATA_ATTACH_POS.equals(key)) {
			this.recalculateBoundingBox();
		}
		super.onSyncedDataUpdated(key);
	}

	@Override
	public void tick() {
		if (this.level() instanceof ServerLevel) {
			this.checkBelowWorld();
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (this.isRemoved()) {
			return false;
		}
		boolean playerHit = source.getDirectEntity() instanceof Player || source.isCreativePlayer();
		boolean explosion = source.is(DamageTypeTags.IS_EXPLOSION);
		if (!playerHit && !explosion) {
			return false;
		}
		if (playerHit && source.getEntity() instanceof Player player
				&& (!player.getAbilities().mayBuild
				|| (player instanceof ServerPlayer serverPlayer && !serverPlayer.mayInteract(level, this.getAttachPos())))) {
			return false;
		}
		this.playSound(SoundEvents.RESIN_BREAK, 1.0F, 1.0F);
		if (!(source.getEntity() instanceof Player player && player.hasInfiniteMaterials())) {
			this.spawnAtLocation(level, new ItemStack(this.getColor().item()));
		}
		this.discard();
		return true;
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		return InteractionResult.PASS;
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	public boolean canBeCollidedWith(Entity entity) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(this.getColor().item());
	}

	@Override
	protected Component getTypeName() {
		return Component.translatable("block.bcs_furnishings." + this.getColor().id());
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distSq) {
		return distSq < 4096.0;
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
		return super.getAddEntityPacket(serverEntity);
	}

	@Override
	public void recreateFromPacket(ClientboundAddEntityPacket packet) {
		super.recreateFromPacket(packet);
		this.entityData.set(DATA_ATTACH_POS, BlockPos.containing(packet.getX(), packet.getY(), packet.getZ()));
		this.recalculateBoundingBox();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putString("Color", this.getColor().getSerializedName());
		output.putString("Facing", this.getFacing().getSerializedName());
		output.store("AttachPos", BlockPos.CODEC, this.getAttachPos());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		this.setColor(FairyLightColor.bySerializedName(input.getStringOr("Color", "red")));
		Direction facing = Direction.byName(input.getStringOr("Facing", "south"));
		this.setFacing(facing != null ? facing : Direction.SOUTH);
		input.read("AttachPos", BlockPos.CODEC).ifPresent(this::setAttachPos);
		this.recalculateBoundingBox();
	}
}
