package cc.fox.bcsfurnishings.mixin;

import cc.fox.bcsfurnishings.dance.JukeboxPlaylistHelper;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxBlockEntityPlaylistMixin {
	private static final int IDLE_POLL_TICKS = 40;

	@Shadow
	public abstract ItemStack getTheItem();

	@Shadow
	public abstract void setTheItem(ItemStack stack);

	@Shadow
	public abstract JukeboxSongPlayer getSongPlayer();

	@Unique
	private int bcsfurnishings$playlistSlot = -1;

	@Unique
	private boolean bcsfurnishings$wasPlaying;

	@Unique
	private int bcsfurnishings$idlePollCooldown = -1;

	@Inject(method = "saveAdditional", at = @At("TAIL"))
	private void bcsfurnishings$savePlaylist(ValueOutput output, CallbackInfo ci) {
		output.putInt("playlist_position", this.bcsfurnishings$playlistSlot);
	}

	@Inject(method = "loadAdditional", at = @At("TAIL"))
	private void bcsfurnishings$loadPlaylist(ValueInput input, CallbackInfo ci) {
		this.bcsfurnishings$playlistSlot = input.getIntOr("playlist_position", -1);
	}

	@Inject(method = "popOutTheItem", at = @At("RETURN"))
	private void bcsfurnishings$wakeAfterEject(CallbackInfo ci) {
		this.bcsfurnishings$idlePollCooldown = 0;
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private static void bcsfurnishings$tickPlaylist(
			Level level,
			BlockPos pos,
			BlockState state,
			JukeboxBlockEntity jukebox,
			CallbackInfo ci
	) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		((JukeboxBlockEntityPlaylistMixin) (Object) jukebox).bcsfurnishings$handlePlaylist(serverLevel);
	}

	@Unique
	private void bcsfurnishings$handlePlaylist(ServerLevel level) {
		JukeboxSongPlayer player = this.getSongPlayer();
		boolean playing = player.isPlaying();
		ItemStack current = this.getTheItem();
		if (current.isEmpty() && !playing) {
			if (this.bcsfurnishings$idlePollCooldown < 0) {
				this.bcsfurnishings$idlePollCooldown = Math.floorMod(this.bcsfurnishings$pos().hashCode(), IDLE_POLL_TICKS);
			}
			if (this.bcsfurnishings$idlePollCooldown > 0) {
				this.bcsfurnishings$idlePollCooldown--;
			} else {
				this.bcsfurnishings$tryPullNext(level);
				this.bcsfurnishings$idlePollCooldown = IDLE_POLL_TICKS;
			}
		} else if (this.bcsfurnishings$wasPlaying && !playing && !current.isEmpty()) {
			this.bcsfurnishings$onSongEnded(level);
		}
		this.bcsfurnishings$wasPlaying = this.getSongPlayer().isPlaying();
	}

	@Unique
	private BlockPos bcsfurnishings$pos() {
		return ((BlockEntity) (Object) this).getBlockPos();
	}

	@Unique
	private void bcsfurnishings$onSongEnded(ServerLevel level) {
		Container chest = JukeboxPlaylistHelper.resolvePlaylistContainer(level, this.bcsfurnishings$pos());
		if (chest == null) {
			return;
		}
		OptionalInt next = JukeboxPlaylistHelper.findNextPlaylistPosition(
				chest, this.bcsfurnishings$playlistSlot, level.registryAccess());
		if (next.isPresent()) {
			this.bcsfurnishings$swapWith(chest, next.getAsInt());
		} else {
			this.setTheItem(this.getTheItem());
		}
	}

	@Unique
	private void bcsfurnishings$tryPullNext(ServerLevel level) {
		Container chest = JukeboxPlaylistHelper.resolvePlaylistContainer(level, this.bcsfurnishings$pos());
		if (chest == null) {
			return;
		}
		OptionalInt next = JukeboxPlaylistHelper.findNextPlaylistPosition(
				chest, this.bcsfurnishings$playlistSlot, level.registryAccess());
		if (next.isEmpty()) {
			return;
		}
		int slot = next.getAsInt();
		ItemStack disc = chest.getItem(slot);
		chest.setItem(slot, ItemStack.EMPTY);
		chest.setChanged();
		this.bcsfurnishings$playlistSlot = slot;
		this.setTheItem(disc);
		((BlockEntity) (Object) this).setChanged();
	}

	@Unique
	private void bcsfurnishings$swapWith(Container chest, int slot) {
		ItemStack nextDisc = chest.getItem(slot);
		chest.setItem(slot, this.getTheItem());
		chest.setChanged();
		this.bcsfurnishings$playlistSlot = slot;
		this.setTheItem(nextDisc);
		((BlockEntity) (Object) this).setChanged();
	}
}
