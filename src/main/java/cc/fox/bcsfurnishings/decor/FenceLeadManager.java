package cc.fox.bcsfurnishings.decor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class FenceLeadManager {
	static final Component STARTED = Component.translatable("message.bcs_furnishings.fence_lead.started");
	static final Component CANCELLED = Component.translatable("message.bcs_furnishings.fence_lead.cancelled");
	static final Component TOO_FAR = Component.translatable("message.bcs_furnishings.fence_lead.too_far");
	static final Component ALREADY_LINKED = Component.translatable("message.bcs_furnishings.fence_lead.already_linked");
	static final Component SNAPPED = Component.translatable("message.bcs_furnishings.fence_lead.snapped");
	static final Component LIMIT_REACHED = Component.translatable(
			"message.bcs_furnishings.fence_lead.limit_reached",
			FenceLeadKnotEntity.MAX_LINKS_PER_KNOT);

	private static final Map<UUID, PendingSession> PENDING = new ConcurrentHashMap<>();
	private static final double LOCAL_PENDING_RANGE = 18.0;

	private FenceLeadManager() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			BlockPos pos = hit.getBlockPos();
			if (!level.getBlockState(pos).is(BlockTags.FENCES) || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			ItemStack stack = player.getItemInHand(hand);
			if (hand == InteractionHand.OFF_HAND && !stack.is(Items.LEAD)) {
				return InteractionResult.PASS;
			}
			boolean holdingLead = stack.is(Items.LEAD);
			if (!holdingLead && !stack.isEmpty()) {
				return InteractionResult.PASS;
			}
			if (!level.isClientSide() && PENDING.get(player.getUUID()) == null && !holdingLead) {
				return InteractionResult.PASS;
			}
			if (!Leashable.leashableInArea(level, Vec3.atCenterOf(pos), leashable -> leashable.getLeashHolder() == player).isEmpty()) {
				return InteractionResult.PASS;
			}
			if (level.isClientSide()) {
				boolean pulling = hasLocalPending(level, player);
				if (pulling && (stack.isEmpty() || stack.is(Items.LEAD))) {
					return InteractionResult.SUCCESS;
				}
				if (!pulling && stack.is(Items.LEAD)) {
					return InteractionResult.SUCCESS;
				}
				return InteractionResult.PASS;
			}
			if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}
			return handleFenceInteract(serverLevel, serverPlayer, hand, pos);
		});
		UseEntityCallback.EVENT.register((player, level, hand, target, hitResult) -> {
			if (!(target instanceof LeashFenceKnotEntity vanillaKnot) || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			ItemStack stack = player.getItemInHand(hand);
			if (hand == InteractionHand.OFF_HAND && !stack.is(Items.LEAD)) {
				return InteractionResult.PASS;
			}
			if (level.isClientSide()) {
				if (hasLocalPending(level, player) && (stack.isEmpty() || stack.is(Items.LEAD))) {
					return InteractionResult.SUCCESS;
				}
				return InteractionResult.PASS;
			}
			if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}
			if (PENDING.get(player.getUUID()) == null || !(stack.isEmpty() || stack.is(Items.LEAD))) {
				return InteractionResult.PASS;
			}
			return handleFenceInteract(serverLevel, serverPlayer, hand, vanillaKnot.getPos());
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				cancelPendingOnDisconnect(handler.getPlayer()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> PENDING.clear());
	}

	public static boolean hasLocalPending(Level level, Player player) {
		AABB search = player.getBoundingBox().inflate(LOCAL_PENDING_RANGE);
		for (FenceLeadKnotEntity knot : level.getEntitiesOfClass(FenceLeadKnotEntity.class, search)) {
			if (knot.hasSyncedHolder(player.getId())) {
				return true;
			}
		}
		return false;
	}

	public static void clearPendingFor(UUID playerId) {
		PENDING.remove(playerId);
	}

	static boolean hasPending(UUID playerId) {
		return PENDING.containsKey(playerId);
	}

	public static InteractionResult handleFenceInteract(
			ServerLevel level,
			ServerPlayer player,
			InteractionHand hand,
			BlockPos pos
	) {
		ItemStack stack = player.getItemInHand(hand);
		UUID playerId = player.getUUID();
		PendingSession session = PENDING.get(playerId);
		if (session != null) {
			FenceLeadKnotEntity startKnot = validStartKnot(level, session, playerId);
			if (startKnot == null) {
				cleanupStaleSession(player, session);
			} else {
				if (!(stack.isEmpty() || stack.is(Items.LEAD))) {
					return InteractionResult.PASS;
				}
				if (pos.equals(session.startPos())) {
					startKnot.removePendingHolder(playerId);
					PENDING.remove(playerId);
					startKnot.playSound(SoundEvents.LEAD_UNTIED, 1.0F, 1.0F);
					if (session.refundOnCancel()) {
						player.getInventory().placeItemBackInInventory(new ItemStack(Items.LEAD));
					}
					player.displayClientMessage(CANCELLED, true);
					return InteractionResult.SUCCESS;
				}
				if (startKnot.hasLink(pos)) {
					player.displayClientMessage(ALREADY_LINKED, true);
					return InteractionResult.SUCCESS;
				}
				if (Math.sqrt(session.startPos().distSqr(pos)) > FenceLeadKnotEntity.MAX_SPAN) {
					player.displayClientMessage(TOO_FAR, true);
					return InteractionResult.SUCCESS;
				}
				if (startKnot.isLinkLimitReached()) {
					player.displayClientMessage(LIMIT_REACHED, true);
					return InteractionResult.SUCCESS;
				}
				FenceLeadKnotEntity existingEnd = FenceLeadKnotEntity.findAt(level, pos);
				if (existingEnd != null && existingEnd.isLinkLimitReached()) {
					player.displayClientMessage(LIMIT_REACHED, true);
					return InteractionResult.SUCCESS;
				}
				FenceLeadKnotEntity endKnot = FenceLeadKnotEntity.getOrCreate(level, pos);
				startKnot.addLink(pos);
				endKnot.addLink(session.startPos());
				startKnot.removePendingHolder(playerId);
				PENDING.remove(playerId);
				endKnot.playSound(SoundEvents.LEAD_TIED, 1.0F, 1.0F);
				level.gameEvent(GameEvent.BLOCK_ATTACH, pos, GameEvent.Context.of(player));
				return InteractionResult.SUCCESS;
			}
		}
		if (!stack.is(Items.LEAD)) {
			return InteractionResult.PASS;
		}
		if (!Leashable.leashableInArea(level, Vec3.atCenterOf(pos), leashable -> leashable.getLeashHolder() == player).isEmpty()) {
			return InteractionResult.PASS;
		}
		FenceLeadKnotEntity existingStart = FenceLeadKnotEntity.findAt(level, pos);
		if (existingStart != null && existingStart.isLinkLimitReached()) {
			player.displayClientMessage(LIMIT_REACHED, true);
			return InteractionResult.SUCCESS;
		}
		boolean refund = !player.hasInfiniteMaterials();
		if (refund) {
			stack.shrink(1);
		}
		FenceLeadKnotEntity startKnot = FenceLeadKnotEntity.getOrCreate(level, pos);
		startKnot.addPendingHolder(player, refund);
		PENDING.put(playerId, new PendingSession(level.dimension(), pos, refund));
		startKnot.playSound(SoundEvents.LEAD_TIED, 1.0F, 1.0F);
		player.displayClientMessage(STARTED, true);
		return InteractionResult.SUCCESS;
	}

	private static @Nullable FenceLeadKnotEntity validStartKnot(
			ServerLevel level,
			PendingSession session,
			UUID playerId
	) {
		if (!session.dimension().equals(level.dimension())) {
			return null;
		}
		FenceLeadKnotEntity startKnot = FenceLeadKnotEntity.findAt(level, session.startPos());
		if (startKnot == null || startKnot.isRemoved() || !startKnot.survives() || !startKnot.hasPendingHolder(playerId)) {
			return null;
		}
		return startKnot;
	}

	private static void cleanupStaleSession(ServerPlayer player, PendingSession session) {
		UUID playerId = player.getUUID();
		if (!PENDING.remove(playerId, session)) {
			return;
		}
		ServerLevel oldLevel = player.level().getServer().getLevel(session.dimension());
		boolean holderCleared = false;
		boolean knotGoneWhileQueryable = false;
		if (oldLevel != null && oldLevel.isLoaded(session.startPos()) && oldLevel.areEntitiesLoaded(ChunkPos.asLong(session.startPos()))) {
			FenceLeadKnotEntity startKnot = FenceLeadKnotEntity.findAt(oldLevel, session.startPos());
			if (startKnot != null) {
				holderCleared = startKnot.removePendingHolder(playerId);
			} else {
				knotGoneWhileQueryable = true;
			}
		} else if (oldLevel == null || !oldLevel.isLoaded(session.startPos())) {
			knotGoneWhileQueryable = true;
		}
		if (session.refundOnCancel() && (holderCleared || knotGoneWhileQueryable)) {
			player.getInventory().placeItemBackInInventory(new ItemStack(Items.LEAD));
		}
	}

	private static void cancelPendingOnDisconnect(ServerPlayer player) {
		PendingSession session = PENDING.remove(player.getUUID());
		if (session == null) {
			return;
		}
		ServerLevel level = player.level().getServer().getLevel(session.dimension());
		if (level != null) {
			FenceLeadKnotEntity startKnot = FenceLeadKnotEntity.findAt(level, session.startPos());
			if (startKnot != null) {
				startKnot.removePendingHolder(player.getUUID());
			}
		}
		if (session.refundOnCancel()) {
			player.getInventory().placeItemBackInInventory(new ItemStack(Items.LEAD));
		}
	}

	private record PendingSession(ResourceKey<Level> dimension, BlockPos startPos, boolean refundOnCancel) {
	}
}
