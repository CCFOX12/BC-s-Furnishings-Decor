package cc.fox.bcsfurnishings.client.dance;

import cc.fox.bcsfurnishings.client.dance.style.DanceStyle;
import cc.fox.bcsfurnishings.dance.DanceMotionProfile;
import cc.fox.bcsfurnishings.dance.DanceSyncS2CPayload;
import cc.fox.bcsfurnishings.head.BallHeadBlock;
import cc.fox.bcsfurnishings.head.GiantBallRole;
import cc.fox.bcsfurnishings.head.BallTags;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.constant.dataticket.DataTicket;

public final class DanceManager {
	public static final DataTicket<DancePose> DANCE_POSE = DataTicket.create("bcs_dance_pose", DancePose.class);

	private static final double CHUNK_WAIT_SEC = 5.0;
	private static final double HAS_RECORD_GRACE_SEC = 2.0;
	private static final double SYNC_DEBOUNCE_SEC = 1.0;
	private static final long NANOS_PER_TICK = 50_000_000L;
	private static final double FALLBACK_DURATION_SEC = 600.0;

	private static final Map<BlockPos, DanceSession> SESSIONS = new HashMap<>();
	private static final Map<BlockPos, DanceBinding> BINDINGS = new HashMap<>();
	private static ClientLevel lastLevel;

	private DanceManager() {
	}

	private static void ensureLevel(ClientLevel level) {
		if (level != lastLevel) {
			clear();
			lastLevel = level;
		}
	}

	public static void onPlay(Holder<JukeboxSong> song, BlockPos pos) {
		onPlay(song, pos, false);
	}

	public static void onPlay(Holder<JukeboxSong> song, BlockPos pos, boolean delayedAudio) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		ensureLevel(level);
		if (level == null) {
			return;
		}
		ResourceKey<JukeboxSong> songKey = song.unwrapKey().orElse(null);
		if (songKey == null) {
			return;
		}
		DanceChart chart = DanceCharts.get(songKey.identifier());
		if (chart == null) {
			return;
		}
		BlockPos key = pos.immutable();
		DanceSession existing = SESSIONS.get(key);
		if (existing != null && existing.songKey.equals(songKey)) {
			long nowNanos = System.nanoTime();
			boolean paused = minecraft.isPaused();
			if (existing.elapsedSec(nowNanos, paused) < existing.durationSec - 2.0) {
				return;
			}
		}
		double durationSec = song.value().lengthInSeconds() + DanceMotionProfile.SONG_END_PADDING_SEC;
		double delay = delayedAudio && chart.scrambleInSec() > 0.0 ? chart.scrambleInSec() : 0.0;
		DanceSession session = new DanceSession(key, System.nanoTime(), durationSec, songKey, chart, delay);
		if (minecraft.isPaused()) {
			session.elapsedSec(System.nanoTime(), true);
		}
		SESSIONS.put(key, session);
		retargetBindings(key, session);
	}

	public static boolean hasCompleteRing(ClientLevel level, BlockPos jukeboxPos) {
		return level != null && jukeboxPos != null && anyRingComplete(level, jukeboxPos);
	}

	public static void onStop(BlockPos pos) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		ensureLevel(level);
		if (level == null) {
			return;
		}
		BlockPos key = pos.immutable();
		JukeboxCatchupAudio.stop(level, key);
		exitSession(key);
		SESSIONS.remove(key);
	}

	public static void onServerSync(DanceSyncS2CPayload payload) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		ensureLevel(level);
		if (level == null) {
			return;
		}
		if (!payload.playing()) {
			onStop(payload.jukeboxPos());
			return;
		}
		Identifier songId = payload.songId().orElse(null);
		if (songId == null) {
			return;
		}
		DanceChart chart = DanceCharts.get(songId);
		if (chart == null) {
			return;
		}
		ResourceKey<JukeboxSong> songKey = ResourceKey.create(Registries.JUKEBOX_SONG, songId);
		BlockPos key = payload.jukeboxPos().immutable();
		long nowNanos = System.nanoTime();
		boolean paused = minecraft.isPaused();
		DanceSession existing = SESSIONS.get(key);
		if (existing != null && existing.songKey.equals(songKey)) {
			double local = existing.elapsedSec(nowNanos, paused);
			double remote = payload.ticksSinceSongStarted() / 20.0;
			if (Math.abs(local - remote) <= SYNC_DEBOUNCE_SEC) {
				double musicElapsed = existing.musicElapsedSec(nowNanos, paused);
				if (!existing.audioStarted && musicElapsed < 0.0) {
					return;
				}
				if (existing.audioStarted || musicElapsed >= 0.0) {
					long seekTicks = Math.max(0L, Math.round(musicElapsed * 20.0));
					startCatchup(level, songKey, key, seekTicks);
					existing.audioStarted = true;
				}
				return;
			}
		}
		double durationSec = durationSec(level, songKey, chart);
		long startNanos = nowNanos - payload.ticksSinceSongStarted() * NANOS_PER_TICK;
		double delay = 0.0;
		if (chart.scrambleInSec() > 0.0 && anyRingComplete(level, key)) {
			delay = chart.scrambleInSec();
		}
		DanceSession session = new DanceSession(key, startNanos, durationSec, songKey, chart, delay);
		if (paused) {
			session.elapsedSec(nowNanos, true);
		}
		SESSIONS.put(key, session);
		retargetBindings(key, session);
		double musicElapsed = session.musicElapsedSec(nowNanos, paused);
		if (musicElapsed >= 0.0) {
			long seekTicks = Math.max(0L, Math.round(musicElapsed * 20.0));
			startCatchup(level, songKey, key, seekTicks);
			session.audioStarted = true;
		}
	}

	public static void clear() {
		if (lastLevel != null) {
			JukeboxCatchupAudio.stopAll(lastLevel);
		}
		SESSIONS.clear();
		BINDINGS.clear();
		lastLevel = null;
	}

	public static boolean hasAnyActiveBinding() {
		return !BINDINGS.isEmpty();
	}

	public static @Nullable DancePose solveFor(BlockPos homePos, float partialTick, float nativeYawRad) {
		DanceBinding binding = BINDINGS.get(homePos);
		if (binding == null) {
			return null;
		}
		Minecraft minecraft = Minecraft.getInstance();
		return DancePoseSolver.solve(binding, System.nanoTime(), minecraft.isPaused(), partialTick, nativeYawRad);
	}

	public static void onChartsReloaded() {
		for (DanceSession session : List.copyOf(SESSIONS.values())) {
			DanceChart next = DanceCharts.get(session.songKey.identifier());
			if (next == null) {
				exitSession(session.jukeboxPos);
				SESSIONS.remove(session.jukeboxPos);
			} else {
				session.chart = next;
			}
		}
		for (DanceBinding binding : List.copyOf(BINDINGS.values())) {
			if (binding.phase == DanceBinding.Phase.EXITING) {
				continue;
			}
			if (binding.session != null && binding.session.chart != null) {
				binding.chart = binding.session.chart;
			}
		}
	}

	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		ensureLevel(level);
		if (level == null) {
			return;
		}
		if (SESSIONS.isEmpty() && BINDINGS.isEmpty()) {
			return;
		}
		long nowNanos = System.nanoTime();
		boolean paused = minecraft.isPaused();

		for (BlockPos home : List.copyOf(BINDINGS.keySet())) {
			DanceBinding binding = BINDINGS.get(home);
			if (binding == null) {
				continue;
			}
			BlockState homeState = level.getBlockState(home);
			Identifier id = BuiltInRegistries.BLOCK.getKey(homeState.getBlock());
			if (!homeState.is(BallTags.BLOCKS)
					|| homeState.getValue(BallHeadBlock.FACING) != Direction.UP
					|| homeState.getValue(BallHeadBlock.GIANT_ROLE) != GiantBallRole.SINGLE
					|| (binding.blockId != null && !binding.blockId.equals(id))) {
				BINDINGS.remove(home);
				continue;
			}
			if (binding.phase == DanceBinding.Phase.EXITING) {
				if (binding.scrambleExit) {
					if (!paused) {
						binding.prevExitProgress = binding.currExitProgress;
						int ticks = Math.max(1, binding.exitDurationTicks);
						binding.currExitProgress = Math.min(1.0F, binding.currExitProgress + 1.0F / ticks);
						ScrambleTransition.tickParticles(level, binding, binding.prevScrambleFrac, binding.currExitProgress, false);
						binding.prevScrambleFrac = binding.currExitProgress;
					}
					if (binding.currExitProgress >= 1.0F) {
						BINDINGS.remove(home);
					}
					continue;
				}
				binding.prevWeight = binding.currWeight;
				binding.currWeight = (float) Math.max(0.0, binding.currWeight - 1.0 / DanceMotionProfile.TRANSITION_TICKS);
				if (binding.currWeight <= 0.0F) {
					BINDINGS.remove(home);
				}
			}
		}

		List<DanceSession> completeRings = new ArrayList<>();
		for (DanceSession session : List.copyOf(SESSIONS.values())) {
			double elapsed = session.elapsedSec(nowNanos, paused);
			if (elapsed > session.durationSec) {
				exitSession(session.jukeboxPos);
				SESSIONS.remove(session.jukeboxPos);
				continue;
			}
			boolean chunkLoaded = level.isLoaded(session.jukeboxPos);
			if (!session.seenChunkLoaded) {
				if (chunkLoaded) {
					session.seenChunkLoaded = true;
				} else if (session.ageSec(nowNanos, paused) > CHUNK_WAIT_SEC) {
					exitSession(session.jukeboxPos);
					SESSIONS.remove(session.jukeboxPos);
				}
				if (!session.seenChunkLoaded) {
					continue;
				}
			} else if (!chunkLoaded) {
				exitSession(session.jukeboxPos);
				SESSIONS.remove(session.jukeboxPos);
				continue;
			}
			BlockState jukeboxState = level.getBlockState(session.jukeboxPos);
			boolean hasRecord = jukeboxState.is(Blocks.JUKEBOX) && jukeboxState.getValue(JukeboxBlock.HAS_RECORD);
			if (!hasRecord) {
				if (session.ageSec(nowNanos, paused) < HAS_RECORD_GRACE_SEC) {
					continue;
				}
				exitSession(session.jukeboxPos);
				SESSIONS.remove(session.jukeboxPos);
				continue;
			}
			if (anyRingComplete(level, session.jukeboxPos)) {
				completeRings.add(session);
			} else {
				exitSession(session.jukeboxPos);
			}
		}

		completeRings.sort(Comparator
				.comparingLong((DanceSession session) -> session.startNanos)
				.thenComparingLong(session -> session.jukeboxPos.asLong()));

		Set<BlockPos> claimed = new HashSet<>();
		for (DanceSession session : completeRings) {
			startDelayedAudioIfDue(level, session, paused, nowNanos);
			int minHomeY = Integer.MAX_VALUE;
			int maxHomeY = Integer.MIN_VALUE;
			boolean claimedThisSession = false;
			for (int dy : DanceMotionProfile.HOME_DY) {
				if (!ringComplete(level, session.jukeboxPos, dy)) {
					continue;
				}
				boolean conflict = false;
				BlockPos[] homes = new BlockPos[8];
				for (int slot = 0; slot < 8; slot++) {
					homes[slot] = homeAt(session.jukeboxPos, slot, dy);
					if (claimed.contains(homes[slot])) {
						conflict = true;
						break;
					}
				}
				if (conflict) {
					continue;
				}
				for (int slot = 0; slot < 8; slot++) {
					claimHome(level, session, homes[slot], slot, nowNanos, paused);
					claimed.add(homes[slot]);
					int homeY = homes[slot].getY();
					if (homeY < minHomeY) {
						minHomeY = homeY;
					}
					if (homeY > maxHomeY) {
						maxHomeY = homeY;
					}
					claimedThisSession = true;
				}
			}
			if (!paused && claimedThisSession && session.audioStarted) {
				DanceAmbientParticles.tick(minecraft, level, session.jukeboxPos, minHomeY, maxHomeY);
			}
		}

		for (DanceBinding binding : List.copyOf(BINDINGS.values())) {
			if (binding.phase != DanceBinding.Phase.EXITING && !claimed.contains(binding.homePos)) {
				beginExit(binding, nowNanos, paused);
			}
		}

		for (BlockPos home : claimed) {
			DanceBinding binding = BINDINGS.get(home);
			if (binding == null || binding.phase == DanceBinding.Phase.EXITING) {
				continue;
			}
			boolean scramblingIn = binding.session != null
					&& binding.session.audioDelaySec > 0.0
					&& binding.session.musicElapsedSec(nowNanos, paused) < 0.0;
			if (scramblingIn) {
				binding.prevWeight = 1.0F;
				binding.currWeight = 1.0F;
				binding.phase = DanceBinding.Phase.DANCING;
				if (!paused) {
					double u = DanceMotionProfile.clamp01(
							binding.session.elapsedSec(nowNanos, paused) / binding.session.audioDelaySec);
					ScrambleTransition.tickParticles(level, binding, binding.prevScrambleFrac, u, true);
					binding.prevScrambleFrac = u;
				}
			} else {
				binding.prevWeight = binding.currWeight;
				if (binding.phase == DanceBinding.Phase.ENTERING) {
					binding.currWeight = (float) Math.min(1.0, binding.currWeight + 1.0 / DanceMotionProfile.TRANSITION_TICKS);
					if (binding.currWeight >= 1.0F) {
						binding.phase = DanceBinding.Phase.DANCING;
						binding.currWeight = 1.0F;
					}
				} else {
					binding.currWeight = 1.0F;
				}
			}
			double beat = DancePoseSolver.effectiveBeat(binding, nowNanos, paused);
			if (!scramblingIn && binding.chart != null && beat >= 0.0) {
				int barIndex = (int) Math.floor(beat / binding.chart.beatsPerBar());
				DanceStyle style = binding.chart.styleAtBar(barIndex);
				style.onBeatAdvance(level, binding, binding.chart, binding.prevEffectiveBeat, beat);
			}
			binding.prevEffectiveBeat = beat;
		}
	}

	private static void startDelayedAudioIfDue(ClientLevel level, DanceSession session, boolean paused, long nowNanos) {
		if (session.audioStarted || paused) {
			return;
		}
		double musicElapsed = session.musicElapsedSec(nowNanos, paused);
		if (musicElapsed < 0.0) {
			return;
		}
		session.audioStarted = true;
		level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).get(session.songKey).ifPresent(holder -> {
			if (musicElapsed < 0.25) {
				JukeboxCatchupAudio.playVanillaFromStart(level, holder, session.jukeboxPos);
			} else {
				JukeboxCatchupAudio.startIfSilent(level, holder, session.jukeboxPos, Math.round(musicElapsed * 20.0));
			}
		});
	}

	private static void startCatchup(ClientLevel level, ResourceKey<JukeboxSong> songKey, BlockPos pos, long ticks) {
		level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).get(songKey)
				.ifPresent(holder -> JukeboxCatchupAudio.startIfSilent(level, holder, pos, ticks));
	}

	private static double durationSec(ClientLevel level, ResourceKey<JukeboxSong> songKey, DanceChart chart) {
		return level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).get(songKey)
				.map(holder -> holder.value().lengthInSeconds() + DanceMotionProfile.SONG_END_PADDING_SEC)
				.orElseGet(() -> {
					double hint = chart.durationHintSec();
					return hint > 0.0 ? hint : FALLBACK_DURATION_SEC;
				});
	}

	private static void retargetBindings(BlockPos jukeboxPos, DanceSession session) {
		for (DanceBinding binding : BINDINGS.values()) {
			if (binding.phase != DanceBinding.Phase.EXITING && jukeboxPos.equals(binding.jukeboxPos)) {
				binding.session = session;
				binding.chart = session.chart;
			}
		}
	}

	private static void claimHome(ClientLevel level, DanceSession session, BlockPos home, int slot, long nowNanos, boolean paused) {
		BlockState state = level.getBlockState(home);
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		boolean stayball = id.getPath().endsWith("_stayball");
		DanceBinding binding = BINDINGS.get(home);
		if (binding != null && binding.phase == DanceBinding.Phase.EXITING) {
			if (binding.scrambleExit) {
				float yaw = nativeYawRad(level, home);
				DancePose pose = DancePoseSolver.solve(binding, nowNanos, paused, 1.0F, yaw);
				if (pose != null) {
					binding.enterStartX = pose.visualX - (session.jukeboxPos.getX() + 0.5);
					binding.enterStartZ = pose.visualZ - (session.jukeboxPos.getZ() + 0.5);
					binding.enterStartYaw = pose.orbitYawRad + pose.spinYawRad;
					binding.hasCustomEnterStart = true;
				}
				binding.scrambleExit = false;
			}
			binding.phase = DanceBinding.Phase.ENTERING;
			binding.session = session;
			binding.chart = session.chart;
			binding.jukeboxPos = session.jukeboxPos;
			binding.homeSlot = slot;
			binding.blockId = id;
			binding.stayball = stayball;
			binding.jitter = DanceMotionProfile.hashJitter(session.jukeboxPos.asLong(), slot, home.getY());
			binding.frozenBeat = 0.0;
			applyScrambleEnterWeight(binding, session, nowNanos, paused);
			binding.prevEffectiveBeat = DancePoseSolver.effectiveBeat(binding, nowNanos, paused);
			return;
		}
		if (binding == null) {
			binding = new DanceBinding(home.immutable());
			binding.phase = DanceBinding.Phase.ENTERING;
			binding.prevWeight = 0.0F;
			binding.currWeight = 0.0F;
			binding.session = session;
			binding.chart = session.chart;
			binding.jukeboxPos = session.jukeboxPos;
			binding.homeSlot = slot;
			binding.blockId = id;
			binding.stayball = stayball;
			binding.jitter = DanceMotionProfile.hashJitter(session.jukeboxPos.asLong(), slot, home.getY());
			applyScrambleEnterWeight(binding, session, nowNanos, paused);
			binding.prevEffectiveBeat = DancePoseSolver.effectiveBeat(binding, nowNanos, paused);
			BINDINGS.put(home.immutable(), binding);
			return;
		}
		binding.session = session;
		binding.chart = session.chart;
		binding.jukeboxPos = session.jukeboxPos;
		binding.homeSlot = slot;
		binding.blockId = id;
		binding.stayball = stayball;
		binding.jitter = DanceMotionProfile.hashJitter(session.jukeboxPos.asLong(), slot, home.getY());
		applyScrambleEnterWeight(binding, session, nowNanos, paused);
	}

	private static BlockPos homeAt(BlockPos jukeboxPos, int slot, int dy) {
		return jukeboxPos.offset(DanceMotionProfile.HOME_DX[slot], dy, DanceMotionProfile.HOME_DZ[slot]);
	}

	private static boolean anyRingComplete(ClientLevel level, BlockPos jukeboxPos) {
		for (int dy : DanceMotionProfile.HOME_DY) {
			if (ringComplete(level, jukeboxPos, dy)) {
				return true;
			}
		}
		return false;
	}

	private static boolean ringComplete(ClientLevel level, BlockPos jukeboxPos, int dy) {
		for (int slot = 0; slot < 8; slot++) {
			BlockPos home = homeAt(jukeboxPos, slot, dy);
			BlockState state = level.getBlockState(home);
			if (!state.is(BallTags.BLOCKS)
					|| state.getValue(BallHeadBlock.FACING) != Direction.UP
					|| state.getValue(BallHeadBlock.GIANT_ROLE) != GiantBallRole.SINGLE) {
				return false;
			}
		}
		return true;
	}

	private static void exitSession(BlockPos jukeboxPos) {
		Minecraft minecraft = Minecraft.getInstance();
		long nowNanos = System.nanoTime();
		boolean paused = minecraft.isPaused();
		for (DanceBinding binding : List.copyOf(BINDINGS.values())) {
			if (jukeboxPos.equals(binding.jukeboxPos)) {
				beginExit(binding, nowNanos, paused);
			}
		}
	}

	private static void applyScrambleEnterWeight(DanceBinding binding, DanceSession session, long nowNanos, boolean paused) {
		if (session.audioDelaySec <= 0.0 || session.musicElapsedSec(nowNanos, paused) >= 0.0) {
			return;
		}
		binding.prevWeight = 1.0F;
		binding.currWeight = 1.0F;
		binding.prevScrambleFrac = DanceMotionProfile.clamp01(session.elapsedSec(nowNanos, paused) / session.audioDelaySec);
	}

	static float nativeYawRad(ClientLevel level, BlockPos home) {
		if (level == null || home == null) {
			return 0.0F;
		}
		BlockState state = level.getBlockState(home);
		if (!state.hasProperty(BallHeadBlock.ROTATION)) {
			return 0.0F;
		}
		return (float) Math.toRadians(-RotationSegment.convertToDegrees(state.getValue(BallHeadBlock.ROTATION)));
	}

	private static void beginExit(DanceBinding binding, long nowNanos, boolean paused) {
		if (binding.phase == DanceBinding.Phase.EXITING) {
			return;
		}
		if (binding.chart != null && binding.chart.scrambleOutSec() > 0.0) {
			Minecraft minecraft = Minecraft.getInstance();
			ClientLevel level = minecraft.level;
			float nativeYaw = nativeYawRad(level, binding.homePos);
			DancePose pose = DancePoseSolver.solve(binding, nowNanos, paused, 1.0F, nativeYaw);
			if (pose != null && binding.jukeboxPos != null) {
				binding.exitStartX = pose.visualX - (binding.jukeboxPos.getX() + 0.5);
				binding.exitStartZ = pose.visualZ - (binding.jukeboxPos.getZ() + 0.5);
				binding.exitStartYaw = pose.orbitYawRad + pose.spinYawRad;
			} else {
				binding.exitStartX = 0.0;
				binding.exitStartZ = 0.0;
				binding.exitStartYaw = nativeYaw;
			}
			binding.scrambleExit = true;
			binding.exitDurationTicks = Math.max(10, (int) Math.round(binding.chart.scrambleOutSec() * 20.0));
			binding.prevExitProgress = 0.0F;
			binding.currExitProgress = 0.0F;
			binding.prevScrambleFrac = 0.0;
			if (binding.session != null) {
				binding.frozenBeat = binding.chart.beatAt(binding.session.musicElapsedSec(nowNanos, paused));
			}
			binding.session = null;
			binding.phase = DanceBinding.Phase.EXITING;
			return;
		}
		if (binding.chart != null && binding.session != null) {
			binding.frozenBeat = binding.chart.beatAt(binding.session.musicElapsedSec(nowNanos, paused));
		}
		binding.session = null;
		binding.phase = DanceBinding.Phase.EXITING;
	}
}
