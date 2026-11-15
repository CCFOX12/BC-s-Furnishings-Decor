package cc.fox.bcsfurnishings.notice;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class NoticePaperEntity extends HangingEntity implements GeoEntity {
	private static final EntityDataAccessor<String> DATA_TITLE =
			SynchedEntityData.defineId(NoticePaperEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<String> DATA_BODY =
			SynchedEntityData.defineId(NoticePaperEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<String> DATA_AUTHOR =
			SynchedEntityData.defineId(NoticePaperEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Integer> DATA_GENERATION =
			SynchedEntityData.defineId(NoticePaperEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<String> DATA_READERS =
			SynchedEntityData.defineId(NoticePaperEntity.class, EntityDataSerializers.STRING);
	private static final Codec<Direction> FACING_CODEC = hangingFacingCodec();
	private static final int MAX_READERS = 256;

	public static Predicate<NoticePaperEntity> clientUnread = entity -> false;

	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
	private @Nullable Set<UUID> readerCache;

	public NoticePaperEntity(EntityType<NoticePaperEntity> type, Level level) {
		super(type, level);
	}

	public NoticePaperEntity(Level level, BlockPos pos, Direction direction) {
		super(NoticeBlocks.ENTITY, level, pos);
		this.setDirection(direction);
	}

	public NoticeContent content() {
		return new NoticeContent(
				this.entityData.get(DATA_TITLE),
				this.entityData.get(DATA_BODY),
				true,
				this.entityData.get(DATA_AUTHOR),
				this.entityData.get(DATA_GENERATION)
		);
	}

	public void setContent(NoticeContent content) {
		this.entityData.set(DATA_TITLE, content.title());
		this.entityData.set(DATA_BODY, content.body());
		this.entityData.set(DATA_AUTHOR, content.author());
		this.entityData.set(DATA_GENERATION, content.generation());
	}

	public boolean hasRead(UUID uuid) {
		return this.readers().contains(uuid);
	}

	public void addReader(UUID uuid) {
		Set<UUID> readers = new LinkedHashSet<>(this.readers());
		if (readers.contains(uuid)) {
			return;
		}
		if (readers.size() >= MAX_READERS) {
			UUID oldest = readers.iterator().next();
			readers.remove(oldest);
		}
		readers.add(uuid);
		this.entityData.set(DATA_READERS, encodeReaders(readers));
		this.readerCache = readers;
	}

	public ItemStack toItem() {
		ItemStack stack = new ItemStack(NoticeBlocks.ITEM);
		NoticeContent.applySealed(stack, this.content());
		return stack;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_TITLE, "");
		builder.define(DATA_BODY, "");
		builder.define(DATA_AUTHOR, "");
		builder.define(DATA_GENERATION, 0);
		builder.define(DATA_READERS, "");
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("Facing", FACING_CODEC, this.getDirection());
		output.store("content", NoticeContent.CODEC, this.content());
		output.store("readers", UUIDUtil.CODEC.listOf(), List.copyOf(this.readers()));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		Direction facing = input.read("Facing", FACING_CODEC)
				.orElseGet(() -> Direction.fromYRot(this.getYRot()));
		if (!facing.getAxis().isHorizontal()) {
			facing = Direction.SOUTH;
		}
		this.setDirection(facing);
		input.read("content", NoticeContent.CODEC).ifPresent(this::setContent);
		List<UUID> loaded = input.read("readers", UUIDUtil.CODEC.listOf()).orElse(List.of());
		if (loaded.size() > MAX_READERS) {
			loaded = loaded.subList(loaded.size() - MAX_READERS, loaded.size());
		}
		this.entityData.set(DATA_READERS, encodeReaders(loaded));
		this.readerCache = null;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_READERS.equals(accessor)) {
			this.readerCache = null;
		}
	}

	@Override
	protected AABB calculateBoundingBox(BlockPos pos, Direction direction) {
		double minY = pos.getY();
		double maxY = pos.getY() + 14.0 / 16.0;
		return switch (direction) {
			case SOUTH -> new AABB(
					pos.getX() + 2.0 / 16.0, minY, pos.getZ(),
					pos.getX() + 14.0 / 16.0, maxY, pos.getZ() + 1.0 / 16.0);
			case NORTH -> new AABB(
					pos.getX() + 2.0 / 16.0, minY, pos.getZ() + 15.0 / 16.0,
					pos.getX() + 14.0 / 16.0, maxY, pos.getZ() + 1.0);
			case EAST -> new AABB(
					pos.getX(), minY, pos.getZ() + 2.0 / 16.0,
					pos.getX() + 1.0 / 16.0, maxY, pos.getZ() + 14.0 / 16.0);
			case WEST -> new AABB(
					pos.getX() + 15.0 / 16.0, minY, pos.getZ() + 2.0 / 16.0,
					pos.getX() + 1.0, maxY, pos.getZ() + 14.0 / 16.0);
			default -> AABB.encapsulatingFullBlocks(pos, pos);
		};
	}

	@Override
	public boolean survives() {
		return this.getDirection().getAxis().isHorizontal() && super.survives();
	}

	@Override
	public void playPlacementSound() {
		this.playSound(SoundEvents.ITEM_FRAME_PLACE, 1.0F, 1.0F);
	}

	@Override
	public void dropItem(ServerLevel level, @Nullable Entity breaker) {
		this.playSound(SoundEvents.ITEM_FRAME_BREAK, 1.0F, 1.0F);
		if (breaker instanceof Player player && player.hasInfiniteMaterials()) {
			return;
		}
		this.spawnAtLocation(level, this.toItem(), 0.0F);
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			this.addReader(serverPlayer.getUUID());
			NoticeContent content = this.content();
			ServerPlayNetworking.send(serverPlayer, new OpenNoticeReadPayload(
					this.getId(),
					content.title(),
					content.body(),
					content.author()
			));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
		return new ClientboundAddEntityPacket(this, this.getDirection().get3DDataValue(), this.getPos());
	}

	@Override
	public void recreateFromPacket(ClientboundAddEntityPacket packet) {
		super.recreateFromPacket(packet);
		this.setDirection(Direction.from3DDataValue(packet.getData()));
	}

	@Override
	public ItemStack getPickResult() {
		return this.toItem();
	}

	@Override
	public boolean isCurrentlyGlowing() {
		if (!this.level().isClientSide()) {
			return false;
		}
		return clientUnread.test(this);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(test -> PlayState.STOP));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.geoCache;
	}

	private Set<UUID> readers() {
		if (this.readerCache == null) {
			this.readerCache = decodeReaders(this.entityData.get(DATA_READERS));
		}
		return this.readerCache;
	}

	private static String encodeReaders(Iterable<UUID> readers) {
		StringBuilder builder = new StringBuilder();
		boolean first = true;
		for (UUID reader : readers) {
			if (!first) {
				builder.append(',');
			}
			first = false;
			builder.append(reader);
		}
		return builder.toString();
	}

	@SuppressWarnings("deprecation")
	private static Codec<Direction> hangingFacingCodec() {
		return Direction.LEGACY_ID_CODEC;
	}

	private static Set<UUID> decodeReaders(String raw) {
		if (raw == null || raw.isEmpty()) {
			return new LinkedHashSet<>();
		}
		Set<UUID> readers = new LinkedHashSet<>();
		for (String part : raw.split(",")) {
			if (readers.size() >= MAX_READERS) {
				break;
			}
			try {
				readers.add(UUID.fromString(part));
			} catch (IllegalArgumentException ignored) {
			}
		}
		return readers;
	}
}
