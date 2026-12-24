package cc.fox.bcsfurnishings.decor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LeadItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class FenceLeadKnotEntity extends BlockAttachedEntity {
	public static final double OFFSET_Y = 0.375;
	public static final double ROPE_ATTACH_OFFSET_Y = 0.2;
	public static final double MAX_SPAN = 16.0;
	public static final double MAX_HOLD_DISTANCE = 17.0;
	public static final int MAX_LINKS_PER_KNOT = 12;

	private static final EntityDataAccessor<String> DATA_LINKS =
			SynchedEntityData.defineId(FenceLeadKnotEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<String> DATA_HOLDERS =
			SynchedEntityData.defineId(FenceLeadKnotEntity.class, EntityDataSerializers.STRING);

	private final List<BlockPos> linkedFences = new ArrayList<>();
	private final List<PendingHolder> pendingHolders = new ArrayList<>();
	private List<BlockPos> syncedLinks = List.of();
	private int[] syncedHolderIds = new int[0];
	private boolean linksSevered;
	private int fastCheckTicks;
	private int partnerAuditTicks;
	private boolean clientHasVanillaKnot;
	private boolean clientVanillaKnotChecked;
	private int clientVanillaCheckTicks;
	private @Nullable AABB cachedStaticCullingBox;

	public FenceLeadKnotEntity(EntityType<? extends FenceLeadKnotEntity> type, Level level) {
		super(type, level);
		this.fastCheckTicks = this.random.nextInt(20);
		this.clientVanillaCheckTicks = this.random.nextInt(10);
		this.partnerAuditTicks = this.random.nextInt(100);
	}

	public FenceLeadKnotEntity(Level level, BlockPos blockPos) {
		super(DecorBlocks.FENCE_LEAD_KNOT, level, blockPos);
		this.setPos(blockPos.getX(), blockPos.getY(), blockPos.getZ());
		this.fastCheckTicks = this.random.nextInt(20);
		this.clientVanillaCheckTicks = this.random.nextInt(10);
		this.partnerAuditTicks = this.random.nextInt(100);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_LINKS, "");
		builder.define(DATA_HOLDERS, "");
	}

	@Override
	protected void recalculateBoundingBox() {
		this.setPosRaw(this.pos.getX() + 0.5, this.pos.getY() + OFFSET_Y, this.pos.getZ() + 0.5);
		double halfWidth = this.getType().getWidth() / 2.0;
		double height = this.getType().getHeight();
		this.setBoundingBox(new AABB(
				this.getX() - halfWidth,
				this.getY(),
				this.getZ() - halfWidth,
				this.getX() + halfWidth,
				this.getY() + height,
				this.getZ() + halfWidth));
		this.cachedStaticCullingBox = null;
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
		return new ClientboundAddEntityPacket(this, 0, this.getPos());
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distSq) {
		return distSq < 4096.0;
	}

	@Override
	public boolean survives() {
		return this.level().getBlockState(this.pos).is(BlockTags.FENCES);
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(Items.LEAD);
	}

	public Vec3 getRopeAttachPos() {
		return new Vec3(
				this.pos.getX() + 0.5,
				this.pos.getY() + OFFSET_Y + ROPE_ATTACH_OFFSET_Y,
				this.pos.getZ() + 0.5);
	}

	public List<BlockPos> getSyncedLinks() {
		return this.syncedLinks;
	}

	public int[] getSyncedHolderIds() {
		return this.syncedHolderIds;
	}

	public boolean hasSyncedHolder(int entityId) {
		for (int holderId : this.syncedHolderIds) {
			if (holderId == entityId) {
				return true;
			}
		}
		return false;
	}

	public static @Nullable FenceLeadKnotEntity findAt(Level level, BlockPos pos) {
		for (FenceLeadKnotEntity knot : level.getEntitiesOfClass(FenceLeadKnotEntity.class, new AABB(pos).inflate(0.5))) {
			if (knot.getPos().equals(pos) && !knot.isRemoved()) {
				return knot;
			}
		}
		return null;
	}

	public static FenceLeadKnotEntity getOrCreate(ServerLevel level, BlockPos pos) {
		FenceLeadKnotEntity existing = findAt(level, pos);
		if (existing != null) {
			return existing;
		}
		FenceLeadKnotEntity created = new FenceLeadKnotEntity(level, pos);
		level.addFreshEntity(created);
		return created;
	}

	public boolean hasLink(BlockPos other) {
		return this.linkedFences.contains(other);
	}

	public boolean isLinkLimitReached() {
		return this.linkedFences.size() >= MAX_LINKS_PER_KNOT;
	}

	public boolean hasCachedVanillaKnot() {
		return this.clientHasVanillaKnot;
	}

	public AABB getStaticCullingBox() {
		AABB cached = this.cachedStaticCullingBox;
		if (cached != null) {
			return cached;
		}
		AABB box = this.getBoundingBox();
		long selfKey = this.getPos().asLong();
		for (BlockPos otherPos : this.getSyncedLinks()) {
			if (selfKey < otherPos.asLong()) {
				box = box.minmax(new AABB(otherPos).inflate(0.5));
			}
		}
		box = box.expandTowards(0.0, -0.6, 0.0);
		this.cachedStaticCullingBox = box;
		return box;
	}

	public void addLink(BlockPos other) {
		if (other.equals(this.pos) || this.linkedFences.contains(other) || this.linkedFences.size() >= MAX_LINKS_PER_KNOT) {
			return;
		}
		this.linkedFences.add(other);
		this.syncLinks();
	}

	public boolean removeLink(BlockPos other) {
		if (!this.linkedFences.remove(other)) {
			return false;
		}
		this.syncLinks();
		this.discardIfIdle();
		return true;
	}

	public void addPendingHolder(ServerPlayer player, boolean refundOnCancel) {
		this.pendingHolders.removeIf(holder -> holder.playerId().equals(player.getUUID()));
		this.pendingHolders.add(new PendingHolder(player.getUUID(), player.getId(), refundOnCancel));
		this.syncHolders();
	}

	public boolean removePendingHolder(UUID playerId) {
		boolean removed = this.pendingHolders.removeIf(holder -> holder.playerId().equals(playerId));
		if (removed) {
			this.syncHolders();
			this.discardIfIdle();
		}
		return removed;
	}

	boolean hasPendingHolder(UUID playerId) {
		for (PendingHolder holder : this.pendingHolders) {
			if (holder.playerId().equals(playerId)) {
				return true;
			}
		}
		return false;
	}

	public void severAllLinks(ServerLevel level, boolean dropFenceLeads) {
		if (this.linksSevered) {
			return;
		}
		this.linksSevered = true;
		List<BlockPos> links = new ArrayList<>(this.linkedFences);
		List<PendingHolder> holders = new ArrayList<>(this.pendingHolders);
		this.linkedFences.clear();
		this.pendingHolders.clear();
		this.syncLinks();
		this.syncHolders();
		for (BlockPos otherPos : links) {
			if (level.isLoaded(otherPos)) {
				FenceLeadKnotEntity other = findAt(level, otherPos);
				if (other != null) {
					other.removeLink(this.pos);
				}
			}
			if (dropFenceLeads) {
				this.spawnLeadAtAttach(level);
			}
		}
		for (PendingHolder holder : holders) {
			FenceLeadManager.clearPendingFor(holder.playerId());
			if (holder.refundOnCancel()) {
				this.refundOrDrop(level, holder.playerId());
			}
		}
	}

	@Override
	public void dropItem(ServerLevel serverLevel, @Nullable Entity breaker) {
		boolean dropLeads = !(breaker instanceof Player player && player.hasInfiniteMaterials());
		this.severAllLinks(serverLevel, dropLeads);
		this.playSound(SoundEvents.LEAD_UNTIED, 1.0F, 1.0F);
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (hand == InteractionHand.OFF_HAND && !stack.is(Items.LEAD) && !stack.is(Items.SHEARS)) {
			return InteractionResult.PASS;
		}
		if (this.level().isClientSide()) {
			boolean pulling = FenceLeadManager.hasLocalPending(this.level(), player);
			if (!stack.is(Items.SHEARS)
					&& !pulling
					&& !Leashable.leashableInArea(this.level(), Vec3.atCenterOf(this.pos), leashable -> leashable.getLeashHolder() == player).isEmpty()) {
				return InteractionResult.SUCCESS;
			}
			if (stack.is(Items.SHEARS)
					|| pulling && (stack.isEmpty() || stack.is(Items.LEAD))
					|| !pulling && stack.is(Items.LEAD)) {
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		}
		if (!(this.level() instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.PASS;
		}
		if (stack.is(Items.SHEARS)) {
			this.severAllLinks(serverLevel, true);
			this.discard();
			this.playSound(SoundEvents.SHEARS_SNIP, 1.0F, 1.0F);
			stack.hurtAndBreak(1, player, hand);
			return InteractionResult.SUCCESS;
		}
		if (!FenceLeadManager.hasPending(player.getUUID())
				&& !Leashable.leashableInArea(this.level(), Vec3.atCenterOf(this.pos), leashable -> leashable.getLeashHolder() == player).isEmpty()) {
			return LeadItem.bindPlayerMobs(player, serverLevel, this.pos);
		}
		return FenceLeadManager.handleFenceInteract(serverLevel, serverPlayer, hand, this.pos);
	}

	@Override
	public void tick() {
		if (this.level().isClientSide()) {
			if (!this.clientVanillaKnotChecked) {
				this.clientVanillaKnotChecked = true;
				this.clientHasVanillaKnot = hasVanillaKnotAtPos();
			} else if (++this.clientVanillaCheckTicks >= 10) {
				this.clientVanillaCheckTicks = 0;
				this.clientHasVanillaKnot = hasVanillaKnotAtPos();
			}
			return;
		}
		if (!(this.level() instanceof ServerLevel serverLevel)) {
			return;
		}
		this.checkBelowWorld();
		if (!this.pendingHolders.isEmpty()) {
			for (PendingHolder holder : List.copyOf(this.pendingHolders)) {
				ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(holder.playerId());
				boolean snapped = player == null
						|| !player.isAlive()
						|| player.level() != serverLevel
						|| player.position().distanceTo(this.getRopeAttachPos()) > MAX_HOLD_DISTANCE;
				if (!snapped) {
					continue;
				}
				this.pendingHolders.remove(holder);
				this.syncHolders();
				FenceLeadManager.clearPendingFor(holder.playerId());
				this.playSound(SoundEvents.LEAD_BREAK, 1.0F, 1.0F);
				if (holder.refundOnCancel()) {
					if (player != null && player.isAlive() && player.level() == serverLevel) {
						player.getInventory().placeItemBackInInventory(new ItemStack(Items.LEAD));
					} else {
						this.spawnLeadAtAttach(serverLevel);
					}
				}
				if (player != null && player.isAlive()) {
					player.displayClientMessage(FenceLeadManager.SNAPPED, true);
				}
			}
			if (this.discardIfIdle()) {
				return;
			}
		}
		if (++this.fastCheckTicks >= 20) {
			this.fastCheckTicks = 0;
			if (!this.survives()) {
				this.dropItem(serverLevel, null);
				this.discard();
				return;
			}
			if (!this.linkedFences.isEmpty()) {
				for (int i = this.linkedFences.size() - 1; i >= 0; i--) {
					BlockPos otherPos = this.linkedFences.get(i);
					if (!serverLevel.isLoaded(otherPos)
							|| !serverLevel.areEntitiesLoaded(ChunkPos.asLong(otherPos))
							|| serverLevel.getBlockState(otherPos).is(BlockTags.FENCES)) {
						continue;
					}
					FenceLeadKnotEntity other = findAt(serverLevel, otherPos);
					if (other != null && !other.isRemoved()) {
						continue;
					}
					this.removeLink(otherPos);
					if (this.isRemoved()) {
						return;
					}
				}
			}
		}
		if (++this.partnerAuditTicks >= 100) {
			this.partnerAuditTicks = 0;
			if (this.discardIfIdle()) {
				return;
			}
			if (!this.linkedFences.isEmpty()) {
				for (int i = this.linkedFences.size() - 1; i >= 0; i--) {
					BlockPos otherPos = this.linkedFences.get(i);
					if (!serverLevel.isLoaded(otherPos) || !serverLevel.areEntitiesLoaded(ChunkPos.asLong(otherPos))) {
						continue;
					}
					FenceLeadKnotEntity other = findAt(serverLevel, otherPos);
					if (other != null && !other.isRemoved() && other.hasLink(this.pos)) {
						continue;
					}
					this.removeLink(otherPos);
					if (this.isRemoved()) {
						return;
					}
				}
			}
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("LinkedFences", BlockPos.CODEC.listOf(), this.linkedFences);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.linkedFences.clear();
		for (BlockPos loaded : input.read("LinkedFences", BlockPos.CODEC.listOf()).orElse(List.of())) {
			if (this.linkedFences.size() >= MAX_LINKS_PER_KNOT) {
				break;
			}
			if (!loaded.equals(this.pos) && !this.linkedFences.contains(loaded)) {
				this.linkedFences.add(loaded);
			}
		}
		this.recalculateBoundingBox();
		this.syncLinks();
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_LINKS.equals(accessor)) {
			this.syncedLinks = decodeLinks(this.entityData.get(DATA_LINKS));
			this.cachedStaticCullingBox = null;
		} else if (DATA_HOLDERS.equals(accessor)) {
			this.syncedHolderIds = decodeHolders(this.entityData.get(DATA_HOLDERS));
		}
	}

	private void syncLinks() {
		this.entityData.set(DATA_LINKS, encodeLinks(this.linkedFences));
	}

	private void syncHolders() {
		this.entityData.set(DATA_HOLDERS, encodeHolders(this.pendingHolders));
	}

	private boolean hasVanillaKnotAtPos() {
		for (LeashFenceKnotEntity vanilla : this.level().getEntitiesOfClass(
				LeashFenceKnotEntity.class,
				this.getBoundingBox().inflate(0.1)
		)) {
			if (vanilla.getPos().equals(this.pos)) {
				return true;
			}
		}
		return false;
	}

	private boolean discardIfIdle() {
		if (this.linkedFences.isEmpty() && this.pendingHolders.isEmpty()) {
			this.discard();
			return true;
		}
		return false;
	}

	private void spawnLeadAtAttach(ServerLevel level) {
		this.spawnAtLocation(level, new ItemStack(Items.LEAD), this.getRopeAttachPos().subtract(this.position()));
	}

	private void refundOrDrop(ServerLevel level, UUID playerId) {
		ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerId);
		if (player != null && player.isAlive() && player.level() == level) {
			player.getInventory().placeItemBackInInventory(new ItemStack(Items.LEAD));
		} else {
			this.spawnLeadAtAttach(level);
		}
	}

	private static String encodeLinks(List<BlockPos> links) {
		if (links.isEmpty()) {
			return "";
		}
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < links.size(); i++) {
			if (i > 0) {
				builder.append(';');
			}
			builder.append(links.get(i).asLong());
		}
		return builder.toString();
	}

	private static List<BlockPos> decodeLinks(String raw) {
		if (raw.isEmpty()) {
			return List.of();
		}
		List<BlockPos> parsed = new ArrayList<>();
		int start = 0;
		while (start <= raw.length()) {
			int split = raw.indexOf(';', start);
			if (split < 0) {
				split = raw.length();
			}
			if (split > start) {
				try {
					parsed.add(BlockPos.of(Long.parseLong(raw.substring(start, split))));
				} catch (NumberFormatException ignored) {
				}
			}
			if (split == raw.length()) {
				break;
			}
			start = split + 1;
		}
		return List.copyOf(parsed);
	}

	private static String encodeHolders(List<PendingHolder> holders) {
		if (holders.isEmpty()) {
			return "";
		}
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < holders.size(); i++) {
			if (i > 0) {
				builder.append(',');
			}
			builder.append(holders.get(i).entityId());
		}
		return builder.toString();
	}

	private static int[] decodeHolders(String raw) {
		if (raw.isEmpty()) {
			return new int[0];
		}
		List<Integer> parsed = new ArrayList<>();
		int start = 0;
		while (start <= raw.length()) {
			int split = raw.indexOf(',', start);
			if (split < 0) {
				split = raw.length();
			}
			if (split > start) {
				try {
					parsed.add(Integer.parseInt(raw.substring(start, split)));
				} catch (NumberFormatException ignored) {
				}
			}
			if (split == raw.length()) {
				break;
			}
			start = split + 1;
		}
		int[] ids = new int[parsed.size()];
		for (int i = 0; i < parsed.size(); i++) {
			ids[i] = parsed.get(i);
		}
		return ids;
	}

	record PendingHolder(UUID playerId, int entityId, boolean refundOnCancel) {
	}
}
